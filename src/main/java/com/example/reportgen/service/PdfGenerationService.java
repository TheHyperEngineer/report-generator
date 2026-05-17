package com.example.reportgen.service;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.options.Margin;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Service;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PdfGenerationService {

    private Playwright playwright;
    private Browser browser;
    private final PdfPostProcessingService postProcessor;

    public PdfGenerationService(PdfPostProcessingService postProcessor) {
        this.postProcessor = postProcessor;
    }

    private static final Pattern LANDSCAPE_PATTERN = Pattern.compile(
            "@page\\s*\\{[^}]*size:\\s*A4\\s+landscape",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Pattern MARGIN_PATTERN = Pattern.compile(
            "@page\\s*\\{[^}]*margin:\\s*([^;}]+)",
            Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    @PostConstruct
    public void init() {
        this.playwright = Playwright.create();
        this.browser = playwright.chromium().launch(new BrowserType.LaunchOptions()
                .setHeadless(true)
        );
    }

    @PreDestroy
    public void cleanup() {
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }

    public byte[] generatePdf(String html) {
        boolean landscape = detectLandscape(html);
        String margin = extractMargin(html);

        BrowserContext context = browser.newContext();
        Page page = context.newPage();

        try {
            page.setContent(html);

            Page.PdfOptions options = new Page.PdfOptions()
                    .setFormat("A4")
                    .setLandscape(landscape)
                    .setPrintBackground(true);

            if (margin != null) {
                options.setMargin(new Margin()
                        .setTop(margin)
                        .setBottom(margin)
                        .setLeft(margin)
                        .setRight(margin));
            }

            byte[] rawPdf = page.pdf(options);
            return postProcessor.process(rawPdf);
        } finally {
            page.close();
            context.close();
        }
    }

    private boolean detectLandscape(String html) {
        return LANDSCAPE_PATTERN.matcher(html).find();
    }

    private String extractMargin(String html) {
        Matcher m = MARGIN_PATTERN.matcher(html);
        if (m.find()) {
            String val = m.group(1).trim();
            if (val.matches("\\d+(\\.\\d+)?(cm|mm|in|pt|px|pc|em|rem|ex)")) {
                return val;
            }
        }
        return null;
    }
}