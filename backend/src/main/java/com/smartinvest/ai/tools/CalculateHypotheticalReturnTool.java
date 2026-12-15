package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.calculation.CalculationService;
import com.smartinvest.service.OpportunityService;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class CalculateHypotheticalReturnTool implements ToolExecutor {

    private static final String TOOL_NAME = "calculateHypotheticalReturn";
    private static final AiToolDefinition DEFINITION = buildDefinition();

    private final OpportunityService opportunityService;
    private final CalculationService calculationService;

    public CalculateHypotheticalReturnTool(OpportunityService opportunityService, CalculationService calculationService) {
        this.opportunityService = opportunityService;
        this.calculationService = calculationService;
    }

    private static AiToolDefinition buildDefinition() {
        AiToolDefinition definition = new AiToolDefinition();
        definition.setType("function");
        AiToolDefinition.Function function = new AiToolDefinition.Function();
        function.setName(TOOL_NAME);
        function.setDescription("Calculate the investment amount for an opportunity (unit price × units). Does NOT calculate expected returns as return period is unspecified.");
        
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        Map<String, Object> properties = new HashMap<>();
        
        Map<String, Object> codeParam = new HashMap<>();
        codeParam.put("type", "string");
        codeParam.put("description", "The unique code of the opportunity");
        properties.put("opportunityCode", codeParam);
        
        Map<String, Object> unitsParam = new HashMap<>();
        unitsParam.put("type", "integer");
        unitsParam.put("description", "Number of units to invest in (must be positive)");
        properties.put("units", unitsParam);
        
        parameters.put("properties", properties);
        parameters.put("required", List.of("opportunityCode", "units"));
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

        Object codeObj = arguments.get("opportunityCode");
        if (codeObj == null) {
            throw new ToolExecutionException("missing_argument", "Required argument 'opportunityCode' is missing");
        }

        String opportunityCode;
        try {
            opportunityCode = codeObj.toString().trim();
        } catch (Exception e) {
            throw new ToolExecutionException("invalid_argument", "Argument 'opportunityCode' must be a string");
        }

        if (opportunityCode.isEmpty()) {
            throw new ToolExecutionException("invalid_argument", "Argument 'opportunityCode' must not be blank");
        }

        Object unitsObj = arguments.get("units");
        if (unitsObj == null) {
            throw new ToolExecutionException("missing_argument", "Required argument 'units' is missing");
        }

        Integer units;
        try {
            if (unitsObj instanceof Number) {
                units = ((Number) unitsObj).intValue();
            } else {
                units = Integer.parseInt(unitsObj.toString());
            }
        } catch (NumberFormatException e) {
            throw new ToolExecutionException("invalid_argument", "Argument 'units' must be a valid integer");
        }

        if (units <= 0) {
            throw new ToolExecutionException("invalid_argument", "Argument 'units' must be a positive integer");
        }

        try {
            com.smartinvest.dto.OpportunityResponse opportunity = opportunityService.getOpportunityByCode(opportunityCode);

            // Availability is checked only after the positive-units validation
            // above. A null unitsLeft means availability is unknown, so the
            // calculation proceeds; zero unitsLeft rejects any positive units.
            if (opportunity.unitsLeft() != null && units > opportunity.unitsLeft()) {
                throw new ToolExecutionException("insufficient_units",
                    "Requested units (" + units + ") exceed available units (" + opportunity.unitsLeft()
                        + ") for opportunity " + opportunityCode + ".");
            }

            BigDecimal investmentAmount = calculationService.calculateInvestmentAmount(opportunity.unitPrice(), units);

            Map<String, Object> result = new HashMap<>();
            result.put("opportunityCode", opportunityCode);
            result.put("units", units);
            result.put("unitsAvailable", opportunity.unitsLeft());
            result.put("unitPrice", opportunity.unitPrice());
            result.put("investmentAmount", investmentAmount);
            result.put("expectedReturnPercent", opportunity.expectedReturnPercent());
            result.put("expectedProfit", null);
            result.put("calculationLabel",
                "Hypothetical investment amount only (unit price × units); this is not expected profit");
            result.put("note", "Expected return calculation not available - return period is unspecified. "
                + "Fees and taxes are not included and are not available in the data.");
            return result;
        } catch (ToolExecutionException e) {
            // Intentionally constructed tool errors (for example the
            // insufficient_units guard above) must not be converted below.
            throw e;
        } catch (com.smartinvest.exception.OpportunityNotFoundException e) {
            throw new ToolExecutionException("not_found", "Opportunity not found with code: " + opportunityCode);
        } catch (IllegalArgumentException e) {
            throw new ToolExecutionException("invalid_argument", e.getMessage());
        } catch (Exception e) {
            throw new ToolExecutionException("execution_failed", "Failed to calculate investment amount");
        }
    }
}