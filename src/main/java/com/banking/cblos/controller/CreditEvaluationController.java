package com.banking.cblos.controller;

import java.math.BigDecimal;
import com.banking.cblos.model.CreditEvaluation;
import com.banking.cblos.repository.LoanApplicationRepository;
import com.banking.cblos.service.CreditEvaluationService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/credit-evaluations")
public class CreditEvaluationController {

    private final CreditEvaluationService evalService;
    private final LoanApplicationRepository loanRepo;

    public CreditEvaluationController(CreditEvaluationService evalService,
                                      LoanApplicationRepository loanRepo) {
        this.evalService = evalService;
        this.loanRepo = loanRepo;
    }

    @PostMapping("/run/{appId}")
    public ResponseEntity<CreditEvaluation> runEvaluation(@PathVariable Integer appId) {
        return loanRepo.findById(appId)
            .map(app -> ResponseEntity.ok(evalService.evaluateCredit(app)))
            .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/risk-score/{appId}")
    public ResponseEntity<BigDecimal> getRiskScore(@PathVariable Integer appId) {
        CreditEvaluation ce = evalService.getLatest(appId);
        if (ce == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(ce.getRiskScore());
    }

    @GetMapping("/{appId}/latest")
    public ResponseEntity<CreditEvaluation> getLatestEvaluation(@PathVariable Integer appId) {
        CreditEvaluation ce = evalService.getLatest(appId);
        if (ce == null) return ResponseEntity.notFound().build();
        return ResponseEntity.ok(ce);
    }
}
