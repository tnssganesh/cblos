package com.banking.cblos.controller;

import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.banking.cblos.model.Approval;
import com.banking.cblos.repository.ApprovalRepository;
import com.banking.cblos.service.ApprovalService;

//@CrossOrigin(origins = "http://localhost:5173")
@RestController
@RequestMapping("/api/approvals")
public class ApprovalController {
    @Autowired
    private ApprovalService approvalService;

    @Autowired
    private ApprovalRepository approvalRepository;

    /** Returns error message if the user's role is not allowed for the requested level, null if OK */
    private String checkRoleForLevel(Authentication auth, int level) {
        boolean isAdmin    = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
        boolean isManager  = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_MANAGER"));
        boolean isDirector = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_DIRECTOR"));
        if (isAdmin) return null;
        if (isManager  && level != 1) return "Access denied: Managers can only process Level 1 approvals.";
        if (isDirector && level == 1) return "Access denied: Directors can only process Level 2 or Level 3 approvals.";
        return null;
    }

    @PostMapping("/process")
    public ResponseEntity<String> processApproval(@RequestParam Integer appId, @RequestParam Integer level,
                                                  @RequestParam boolean approved, @RequestParam String comments,
                                                  Authentication auth) {
        String roleError = checkRoleForLevel(auth, level);
        if (roleError != null) return ResponseEntity.status(403).body(roleError);
        return ResponseEntity.ok(approvalService.processApproval(appId, level, approved, comments));
    }

    @PostMapping("/approve")
    public ResponseEntity<String> approveLoan(@RequestParam Integer appId, @RequestParam Integer level,
                                             @RequestParam String comments, Authentication auth) {
        String roleError = checkRoleForLevel(auth, level);
        if (roleError != null) return ResponseEntity.status(403).body(roleError);
        return ResponseEntity.ok(approvalService.processApproval(appId, level, true, comments));
    }

    @PostMapping("/reject")
    public ResponseEntity<String> rejectLoan(@RequestParam Integer appId, @RequestParam Integer level,
                                            @RequestParam String comments, Authentication auth) {
        String roleError = checkRoleForLevel(auth, level);
        if (roleError != null) return ResponseEntity.status(403).body(roleError);
        return ResponseEntity.ok(approvalService.processApproval(appId, level, false, comments));
    }

    @GetMapping("/status/{appId}")
    public ResponseEntity<List<Approval>> viewApprovalStatus(@PathVariable Integer appId) {
        List<Approval> approvals = approvalRepository.findByApplicationId(appId);
        return ResponseEntity.ok(approvals);
    }

    @GetMapping("/needs-level2/{appId}")
    public ResponseEntity<Boolean> checkIfLevel2Required(@PathVariable Integer appId) {
        boolean needsL2 = approvalService.isLevel2Required(appId);
        return ResponseEntity.ok(needsL2);
    }

    @GetMapping("/required-level/{appId}")
    public ResponseEntity<Map<String, Object>> getRequiredFinalLevel(@PathVariable Integer appId) {
        int requiredLevel = approvalService.getRequiredFinalApprovalLevel(appId);
        String riskBand;
        if (requiredLevel == 1) riskBand = "LOW";
        else if (requiredLevel == 2) riskBand = "MEDIUM";
        else if (requiredLevel == 3) riskBand = "HIGH";
        else riskBand = "DECLINE";

        return ResponseEntity.ok(Map.of(
            "requiredFinalLevel", requiredLevel,
            "riskBand", riskBand
        ));
    }
}
