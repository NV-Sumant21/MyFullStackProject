package com.smartinvest.exception;

import com.smartinvest.controller.InvestorProfileController;
import com.smartinvest.controller.OpportunityController;
import com.smartinvest.dto.CreateInvestorProfileRequest;
import com.smartinvest.service.InvestorProfileService;
import com.smartinvest.service.OpportunityService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class GlobalExceptionHandlerTest {

    private MockMvc mockMvc;
    private OpportunityService opportunityService;
    private InvestorProfileService investorProfileService;

    @BeforeEach
    void setUp() {
        opportunityService = mock(OpportunityService.class);
        investorProfileService = mock(InvestorProfileService.class);

        mockMvc = MockMvcBuilders
            .standaloneSetup(
                new OpportunityController(opportunityService),
                new InvestorProfileController(investorProfileService)
            )
            .setControllerAdvice(new GlobalExceptionHandler())
            .setValidator(new LocalValidatorFactoryBean())
            .build();
    }

    @Test
    void opportunityNotFoundExceptionReturns404() throws Exception {
        when(opportunityService.getOpportunityByCode("OPP-999"))
            .thenThrow(new OpportunityNotFoundException("Opportunity not found with code: OPP-999"));

        mockMvc.perform(get("/api/opportunities/OPP-999"))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.status").value(404))
            .andExpect(jsonPath("$.error").value("Not Found"))
            .andExpect(jsonPath("$.message").value("Opportunity not found with code: OPP-999"))
            .andExpect(jsonPath("$.path").value("/api/opportunities/OPP-999"));
    }

    @Test
    void duplicateEmailExceptionReturns409() throws Exception {
        when(investorProfileService.createInvestorProfile(any(CreateInvestorProfileRequest.class)))
            .thenThrow(new DuplicateEmailException("Duplicate email address."));

        mockMvc.perform(post("/api/profiles")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "name": "Test Investor",
                      "email": "duplicate@example.com",
                      "riskTolerance": "Medium",
                      "investmentHorizon": "5 years"
                    }
                    """))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.status").value(409))
            .andExpect(jsonPath("$.error").value("Conflict"))
            .andExpect(jsonPath("$.message").value("Duplicate email address."))
            .andExpect(jsonPath("$.path").value("/api/profiles"));
    }

    @Test
    void methodArgumentNotValidExceptionReturns400WithFieldMessage() throws Exception {
        mockMvc.perform(post("/api/opportunities/compare")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                      "codes": []
                    }
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value(containsString("codes: must not be empty")))
            .andExpect(jsonPath("$.message").value(containsString("codes: size must be between 2 and 5")))
            .andExpect(jsonPath("$.path").value("/api/opportunities/compare"));
    }

    @Test
    void httpMessageNotReadableExceptionReturns400() throws Exception {
        mockMvc.perform(post("/api/opportunities/compare")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.status").value(400))
            .andExpect(jsonPath("$.error").value("Bad Request"))
            .andExpect(jsonPath("$.message").value("Malformed request body"))
            .andExpect(jsonPath("$.path").value("/api/opportunities/compare"));
    }
}
