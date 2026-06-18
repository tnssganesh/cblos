package com.banking.cblos.service;



import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.banking.cblos.model.CreditEvaluation;
import com.banking.cblos.repository.CreditEvaluationRepository;

@ExtendWith(MockitoExtension.class)
public class CreditEvaluationServiceTest {

    @Mock
    private CreditEvaluationRepository repository;

    @InjectMocks
    private CreditEvaluationService service;

    @Test
    public void testRiskScoreCalculation() {
        // Arrange: Create a mock evaluation
        CreditEvaluation eval = new CreditEvaluation();
        eval.setCreditScore(750);
        
        // Act
        double result = service.calculateInternalRiskScore(eval.getCreditScore());

        // Assert: service maps 300..850 credit score to 100..0 internal risk
        assertEquals(18.18, result);
    }
}

