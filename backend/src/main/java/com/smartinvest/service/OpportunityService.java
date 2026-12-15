package com.smartinvest.service;

import com.smartinvest.dto.CompareOpportunitiesResponse;
import com.smartinvest.dto.OpportunityResponse;
import com.smartinvest.entity.Opportunity;
import com.smartinvest.exception.OpportunityNotFoundException;
import com.smartinvest.repository.OpportunityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class OpportunityService {

    private final OpportunityRepository opportunityRepository;

    public OpportunityService(OpportunityRepository opportunityRepository) {
        this.opportunityRepository = opportunityRepository;
    }

    @Transactional(readOnly = true)
    public OpportunityResponse getOpportunityByCode(String code) {
        Opportunity opportunity = opportunityRepository.findByCode(code)
                .orElseThrow(() -> new OpportunityNotFoundException("Opportunity not found with code: " + code));
        return mapToResponse(opportunity);
    }

    @Transactional(readOnly = true)
    public CompareOpportunitiesResponse compareOpportunities(com.smartinvest.dto.CompareOpportunitiesRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("CompareOpportunitiesRequest must not be null");
        }
        if (request.codes() == null) {
            throw new IllegalArgumentException("Opportunity codes must not be null");
        }

        List<String> codes = request.codes();
        if (codes.size() != new java.util.HashSet<>(codes).size()) {
            throw new IllegalArgumentException("Duplicate opportunity codes are not allowed in comparison request");
        }

        List<OpportunityResponse> responses = new ArrayList<>();
        List<String> unknownCodes = new ArrayList<>();

        for (String code : codes) {
            Opportunity opportunity = opportunityRepository.findByCode(code).orElse(null);
            if (opportunity == null) {
                unknownCodes.add(code);
            } else {
                responses.add(mapToResponse(opportunity));
            }
        }

        if (!unknownCodes.isEmpty()) {
            throw new OpportunityNotFoundException("Opportunities not found with codes: " + String.join(", ", unknownCodes));
        }

        return new CompareOpportunitiesResponse(responses);
    }

    @Transactional(readOnly = true)
    public List<OpportunityResponse> listActiveOpportunities() {
        List<Opportunity> opportunities = opportunityRepository.findByStatusOrderByCode("active");
        return opportunities.stream()
                .map(this::mapToResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public Opportunity getOpportunityEntityByCode(String code) {
        return opportunityRepository.findByCode(code)
                .orElseThrow(() -> new OpportunityNotFoundException("Opportunity not found with code: " + code));
    }

    @Transactional(readOnly = true)
    public List<Opportunity> getActiveOpportunityEntities() {
        return opportunityRepository.findByStatusOrderByCode("active");
    }

    private OpportunityResponse mapToResponse(Opportunity opportunity) {
        return new OpportunityResponse(
                opportunity.getId(),
                opportunity.getCode(),
                opportunity.getName(),
                opportunity.getDescription(),
                opportunity.getUnitPrice(),
                opportunity.getUnitsLeft(),
                opportunity.getExpectedReturnPercent(),
                opportunity.getRiskLevel(),
                opportunity.getLockInMonths(),
                opportunity.getExitConditions(),
                opportunity.getStatus(),
                opportunity.getCreatedAt(),
                opportunity.getUpdatedAt()
        );
    }
}
