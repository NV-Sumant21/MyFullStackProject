package com.smartinvest.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateInvestorProfileRequest(
    @NotBlank
    @Size(max = 255)
    String name,

    @NotBlank
    @Email
    @Size(max = 255)
    String email,

    @NotBlank
    @Size(max = 50)
    String riskTolerance,

    @NotBlank
    @Size(max = 50)
    String investmentHorizon
) {}
