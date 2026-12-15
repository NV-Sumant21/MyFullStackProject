package com.smartinvest.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

public record CompareOpportunitiesRequest(
    @NotEmpty
    @Size(min = 2, max = 5)
    List<@NotBlank String> codes
) {}
