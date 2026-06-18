package com.banking.cblos.controller;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.math.BigDecimal;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.banking.cblos.model.Disbursement;
import com.banking.cblos.repository.ApprovalRepository;
import com.banking.cblos.repository.DisbursementRepository;
import com.banking.cblos.repository.LoanApplicationRepository;


//@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/reports")
public class ReportingController {

    @Autowired private LoanApplicationRepository loanRepo;
    
    @Autowired 
    private DisbursementRepository disbursementRepo;
    
    @Autowired
    private ApprovalRepository approvalRepo;

    @GetMapping("/disbursements")
    public List<Disbursement> getDisbursementReport() {
        return disbursementRepo.findAll();
    }
    
  

    @GetMapping("/loan-status-stats")
    public Map<String, Long> getStatusStats() {
        return loanRepo.findAll().stream()
            .collect(Collectors.groupingBy(
                loan -> loan.getStatus().name(),
                Collectors.counting()
            ));
    }

    @GetMapping("/approval-stats")
    public Map<String, Long> getApprovalStats() {
        return approvalRepo.findAll().stream()
            .collect(Collectors.groupingBy(
                approval -> approval.getApprovalStatus().name(),
                Collectors.counting()
            ));
    }

    @GetMapping("/disbursement-summary")
    public Map<String, Object> getDisbursementSummary() {
        List<Disbursement> all = disbursementRepo.findAll();
        BigDecimal totalAmount = all.stream()
            .map(Disbursement::getDisbursedAmount)
            .filter(a -> a != null)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return Map.of(
            "count", all.size(),
            "totalAmount", totalAmount
        );
    }

  
}
