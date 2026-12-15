package com.smartinvest.suitability;

import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.entity.Opportunity;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class SuitabilityService {

    private static final int LONG_TERM_THRESHOLD_MONTHS = 36;

    public Map<String, Object> assessSuitability(InvestorProfile profile, List<Opportunity> opportunities) {
        Map<String, Object> result = new HashMap<>();

        for (Opportunity opportunity : opportunities) {
            Map<String, Object> opportunityAssessment = new HashMap<>();
            List<String> matches = new ArrayList<>();
            List<String> conflicts = new ArrayList<>();
            List<String> unknowns = new ArrayList<>();

            assessRisk(profile, opportunity, matches, conflicts, unknowns);
            assessHorizon(profile, opportunity, matches, conflicts, unknowns);
            assessBudget(unknowns);
            assessLiquidity(unknowns);

            opportunityAssessment.put("matches", matches);
            opportunityAssessment.put("conflicts", conflicts);
            opportunityAssessment.put("unknowns", unknowns);

            result.put(opportunity.getCode(), opportunityAssessment);
        }

        return result;
    }

    private void assessRisk(InvestorProfile profile, Opportunity opportunity,
                            List<String> matches, List<String> conflicts, List<String> unknowns) {
        String profileRisk = profile.getRiskTolerance();
        String opportunityRisk = opportunity.getRiskLevel();

        if (isBlank(profileRisk) || isBlank(opportunityRisk)) {
            unknowns.add("riskTolerance: " + (isBlank(profileRisk) ? "not specified in profile" : "not specified in opportunity"));
            return;
        }

        String profileRiskNorm = normalizeRisk(profileRisk);
        String opportunityRiskNorm = normalizeRisk(opportunityRisk);

        if (!isValidRisk(profileRiskNorm) || !isValidRisk(opportunityRiskNorm)) {
            unknowns.add("riskTolerance: unrecognized value(s)");
            return;
        }

        if (profileRiskNorm.equalsIgnoreCase(opportunityRiskNorm)) {
            matches.add("riskTolerance: " + profileRiskNorm + " matches " + opportunityRiskNorm);
        } else {
            conflicts.add("riskTolerance: " + profileRiskNorm + " conflicts with " + opportunityRiskNorm);
        }
    }

    private void assessHorizon(InvestorProfile profile, Opportunity opportunity,
                               List<String> matches, List<String> conflicts, List<String> unknowns) {
        String profileHorizon = profile.getInvestmentHorizon();
        Integer opportunityLockIn = opportunity.getLockInMonths();

        if (isBlank(profileHorizon) || opportunityLockIn == null) {
            unknowns.add("investmentHorizon: " + 
                (isBlank(profileHorizon) ? "not specified in profile" : "lock-in period not specified in opportunity"));
            return;
        }

        String horizonNorm = normalizeHorizon(profileHorizon);

        if (!isValidHorizon(horizonNorm)) {
            unknowns.add("investmentHorizon: unrecognized value");
            return;
        }

        if ("long-term".equalsIgnoreCase(horizonNorm)) {
            if (opportunityLockIn >= LONG_TERM_THRESHOLD_MONTHS) {
                matches.add("investmentHorizon: Long-term matches lock-in " + opportunityLockIn + " months (>= " + LONG_TERM_THRESHOLD_MONTHS + ")");
            } else {
                conflicts.add("investmentHorizon: Long-term conflicts with lock-in " + opportunityLockIn + " months (< " + LONG_TERM_THRESHOLD_MONTHS + ")");
            }
        } else {
            unknowns.add("investmentHorizon: suitability for '" + horizonNorm + "' horizon not defined (only Long-term has explicit threshold)");
        }
    }

    private void assessBudget(List<String> unknowns) {
        unknowns.add("budget: budget information not available in profile");
    }

    private void assessLiquidity(List<String> unknowns) {
        unknowns.add("liquidity: liquidity need information not available in profile");
    }

    private boolean isBlank(String str) {
        return str == null || str.trim().isEmpty();
    }

    private String normalizeRisk(String risk) {
        return risk.trim().toLowerCase();
    }

    private String normalizeHorizon(String horizon) {
        return horizon.trim().toLowerCase();
    }

    private boolean isValidRisk(String risk) {
        return "low".equals(risk) || "medium".equals(risk) || "high".equals(risk);
    }

    private boolean isValidHorizon(String horizon) {
        return "short-term".equals(horizon) || "medium-term".equals(horizon) || "long-term".equals(horizon);
    }
}