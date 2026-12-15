package com.smartinvest.dto;

import java.time.OffsetDateTime;

public record InvestorProfileResponse(
    Long id,
    String name,
    String email,
    String riskTolerance,
    String investmentHorizon,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {}
