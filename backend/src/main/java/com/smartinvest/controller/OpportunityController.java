package com.smartinvest.controller;

import com.smartinvest.dto.CompareOpportunitiesRequest;
import com.smartinvest.dto.CompareOpportunitiesResponse;
import com.smartinvest.dto.OpportunityResponse;
import com.smartinvest.service.OpportunityService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/opportunities")
public class OpportunityController {

    private final OpportunityService opportunityService;

    public OpportunityController(OpportunityService opportunityService) {
        this.opportunityService = opportunityService;
    }

    @GetMapping
    public ResponseEntity<List<OpportunityResponse>> listActiveOpportunities() {
        List<OpportunityResponse> opportunities = opportunityService.listActiveOpportunities();
        return ResponseEntity.ok(opportunities);
    }

    @GetMapping("/{code}")
    public ResponseEntity<OpportunityResponse> getOpportunityByCode(@PathVariable String code) {
        OpportunityResponse opportunity = opportunityService.getOpportunityByCode(code);
        return ResponseEntity.ok(opportunity);
    }

    @PostMapping("/compare")
    public ResponseEntity<CompareOpportunitiesResponse> compareOpportunities(
            @Valid @RequestBody CompareOpportunitiesRequest request) {
        CompareOpportunitiesResponse response = opportunityService.compareOpportunities(request);
        return ResponseEntity.ok(response);
    }
}
