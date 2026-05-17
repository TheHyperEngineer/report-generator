package com.example.reportgen.service;

import com.example.reportgen.model.ChartOutput;
import com.example.reportgen.model.ReportTemplate;
import com.example.reportgen.repository.ReportTemplateRepository;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.util.Map;

@Service
public class TemplateService {

    private final ReportTemplateRepository repository;
    private final TemplateEngine reportTemplateEngine;

    public TemplateService(ReportTemplateRepository repository,
                           @Qualifier("reportTemplateEngine") TemplateEngine reportTemplateEngine) {
        this.repository = repository;
        this.reportTemplateEngine = reportTemplateEngine;
    }

    public String render(String reportType, Map<String, Object> data,
                         Map<String, ChartOutput> charts, boolean emailMode) {
        ReportTemplate template = repository.findTopByReportTypeOrderByVersionDesc(reportType)
                .orElseThrow(() -> new IllegalArgumentException(
                        "No template found for reportType=" + reportType));

        String css = template.getCssOverrides() == null ? "" : template.getCssOverrides();
        String body = template.getHtmlTemplate();

        // Assemble the full HTML document. Thymeleaf evaluates all th:* attributes.
        String html = """
            <!DOCTYPE html>
            <html>
            <head>
            <meta charset="UTF-8"/>
            <style>
            """ + css + """
            </style>
            </head>
            <body>
            """ + body + """
            </body>
            </html>
            """;

        Context ctx = new Context();
        ctx.setVariable("data", data);
        ctx.setVariable("charts", charts);
        ctx.setVariable("emailMode", emailMode);

        // StringTemplateResolver processes the HTML string directly
        return reportTemplateEngine.process(html, ctx);
    }
}