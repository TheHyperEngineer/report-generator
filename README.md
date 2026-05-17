# Report Generator (Spring Boot 3.x / Java 21+)

Ready-to-run application for Windows that generates:
- **High-fidelity PDF** reports (vector SVG charts, CSS3 paging, Windows font registration)
- **Outlook .msg** files (pre-populated To, CC, Subject, HTML body + PDF attachment)

## Prerequisites

1. **Java 21+** installed and `JAVA_HOME` set
2. **Maven 3.9+** installed and on `PATH`
3. **Windows** (for best font fidelity; runs on Linux/Mac too with degraded font matching)

## Run

```bash
cd report-generator
mvn spring-boot:run
```

Or open in **IntelliJ IDEA / Eclipse** and run `ReportGeneratorApplication`.

## Access

- **Swagger UI**: http://localhost:8080/swagger-ui.html
- **H2 Console**: http://localhost:8080/h2-console  (JDBC URL: `jdbc:h2:mem:reportdb`)

## API Endpoints

### Generate PDF
```bash
POST /api/reports/{reportType}/pdf
Content-Type: application/json
```

### Generate Outlook MSG
```bash
POST /api/reports/{reportType}/msg
Content-Type: application/json
```

Supported `reportType` values seeded at startup: `mortgage`, `precipitation`

### Admin: Manage Templates
```bash
GET    /api/admin/templates
POST   /api/admin/templates
PUT    /api/admin/templates/{id}
DELETE /api/admin/templates/{id}
```
Templates are stored in H2 (in-memory). Edit CSS + HTML at runtime without redeploying.

## Sample Payloads

### Mortgage PDF / MSG
```json
{
  "data": {
    "loanAmount": "$250,000.00",
    "startDate": "2005-08-09",
    "term": "30 years",
    "interestRate": "6.5%",
    "propertyTax": "1.25%",
    "pmiRate": "0.5%",
    "monthlyPayment": "$1,944.75",
    "payOffDate": "July 2035",
    "totalInterest": "$318,861.22",
    "totalTax": "$93,750.00",
    "totalPMI": "$37,500.00",
    "amortizationSchedule": [
      {"month":"Aug 2005","interest":"$1,354.17","principal":"$226.00","balance":"$249,774.00"},
      {"month":"Sep 2005","interest":"$1,352.94","principal":"$227.23","balance":"$249,546.77"}
    ]
  },
  "email": {
    "to": ["borrower@example.com"],
    "cc": ["loan.officer@bank.com"],
    "subject": "Your Mortgage Amortization Report",
    "fromEmail": "reports@bank.com"
  }
}
```

### Precipitation PDF / MSG
```json
{
  "data": {
    "cities": [
      {
        "name": "New York City",
        "monthly": [71.1, 65.5, 88.4, 77.7, 101.3, 95.8, 94.5, 74.2, 94.5, 86.4, 80.5, 77.5],
        "total": 1007.4
      },
      {
        "name": "Los Angeles",
        "monthly": [79.2, 96.5, 61.7, 23.1, 6.6, 2.3, 0.3, 1.0, 6.1, 16.8, 26.4, 59.2],
        "total": 379.2
      }
    ]
  },
  "email": {
    "to": ["user@example.com"],
    "cc": [],
    "subject": "Precipitation Report",
    "fromEmail": "reports@weather.com"
  }
}
```

## Architecture

| Layer | Tech |
|-------|------|
| PDF Engine | OpenHTMLToPDF (PDFBox) + SVG vector charts |
| Charts | XChart (SVG for PDF, PNG Base64 for email) |
| MSG Engine | jotlmsg 3.0.1 (pure Java, no Outlook needed) |
| Templates | Thymeleaf + DB storage (runtime editable) |
| API Docs | springdoc-openapi (Swagger UI) |
