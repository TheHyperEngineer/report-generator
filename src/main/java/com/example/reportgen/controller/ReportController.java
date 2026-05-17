package com.example.reportgen.controller;

import com.example.reportgen.model.ReportRequest;
import com.example.reportgen.service.ReportOrchestrationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/reports")
@Tag(name = "Report Generation", description = "High-fidelity PDF, Outlook MSG & MIME EML from JSON")
public class ReportController {

    private final ReportOrchestrationService service;

    public ReportController(ReportOrchestrationService service) {
        this.service = service;
    }

    @Operation(summary = "Download PDF report")
    @PostMapping(value = "/{reportType}/pdf", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> generatePdf(
            @PathVariable String reportType,
            @Valid @RequestBody ReportRequest request) {
        byte[] pdf = service.generatePdf(reportType, request);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + reportType + "_report.pdf\"")
                .contentType(MediaType.APPLICATION_PDF)
                .body(pdf);
    }

    @Operation(summary = "Download Outlook .msg file",
            description = "Requires Classic Outlook (Win32). New Outlook (Store/web) does not support .msg.")
    @PostMapping(value = "/{reportType}/msg", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> generateMsg(
            @PathVariable String reportType,
            @Valid @RequestBody ReportRequest request) {
        byte[] msg = service.generateMsg(reportType, request);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + reportType + "_report.msg\"")
                .contentType(MediaType.parseMediaType("application/vnd.ms-outlook"))
                .body(msg);
    }

    @Operation(summary = "Download .eml email file",
            description = "Standard MIME format. Opens in New Outlook, Classic Outlook, Thunderbird, etc.")
    @PostMapping(value = "/{reportType}/eml", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<byte[]> generateEml(
            @PathVariable String reportType,
            @Valid @RequestBody ReportRequest request) {
        byte[] eml = service.generateEml(reportType, request);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + reportType + "_report.eml\"")
                .contentType(MediaType.parseMediaType("message/rfc822"))
                .body(eml);
    }
}