@echo off
echo Starting Corporate Banking Loan Origination System (CBLOS)...
echo.
echo Application will be available at: http://localhost:8082
echo Login credentials: user/password or admin/admin123
echo.
cd /d "%~dp0"
.\mvnw.cmd spring-boot:run
pause