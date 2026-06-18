# Corporate Banking Loan Origination System (CBLOS)

A comprehensive Spring Boot application for managing corporate loan applications, credit evaluations, approvals, document management, and disbursements.

## Features

### 1. Loan Application Management
- Submit corporate loan applications with company details
- Track application status and history
- Support for different loan types (Working Capital, Term Loan, Equipment Financing, Real Estate, Trade Finance)

### 2. Credit Evaluation
- Automated credit scoring based on company data
- Risk assessment with bureau integration
- Evaluation reports with recommendations

### 3. Multi-Level Approval Workflow
- Risk-based Level 1, Level 2, and Level 3 approval process
- Approval status tracking with comments
- Business rules enforcement

### 4. Document Management
- Upload and validate loan documents
- Document type categorization
- Secure file storage

### 5. Disbursement Tracking
- Loan disbursement processing
- Repayment schedule generation
- Payment tracking and reporting

## Technology Stack

- **Backend**: Spring Boot 4.0.2, Java 21
- **Database**: MySQL 8.0.44
- **ORM**: Hibernate/JPA
- **Security**: Spring Security
- **Frontend**: Thymeleaf templates with JavaScript
- **Build Tool**: Maven

## Database Schema

The system uses the following main entities:
- `LoanApplication` - Corporate loan applications
- `CreditEvaluation` - Credit scoring results
- `Approval` - Multi-level approval workflow
- `Document` - Loan document management
- `Disbursement` - Loan disbursement tracking

## Quick Start

### Prerequisites
- Java 21 or higher
- MySQL 8.0.44
- Maven (or use included Maven wrapper)

### Database Setup
1. Create MySQL database: `CBLOS_DB`
2. Update database credentials in `src/main/resources/application.properties` if needed

### Running the Application

**Option 1: Using the startup script (Recommended)**
```bash
double-click start-cblos.bat
```

**Option 2: Using Maven wrapper**
```bash
./mvnw.cmd spring-boot:run
```

**Option 3: Using Maven (if installed)**
```bash
mvn spring-boot:run
```

### Access the Application
- **URL**: http://localhost:8088
- **Login Credentials**:
  - Username: `user`, Password: `password`
  - Username: `admin`, Password: `admin123`

## API Documentation

Full REST API documentation is available at: http://localhost:8088/swagger-ui.html

## System Architecture

The application follows a layered architecture:
- **Controller Layer**: REST endpoints for all modules
- **Service Layer**: Business logic implementation
- **Repository Layer**: Data access using Spring Data JPA
- **Model Layer**: JPA entities with proper relationships

## Interview Demonstration

This system demonstrates:
- Complete corporate banking loan origination workflow
- Proper MVC architecture with Spring Boot
- Database design with JPA entities
- RESTful API design
- Frontend integration with Thymeleaf
- Security implementation
- Multi-module application structure

## Project Structure

```
src/
├── main/
│   ├── java/com/banking/cblos/
│   │   ├── controller/     # REST controllers
│   │   ├── model/         # JPA entities
│   │   ├── repository/    # Data repositories
│   │   ├── service/       # Business logic
│   │   └── CblosApplication.java
│   └── resources/
│       ├── static/        # CSS, JS files
│       ├── templates/     # Thymeleaf views
│       └── application.properties
└── test/                  # Unit tests
```

## Support

For questions about the corporate banking loan origination system or technical implementation, please refer to the code comments and API documentation.