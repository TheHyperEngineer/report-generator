package com.example.reportgen.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record EmailDetails(
    @NotNull List<String> to,
    List<String> cc,
    @NotBlank String subject,
    @NotBlank String fromEmail
) {
}
