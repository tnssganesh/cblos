package com.banking.cblos.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.Optional;

import com.banking.cblos.model.Document;
import com.banking.cblos.model.LoanApplication;
import com.banking.cblos.repository.DocumentRepository;
import com.banking.cblos.repository.LoanApplicationRepository;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    private static final String UPLOAD_DIR = "uploads";
    private static final DateTimeFormatter TS = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final DocumentRepository documentRepository;
    private final LoanApplicationRepository loanRepository;

    public DocumentService(DocumentRepository documentRepository,
                           LoanApplicationRepository loanRepository) {
        this.documentRepository = documentRepository;
        this.loanRepository = loanRepository;
    }

    public Document uploadDocument(Integer appId, String documentType, MultipartFile file, String uploadedBy) throws IOException {
        LoanApplication loan = loanRepository.findById(appId)
            .orElseThrow(() -> new IllegalArgumentException("Loan application not found"));

        String normalizedType = normalizeDocumentType(documentType);
        String storedPath = storeFile(file, appId, normalizedType);

        // Replace existing doc of same type if present (edit upload behavior)
        Document doc = documentRepository.findFirstByApplicationIdAndDocumentTypeOrderByUploadDateDescDocumentIdDesc(
            loan.getApplicationId(), normalizedType
        );

        if (doc == null) {
            doc = new Document();
            doc.setApplicationId(loan.getApplicationId());
            doc.setDocumentType(normalizedType);
        }

        doc.setFilePath(storedPath);
        doc.setUploadDate(LocalDate.now());
        doc.setDocumentStatus("PENDING");
        doc.setIsValid(false);
        doc.setUploadedBy(uploadedBy == null ? "user" : uploadedBy);
        doc.setReviewedBy(null);
        doc.setReviewedDate(null);
        doc.setReviewComments("Uploaded by " + (uploadedBy == null ? "user" : uploadedBy) + ". Pending reviewer validation.");

        return documentRepository.save(doc);
    }

    public Document linkDocument(Integer appId, String documentType) {
        LoanApplication loan = loanRepository.findById(appId)
            .orElseThrow(() -> new IllegalArgumentException("Loan application not found"));

        Document doc = new Document();
        doc.setApplicationId(loan.getApplicationId());
        doc.setDocumentType(normalizeDocumentType(documentType));
        doc.setFilePath("LINKED_ONLY");
        doc.setUploadDate(LocalDate.now());
        doc.setDocumentStatus("PENDING");
        doc.setIsValid(false);
        doc.setUploadedBy("SYSTEM");
        doc.setReviewComments("Linked without file upload. Pending manager review.");
        return documentRepository.save(doc);
    }

    public Document reviewDocument(Integer documentId, boolean approved, String comments, String reviewerName) {
        Document document = documentRepository.findById(documentId)
            .orElseThrow(() -> new IllegalArgumentException("Document not found"));

        document.setDocumentStatus(approved ? "VALID" : "REJECTED");
        document.setIsValid(approved);
        document.setReviewedBy(reviewerName == null ? "manager" : reviewerName);
        document.setReviewedDate(LocalDate.now());
        document.setReviewComments((comments == null || comments.isBlank())
            ? (approved ? "Validated by manager." : "Rejected by manager.")
            : comments);

        return documentRepository.save(document);
    }

    public List<Document> getDocumentsByApplication(Integer appId) {
        List<Document> all = documentRepository.findByApplicationId(appId);
        Map<String, Document> latestByType = new LinkedHashMap<>();

        for (Document doc : all) {
            String key = normalizeDocumentType(doc.getDocumentType());
            Document existing = latestByType.get(key);
            if (existing == null || isNewer(doc, existing)) {
                latestByType.put(key, doc);
            }
        }

        return new ArrayList<>(latestByType.values());
    }

    public Document getDocumentById(Integer documentId) {
        return documentRepository.findById(documentId)
            .orElseThrow(() -> new IllegalArgumentException("Document not found"));
    }

    public boolean isOwnerOfDocument(Integer documentId, String username) {
        Optional<Document> documentOpt = documentRepository.findById(documentId);
        if (documentOpt.isEmpty()) {
            return false;
        }

        Integer appId = documentOpt.get().getApplicationId();
        if (appId == null) {
            return false;
        }

        return loanRepository.findById(appId)
            .map(loan -> loan.getCreatedBy() != null && loan.getCreatedBy().equals(username))
            .orElse(false);
    }

    public List<Document> getAllDocuments() {
        List<Document> all = documentRepository.findAllByOrderByUploadDateDescDocumentIdDesc();
        Map<String, Document> latestByAppAndType = new LinkedHashMap<>();

        for (Document doc : all) {
            String key = doc.getApplicationId() + "|" + normalizeDocumentType(doc.getDocumentType());
            Document existing = latestByAppAndType.get(key);
            if (existing == null || isNewer(doc, existing)) {
                latestByAppAndType.put(key, doc);
            }
        }

        return new ArrayList<>(latestByAppAndType.values());
    }

    public List<String> getRequiredDocumentTypes(Integer appId) {
        LoanApplication loan = loanRepository.findById(appId)
            .orElseThrow(() -> new IllegalArgumentException("Loan application not found"));
        return getRequiredDocumentTypesByLoanType(loan.getLoanType());
    }

    public boolean areRequiredDocumentsValidated(Integer appId) {
        List<String> required = getRequiredDocumentTypes(appId);
        for (String req : required) {
            boolean validExists = documentRepository.existsByApplicationIdAndDocumentTypeAndDocumentStatus(appId, req, "VALID");
            if (!validExists) {
                return false;
            }
        }
        return true;
    }

    public Map<String, Object> getDocumentChecklist(Integer appId) {
        List<String> required = getRequiredDocumentTypes(appId);
        List<Document> documents = documentRepository.findByApplicationId(appId);

        Set<String> submittedTypes = new LinkedHashSet<>();
        Set<String> validatedTypes = new LinkedHashSet<>();
        Set<String> pendingTypes = new LinkedHashSet<>();

        for (Document doc : documents) {
            String type = normalizeDocumentType(doc.getDocumentType());
            submittedTypes.add(type);
            if ("VALID".equalsIgnoreCase(doc.getDocumentStatus())) {
                validatedTypes.add(type);
            }
            if ("PENDING".equalsIgnoreCase(doc.getDocumentStatus())) {
                pendingTypes.add(type);
            }
        }

        List<String> missingRequired = new ArrayList<>();
        List<String> pendingRequiredReview = new ArrayList<>();

        for (String req : required) {
            if (!submittedTypes.contains(req)) {
                missingRequired.add(req);
            } else if (!validatedTypes.contains(req)) {
                pendingRequiredReview.add(req);
            }
        }

        boolean eligibleForApproval = missingRequired.isEmpty() && pendingRequiredReview.isEmpty();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("applicationId", appId);
        response.put("requiredDocuments", required);
        response.put("submittedDocuments", new ArrayList<>(submittedTypes));
        response.put("validatedDocuments", new ArrayList<>(validatedTypes));
        response.put("missingRequiredDocuments", missingRequired);
        response.put("pendingRequiredReview", pendingRequiredReview);
        response.put("eligibleForApproval", eligibleForApproval);
        response.put("documents", documents);
        return response;
    }

    public String approvalBlockingReason(Integer appId) {
        Map<String, Object> checklist = getDocumentChecklist(appId);
        @SuppressWarnings("unchecked")
        List<String> missing = (List<String>) checklist.get("missingRequiredDocuments");
        @SuppressWarnings("unchecked")
        List<String> pending = (List<String>) checklist.get("pendingRequiredReview");

        if (missing.isEmpty() && pending.isEmpty()) {
            return null;
        }

        StringBuilder reason = new StringBuilder("Loan cannot be approved until required documents are completed.");
        if (!missing.isEmpty()) {
            reason.append(" Missing required: ").append(String.join(", ", missing)).append(".");
        }
        if (!pending.isEmpty()) {
            reason.append(" Pending reviewer validation: ").append(String.join(", ", pending)).append(".");
        }
        return reason.toString();
    }

    public String storeFile(MultipartFile file, Integer appId, String documentType) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file to upload.");
        }

        // Ensure the directory exists (absolute path to avoid cwd-related file-not-found issues)
        Path uploadPath = getUploadPath();
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }

        // File type validation
        String contentType = file.getContentType();
        String original = file.getOriginalFilename() == null ? "document" : file.getOriginalFilename();
        String lower = original.toLowerCase(Locale.ROOT);
        boolean extensionAllowed = lower.endsWith(".pdf") || lower.endsWith(".png") || lower.endsWith(".jpg")
            || lower.endsWith(".jpeg") || lower.endsWith(".xlsx") || lower.endsWith(".xls");

        boolean mimeAllowed = contentType != null && (
            contentType.equals("application/pdf")
                || contentType.equals("image/png")
                || contentType.equals("image/jpeg")
                || contentType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                || contentType.equals("application/vnd.ms-excel")
        );

        if (!extensionAllowed || !mimeAllowed) {
            throw new IllegalArgumentException("Only PDF, PNG, JPG, JPEG, XLS, XLSX files are allowed.");
        }

        String safeName = original.replaceAll("[^a-zA-Z0-9._-]", "_");
        String newName = appId + "_" + documentType + "_" + TS.format(LocalDateTime.now()) + "_" + safeName;

        Path copyLocation = uploadPath.resolve(newName);
        Files.copy(file.getInputStream(), copyLocation, StandardCopyOption.REPLACE_EXISTING);

        return copyLocation.toAbsolutePath().normalize().toString();
    }

    public Path resolveStoredFilePath(String storedPath) {
        if (storedPath == null || storedPath.isBlank()) {
            throw new IllegalArgumentException("File path is empty.");
        }

        Path raw = Paths.get(storedPath).normalize();
        if (raw.isAbsolute()) {
            return raw;
        }

        Path workingDir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize();
        Path candidate1 = workingDir.resolve(raw).normalize();
        if (Files.exists(candidate1) && Files.isRegularFile(candidate1)) {
            return candidate1;
        }

        // Fallback for legacy runs started from parent folder
        Path candidate2 = workingDir.resolve("CBLOS_final").resolve(raw).normalize();
        if (Files.exists(candidate2) && Files.isRegularFile(candidate2)) {
            return candidate2;
        }

        return candidate1;
    }

    private Path getUploadPath() {
        Path configured = Paths.get(UPLOAD_DIR);
        if (!configured.isAbsolute()) {
            configured = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath().normalize().resolve(configured);
        }
        return configured.normalize();
    }

    private List<String> getRequiredDocumentTypesByLoanType(String loanType) {
        // Simplified project mode: three mandatory core documents for all loan types.
        return new ArrayList<>(List.of(
            "ID_PROOF",
            "BANK_STATEMENT",
            "INCOME_PROOF"
        ));
    }

    private String normalizeDocumentType(String documentType) {
        if (documentType == null || documentType.isBlank()) {
            throw new IllegalArgumentException("Document type is required.");
        }
        return documentType.trim().toUpperCase(Locale.ROOT);
    }

    private boolean isNewer(Document candidate, Document existing) {
        if (candidate.getUploadDate() == null && existing.getUploadDate() != null) {
            return false;
        }
        if (candidate.getUploadDate() != null && existing.getUploadDate() == null) {
            return true;
        }
        if (candidate.getUploadDate() != null && existing.getUploadDate() != null) {
            int cmp = candidate.getUploadDate().compareTo(existing.getUploadDate());
            if (cmp != 0) {
                return cmp > 0;
            }
        }

        Integer cId = candidate.getDocumentId() == null ? -1 : candidate.getDocumentId();
        Integer eId = existing.getDocumentId() == null ? -1 : existing.getDocumentId();
        return cId > eId;
    }
}