package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.dto.InvestorProfileSummary;
import com.smartinvest.entity.Opportunity;
import com.smartinvest.service.InvestorProfileService;
import com.smartinvest.service.OpportunityService;
import com.smartinvest.suitability.SuitabilityService;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CheckSuitabilityTool implements ToolExecutor {

    private static final String TOOL_NAME = "checkSuitability";
    private static final AiToolDefinition DEFINITION = buildDefinition();

    private final InvestorProfileService investorProfileService;
    private final OpportunityService opportunityService;
    private final SuitabilityService suitabilityService;

    public CheckSuitabilityTool(InvestorProfileService investorProfileService,
                                 OpportunityService opportunityService,
                                 SuitabilityService suitabilityService) {
        this.investorProfileService = investorProfileService;
        this.opportunityService = opportunityService;
        this.suitabilityService = suitabilityService;
    }

    private static AiToolDefinition buildDefinition() {
        AiToolDefinition definition = new AiToolDefinition();
        definition.setType("function");
        AiToolDefinition.Function function = new AiToolDefinition.Function();
        function.setName(TOOL_NAME);
        function.setDescription("Check suitability of opportunities for an investor profile. Returns matches, conflicts, and unknowns per opportunity. If opportunityCode is omitted, all active opportunities are assessed.");
        
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        Map<String, Object> properties = new HashMap<>();
        
        Map<String, Object> profileIdParam = new HashMap<>();
        profileIdParam.put("type", "integer");
        profileIdParam.put("description", "The unique ID of the investor profile");
        properties.put("profileId", profileIdParam);
        
        Map<String, Object> codeParam = new HashMap<>();
        codeParam.put("type", "string");
        codeParam.put("description", "Optional opportunity code to assess (omit to assess all active opportunities)");
        properties.put("opportunityCode", codeParam);
        
        parameters.put("properties", properties);
        parameters.put("required", List.of("profileId"));
        function.setParameters(parameters);
        definition.setFunction(function);
        return definition;
    }

    @Override
    public String getName() {
        return TOOL_NAME;
    }

    @Override
    public AiToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> arguments) {
        if (arguments == null) {
            throw new ToolExecutionException("invalid_arguments", "Arguments must not be null");
        }

        Object profileIdObj = arguments.get("profileId");
        if (profileIdObj == null) {
            throw new ToolExecutionException("missing_argument", "Required argument 'profileId' is missing");
        }

        Long profileId;
        try {
            if (profileIdObj instanceof Number) {
                profileId = ((Number) profileIdObj).longValue();
            } else {
                profileId = Long.parseLong(profileIdObj.toString());
            }
        } catch (NumberFormatException e) {
            throw new ToolExecutionException("invalid_argument", "Argument 'profileId' must be a valid integer");
        }

        if (profileId <= 0) {
            throw new ToolExecutionException("invalid_argument", "Argument 'profileId' must be a positive integer");
        }

        Object opportunityCodeObj = arguments.get("opportunityCode");
        String opportunityCode = null;
        if (opportunityCodeObj != null) {
            try {
                opportunityCode = opportunityCodeObj.toString().trim();
            } catch (Exception e) {
                throw new ToolExecutionException("invalid_argument", "Argument 'opportunityCode' must be a string");
            }
            if (opportunityCode.isEmpty()) {
                opportunityCode = null;
            }
        }

        try {
            InvestorProfileSummary profileSummary = investorProfileService.getInvestorProfileById(profileId);
            
            // Convert summary to entity-like object for suitability service
            com.smartinvest.entity.InvestorProfile profile = new com.smartinvest.entity.InvestorProfile();
            profile.setId(profileSummary.id());
            profile.setName(profileSummary.name());
            profile.setRiskTolerance(profileSummary.riskTolerance());
            profile.setInvestmentHorizon(profileSummary.investmentHorizon());
            
            List<Opportunity> opportunities;
            if (opportunityCode != null) {
                Opportunity opportunity = opportunityService.getOpportunityEntityByCode(opportunityCode);
                opportunities = List.of(opportunity);
            } else {
                opportunities = opportunityService.getActiveOpportunityEntities();
            }

            Map<String, Object> assessment = suitabilityService.assessSuitability(profile, opportunities);
            
            Map<String, Object> result = new HashMap<>();
            result.put("profileId", profileId);
            result.put("suitability", assessment);
            return result;
        } catch (com.smartinvest.exception.InvestorProfileNotFoundException e) {
            throw new ToolExecutionException("not_found", "Investor profile not found with id: " + profileId);
        } catch (com.smartinvest.exception.OpportunityNotFoundException e) {
            throw new ToolExecutionException("not_found", e.getMessage());
        } catch (Exception e) {
            throw new ToolExecutionException("execution_failed", "Failed to check suitability");
        }
    }
}