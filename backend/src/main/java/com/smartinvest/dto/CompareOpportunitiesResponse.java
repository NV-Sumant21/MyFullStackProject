package com.smartinvest.dto;

import java.util.List;

public record CompareOpportunitiesResponse(
    List<OpportunityResponse> opportunities
) {}
