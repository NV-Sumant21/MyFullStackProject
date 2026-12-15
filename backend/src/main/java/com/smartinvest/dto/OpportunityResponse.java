package com.smartinvest.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record OpportunityResponse(
    Long id,
    String code,
    String name,
    String description,
    BigDecimal unitPrice,
    Integer unitsLeft,
    String expectedReturnPercent,
    String riskLevel,
    Integer lockInMonths,
    String exitConditions,
    String status,
    OffsetDateTime createdAt,
    OffsetDateTime updatedAt
) {}
