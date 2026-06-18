package com.banking.cblos.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.banking.cblos.model.Disbursement;

@Repository
public interface DisbursementRepository extends JpaRepository<Disbursement, Integer> {
    List<Disbursement> findByApplicationId(Integer applicationId);
}