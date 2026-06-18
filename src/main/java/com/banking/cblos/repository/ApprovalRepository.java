package com.banking.cblos.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.banking.cblos.model.Approval;
import com.banking.cblos.model.ApprovalStatus;

@Repository
public interface ApprovalRepository extends JpaRepository<Approval, Integer> {
    // Find approvals by application ID
    List<Approval> findByApplicationId(Integer applicationId);

    // This custom method is required for your Level 2 check logic
    boolean existsByApplicationIdAndApprovalLevelAndApprovalStatus(Integer appId, Integer level, ApprovalStatus status);
}