$app = Invoke-RestMethod -Uri 'http://localhost:8082/api/loans/submit' -Method Post -ContentType 'application/json' -Body '{"companyName":"PSTest","loanType":"TERM","loanAmount":1234}'
Write-Host "Created loan ID $($app.applicationId)"
$id=$app.applicationId
Write-Host "GET /api/loans"
Invoke-RestMethod -Uri 'http://localhost:8082/api/loans' -Method Get | ConvertTo-Json
Write-Host "Credit Eval run"
Invoke-RestMethod -Uri "http://localhost:8082/api/credit-evaluations/run/$id" -Method Post | ConvertTo-Json
Write-Host "Latest eval"
Invoke-RestMethod -Uri "http://localhost:8082/api/credit-evaluations/$id/latest" -Method Get | ConvertTo-Json
Write-Host "Process approval"
Invoke-RestMethod -Uri "http://localhost:8082/api/approvals/process?appId=$id&level=1&approved=true&comments=test" -Method Post
Write-Host "Approval status"
Invoke-RestMethod -Uri "http://localhost:8082/api/approvals/status/$id" -Method Get | ConvertTo-Json
Write-Host "Link document"
Invoke-RestMethod -Uri "http://localhost:8082/api/documents/link?appId=$id&documentName=test.pdf" -Method Post
Write-Host "Documents"
Invoke-RestMethod -Uri "http://localhost:8082/api/documents/application/$id" -Method Get | ConvertTo-Json
Write-Host "Initiate disbursement"
$body = @{applicationId=$id;disbursedAmount=500;disbursementDate='2026-03-06';repaymentSchedule='monthly'} | ConvertTo-Json
Invoke-RestMethod -Uri 'http://localhost:8082/api/disbursements/initiate' -Method Post -ContentType 'application/json' -Body $body | ConvertTo-Json
Write-Host "Track disbursement"
Invoke-RestMethod -Uri "http://localhost:8082/api/disbursements/track/$id" -Method Get | ConvertTo-Json
Write-Host "Loan status stats"
Invoke-RestMethod -Uri 'http://localhost:8082/api/reports/loan-status-stats' -Method Get | ConvertTo-Json
Write-Host "Disbursement report"
Invoke-RestMethod -Uri "http://localhost:8082/api/reports/disbursements" -Method Get | ConvertTo-Json
