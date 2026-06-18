package com.banking.cblos.controller;

import java.util.List;
import com.banking.cblos.model.Disbursement;
import com.banking.cblos.model.dto.DisbursementRequest;
import com.banking.cblos.repository.DisbursementRepository;
import com.banking.cblos.service.DisbursementService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

//com.banking.cblos.model.controller.DisbursementController
@RestController
@RequestMapping("/api/disbursements")
public class DisbursementController {
    private final DisbursementService service;
    private final DisbursementRepository disbursementRepository;

    public DisbursementController(DisbursementService service,
                                  DisbursementRepository disbursementRepository) {
        this.service = service;
        this.disbursementRepository = disbursementRepository;
    }

    @GetMapping("/track/{appId}")
    public ResponseEntity<List<Disbursement>> trackDisbursement(@PathVariable Integer appId) {
        List<Disbursement> disbursements = disbursementRepository.findByApplicationId(appId);
        return ResponseEntity.ok(disbursements);
    }

    @GetMapping("/report/{appId}")
    public ResponseEntity<String> generateDisbursementReport(@PathVariable Integer appId) {
        List<Disbursement> disbursements = disbursementRepository.findByApplicationId(appId);
        // Simple report generation - in real implementation, this would generate a proper report
        StringBuilder report = new StringBuilder();
        report.append("Disbursement Report for Application ID: ").append(appId).append("\n");
        for (Disbursement d : disbursements) {
            report.append("Amount: ").append(d.getDisbursedAmount())
                  .append(", Date: ").append(d.getDisbursementDate())
                  .append(", Schedule: ").append(d.getRepaymentSchedule()).append("\n");
        }
        return ResponseEntity.ok(report.toString());
    }

    @PostMapping("/initiate")
    public ResponseEntity<?> initiateDisbursement(@RequestBody DisbursementRequest request) {
        try {
            if (request.getAppId() == null || request.getAmount() == null
                    || request.getMonths() == null || request.getAnnualRate() == null) {
                return ResponseEntity.badRequest().body("appId, amount, months and annualRate are required");
            }

            Disbursement saved = service.initiateDisbursementWithInterest(
                request.getAppId(),
                request.getAmount(),
                request.getMonths(),
                request.getAnnualRate()
            );

            return ResponseEntity.ok(saved);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }
}
