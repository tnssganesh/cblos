package com.banking.cblos.controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import com.banking.cblos.model.Document;
import com.banking.cblos.service.DocumentService;

//@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(value = "/upload", consumes = { "multipart/form-data" })
    public ResponseEntity<?> uploadDocument(@RequestParam Integer appId,
                                            @RequestParam String documentType,
                                            @RequestParam("file") MultipartFile file,
                                            Authentication auth) {
        try {
            String username = auth == null ? "user" : auth.getName();
            Document saved = documentService.uploadDocument(appId, documentType, file, username);
            return ResponseEntity.ok(saved);
        } catch (IllegalArgumentException | IOException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/review/{documentId}")
    public ResponseEntity<?> reviewDocument(@PathVariable Integer documentId,
                                            @RequestParam boolean approved,
                                            @RequestParam(required = false) String comments,
                                            Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isManager = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        boolean isDirector = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_DIRECTOR"));
        if (!isAdmin && !isManager && !isDirector) {
            return ResponseEntity.status(403).body("Access denied: only Manager, Director or Admin can review documents.");
        }
        try {
            Document reviewed = documentService.reviewDocument(documentId, approved, comments, auth.getName());
            return ResponseEntity.ok(reviewed);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @PostMapping("/validate/{documentId}")
    public ResponseEntity<?> validateDocument(@PathVariable Integer documentId,
                                              Authentication auth) {
        return reviewDocument(documentId, true, "Validated", auth);
    }

    @PostMapping("/link")
    public ResponseEntity<?> linkDocument(@RequestParam Integer appId, @RequestParam String documentName) {
        try {
            return ResponseEntity.ok(documentService.linkDocument(appId, documentName));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error linking document: " + e.getMessage());
        }
    }

    @GetMapping("/checklist/{appId}")
    public ResponseEntity<?> getChecklist(@PathVariable Integer appId) {
        try {
            Map<String, Object> checklist = documentService.getDocumentChecklist(appId);
            return ResponseEntity.ok(checklist);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/required/{appId}")
    public ResponseEntity<?> getRequiredDocuments(@PathVariable Integer appId) {
        try {
            return ResponseEntity.ok(documentService.getRequiredDocumentTypes(appId));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @GetMapping("/uploaded/{appId}")
    public ResponseEntity<List<Document>> viewUploadedDocuments(@PathVariable Integer appId) {
        return ResponseEntity.ok(documentService.getDocumentsByApplication(appId));
    }

    @GetMapping("/application/{appId}")
    public ResponseEntity<List<Document>> getDocumentsByApplication(@PathVariable Integer appId) {
        List<Document> documents = documentService.getDocumentsByApplication(appId);
        return ResponseEntity.ok(documents);
    }

    @GetMapping("/all-uploaded")
    public ResponseEntity<?> getAllUploadedDocuments(Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isManager = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        boolean isDirector = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_DIRECTOR"));
        if (!isAdmin && !isManager && !isDirector) {
            return ResponseEntity.status(403).body("Access denied: only Manager, Director or Admin can view all uploaded documents.");
        }
        return ResponseEntity.ok(documentService.getAllDocuments());
    }

    @GetMapping("/file/{documentId}")
    public ResponseEntity<?> viewDocumentFile(@PathVariable Integer documentId, Authentication auth) {
        boolean isAdmin = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isManager = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        boolean isDirector = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_DIRECTOR"));
        boolean isUser = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER"));

        if (!isAdmin && !isManager && !isDirector && !isUser) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied");
        }

        if (isUser && !documentService.isOwnerOfDocument(documentId, auth.getName())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Access denied: you can only view your own documents.");
        }

        try {
            Document doc = documentService.getDocumentById(documentId);
            if (doc.getFilePath() == null || doc.getFilePath().isBlank() || "LINKED_ONLY".equalsIgnoreCase(doc.getFilePath())) {
                return ResponseEntity.badRequest().body("No uploaded file available for this document.");
            }

            Path filePath = documentService.resolveStoredFilePath(doc.getFilePath());
            if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body("File not found on server.");
            }

            Resource resource = new UrlResource(filePath.toUri());
            String contentType = Files.probeContentType(filePath);
            if (contentType == null) {
                contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
            }

            return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + filePath.getFileName().toString() + "\"")
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Unable to load file.");
        }
    }
}
