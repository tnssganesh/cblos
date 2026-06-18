package com.banking.cblos.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.banking.cblos.model.CreditEvaluation;

@Repository
public interface CreditEvaluationRepository extends JpaRepository<CreditEvaluation, Integer> {
    CreditEvaluation findFirstByApplicationIdOrderByEvaluationDateDesc(Integer applicationId);
}