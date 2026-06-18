package com.banking.cblos.controller;

import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.banking.cblos.repository.LoanApplicationRepository;
import com.banking.cblos.model.LoanApplication;

//@CrossOrigin(origins = "http://localhost:5173") // Allow your React app
@RestController
@RequestMapping("/api/loans")
public class LoanApplicationController {

    @Autowired
    private LoanApplicationRepository repository;

    @GetMapping
    public ResponseEntity<List<LoanApplication>> getAllApplications(Authentication auth) {
        boolean isUser = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER"));
        if (isUser) {
            return ResponseEntity.ok(repository.findByCreatedBy(auth.getName()));
        }
        return ResponseEntity.ok(repository.findAll());
    }

    @PostMapping("/submit")
    public ResponseEntity<LoanApplication> submitApplication(@RequestBody LoanApplication application, Authentication auth) {
        application.setCreatedBy(auth.getName());
        LoanApplication savedApp = repository.save(application);
        return ResponseEntity.ok(savedApp);
    }

    @GetMapping("/track/{applicationId}")
    public ResponseEntity<LoanApplication> trackApplicationStatus(@PathVariable Integer applicationId, Authentication auth) {
        Optional<LoanApplication> application = repository.findById(applicationId);
        if (application.isEmpty()) return ResponseEntity.notFound().build();

        boolean isUser = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER"));
        if (isUser && (application.get().getCreatedBy() == null || !application.get().getCreatedBy().equals(auth.getName()))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(application.get());
    }

    @GetMapping("/details/{applicationId}")
    public ResponseEntity<LoanApplication> viewApplicationDetails(@PathVariable Integer applicationId, Authentication auth) {
        Optional<LoanApplication> application = repository.findById(applicationId);
        if (application.isEmpty()) return ResponseEntity.notFound().build();

        boolean isUser = auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_USER"));
        if (isUser && (application.get().getCreatedBy() == null || !application.get().getCreatedBy().equals(auth.getName()))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        return ResponseEntity.ok(application.get());
    }
}
