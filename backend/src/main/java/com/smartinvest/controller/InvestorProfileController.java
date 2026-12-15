package com.smartinvest.controller;

import com.smartinvest.dto.CreateInvestorProfileRequest;
import com.smartinvest.dto.InvestorProfileResponse;
import com.smartinvest.service.InvestorProfileService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/profiles")
public class InvestorProfileController {

    private final InvestorProfileService investorProfileService;

    public InvestorProfileController(InvestorProfileService investorProfileService) {
        this.investorProfileService = investorProfileService;
    }

    @PostMapping
    public ResponseEntity<InvestorProfileResponse> createInvestorProfile(
            @Valid @RequestBody CreateInvestorProfileRequest request) {
        InvestorProfileResponse response = investorProfileService.createInvestorProfile(request);
        return ResponseEntity.status(201).body(response);
    }
}
