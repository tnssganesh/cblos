package com.banking.cblos.repository;


import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import com.banking.cblos.model.LoanApplication;

@Repository
public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Integer> {
    // JpaRepository provides save(), findById(), findAll(), and delete() out of the box.
    List<LoanApplication> findByCreatedBy(String createdBy);
}
