package com.banking.cblos.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.banking.cblos.model.Document;

@Repository
public interface DocumentRepository extends JpaRepository<Document, Integer> {
    
    List<Document> findByLoanApplication_ApplicationId(Integer applicationId);
    List<Document> findByApplicationId(Integer applicationId);
    List<Document> findAllByOrderByUploadDateDescDocumentIdDesc();
    List<Document> findByApplicationIdAndDocumentTypeIn(Integer applicationId, List<String> documentTypes);
    boolean existsByApplicationIdAndDocumentTypeAndDocumentStatus(Integer applicationId, String documentType, String documentStatus);
    Document findFirstByApplicationIdAndDocumentTypeOrderByUploadDateDescDocumentIdDesc(Integer applicationId, String documentType);
}