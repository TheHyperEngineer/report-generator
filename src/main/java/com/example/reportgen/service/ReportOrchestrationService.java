package com.example.reportgen.service;

import com.example.reportgen.model.ChartOutput;
import com.example.reportgen.model.ReportRequest;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class ReportOrchestrationService {

    private final TemplateService templateService;
    private final ChartGenerationService chartService;
    private final PdfGenerationService pdfService;
    private final MsgGenerationService msgService;
    private final EmlGenerationService emlService;

    public ReportOrchestrationService(TemplateService templateService,
                                      ChartGenerationService chartService,
                                      PdfGenerationService pdfService,
                                      MsgGenerationService msgService,
                                      EmlGenerationService emlService) {
        this.templateService = templateService;
        this.chartService = chartService;
        this.pdfService = pdfService;
        this.msgService = msgService;
        this.emlService = emlService;
    }

    public byte[] generatePdf(String reportType, ReportRequest req) {
        Map<String, ChartOutput> charts = chartService.generateCharts(reportType, req.data());
        String html = templateService.render(reportType, req.data(), charts, false);
        return pdfService.generatePdf(html);
    }

    public byte[] generateMsg(String reportType, ReportRequest req) {
        if (req.email() == null) {
            throw new IllegalArgumentException("email details are required for MSG generation");
        }
        Map<String, ChartOutput> charts = chartService.generateCharts(reportType, req.data());
        String emailHtml = templateService.render(reportType, req.data(), charts, true);
        String pdfHtml = templateService.render(reportType, req.data(), charts, false);
        byte[] pdfBytes = pdfService.generatePdf(pdfHtml);

        var email = req.email();
        return msgService.generateMsg(
                email.subject(),
                email.fromEmail(),
                "Report Generator",
                email.to(),
                email.cc(),
                emailHtml,
                pdfBytes
        );
    }

    public byte[] generateEml(String reportType, ReportRequest req) {
        if (req.email() == null) {
            throw new IllegalArgumentException("email details are required for EML generation");
        }
        Map<String, ChartOutput> charts = chartService.generateCharts(reportType, req.data());
        String emailHtml = templateService.render(reportType, req.data(), charts, true);
        String pdfHtml = templateService.render(reportType, req.data(), charts, false);
        byte[] pdfBytes = pdfService.generatePdf(pdfHtml);

        var email = req.email();
        return emlService.generateEml(
                email.subject(),
                email.fromEmail(),
                "Report Generator",
                email.to(),
                email.cc(),
                emailHtml,
                pdfBytes
        );
    }
}