package com.example.reportgen.repository;

import com.example.reportgen.model.ReportTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface ReportTemplateRepository extends JpaRepository<ReportTemplate, Long> {
    Optional<ReportTemplate> findTopByReportTypeOrderByVersionDesc(String reportType);
}
