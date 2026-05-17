package com.example.reportgen.controller;

import com.example.reportgen.model.ReportTemplate;
import com.example.reportgen.repository.ReportTemplateRepository;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/admin/templates")
@Tag(name = "Template Admin", description = "Modify report structures at runtime without redeploying")
public class TemplateAdminController {

    private final ReportTemplateRepository repo;

    public TemplateAdminController(ReportTemplateRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<ReportTemplate> list() {
        return repo.findAll();
    }

    @GetMapping("/{id}")
    public ReportTemplate get(@PathVariable Long id) {
        return repo.findById(id).orElseThrow();
    }

    @PostMapping
    public ReportTemplate create(@RequestBody ReportTemplate t) {
        t.setId(null);
        t.setVersion(1);
        return repo.save(t);
    }

    @PutMapping("/{id}")
    public ReportTemplate update(@PathVariable Long id, @RequestBody ReportTemplate t) {
        Integer nextVer = repo.findTopByReportTypeOrderByVersionDesc(t.getReportType())
                .map(ReportTemplate::getVersion)
                .orElse(0) + 1;
        t.setId(null);
        t.setVersion(nextVer);
        return repo.save(t);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id) {
        repo.deleteById(id);
    }
}
