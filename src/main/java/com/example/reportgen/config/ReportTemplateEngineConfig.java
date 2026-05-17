package com.example.reportgen.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.dialect.IDialect;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.spring6.dialect.SpringStandardDialect;
import org.thymeleaf.templatemode.TemplateMode;
import org.thymeleaf.templateresolver.StringTemplateResolver;

import java.util.Set;

@Configuration
public class ReportTemplateEngineConfig {

    @Bean(name = "reportTemplateEngine")
    public TemplateEngine reportTemplateEngine() {
        SpringTemplateEngine engine = new SpringTemplateEngine();

        // Use SpringStandardDialect (SpEL) instead of default StandardDialect (OGNL)
        SpringStandardDialect springDialect = new SpringStandardDialect();
        engine.setDialects(Set.of((IDialect) springDialect));

        StringTemplateResolver resolver = new StringTemplateResolver();
        resolver.setTemplateMode(TemplateMode.HTML);
        resolver.setCacheable(false);

        engine.setTemplateResolver(resolver);
        return engine;
    }
}