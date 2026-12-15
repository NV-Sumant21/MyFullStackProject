package com.smartinvest.dto;

public record InvestorProfileSummary(
    Long id,
    String name,
    String riskTolerance,
    String investmentHorizon
) {}