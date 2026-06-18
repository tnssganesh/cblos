-- Ensure generated IDs look realistic and are at least 6 digits.
-- First five digits remain the same (10000), last digits increment naturally.

ALTER TABLE LoanApplication AUTO_INCREMENT = 100001;
ALTER TABLE Approval AUTO_INCREMENT = 100001;
ALTER TABLE CreditEvaluation AUTO_INCREMENT = 100001;
ALTER TABLE Document AUTO_INCREMENT = 100001;
ALTER TABLE Disbursement AUTO_INCREMENT = 100001;
