package com.example.reportgen.model;

import jakarta.persistence.*;

@Entity
@Table(name = "report_template", indexes = @Index(columnList = "reportType"))
public class ReportTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 50)
    private String reportType;

    @Column(nullable = false, length = 20000)
    private String htmlTemplate;

    @Column(length = 10000)
    private String cssOverrides;

    @Column(nullable = false)
    private Integer version = 1;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReportType() { return reportType; }
    public void setReportType(String reportType) { this.reportType = reportType; }

    public String getHtmlTemplate() { return htmlTemplate; }
    public void setHtmlTemplate(String htmlTemplate) { this.htmlTemplate = htmlTemplate; }

    public String getCssOverrides() { return cssOverrides; }
    public void setCssOverrides(String cssOverrides) { this.cssOverrides = cssOverrides; }

    public Integer getVersion() { return version; }
    public void setVersion(Integer version) { this.version = version; }
}
