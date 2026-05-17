package com.example.reportgen.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record ReportRequest(
    @NotNull Map<String, Object> data,
    @Valid EmailDetails email
) {
}
