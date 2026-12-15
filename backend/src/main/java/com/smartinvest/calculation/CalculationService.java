package com.smartinvest.calculation;

import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.Map;
import java.util.HashMap;

@Service
public class CalculationService {

    public BigDecimal calculateInvestmentAmount(BigDecimal unitPrice, Integer units) {
        if (unitPrice == null) {
            throw new IllegalArgumentException("Unit price must not be null");
        }
        if (units == null || units <= 0) {
            throw new IllegalArgumentException("Units must be a positive integer");
        }
        return unitPrice.multiply(new BigDecimal(units));
    }

    public Map<String, Object> parseReturnRange(String expectedReturnPercent) {
        if (expectedReturnPercent == null || expectedReturnPercent.trim().isEmpty()) {
            throw new IllegalArgumentException("Return range must not be null or blank");
        }

        String trimmed = expectedReturnPercent.trim();
        
        if (trimmed.chars().filter(ch -> ch == '-').count() != 1) {
            throw new IllegalArgumentException("Return range must contain exactly one dash (e.g., '9-11')");
        }

        String[] parts = trimmed.split("-", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException("Return range must contain exactly one dash (e.g., '9-11')");
        }

        String minStr = parts[0].trim();
        String maxStr = parts[1].trim();

        if (minStr.isEmpty() || maxStr.isEmpty()) {
            throw new IllegalArgumentException("Return range must have both min and max values");
        }

        BigDecimal min;
        BigDecimal max;

        try {
            min = new BigDecimal(minStr);
            max = new BigDecimal(maxStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Return range min and max must be numeric values");
        }

        if (min.compareTo(BigDecimal.ZERO) < 0 || max.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Return range min and max must be non-negative");
        }

        if (min.compareTo(max) > 0) {
            throw new IllegalArgumentException("Return range min must not exceed max");
        }

        Map<String, Object> result = new HashMap<>();
        result.put("min", min);
        result.put("max", max);
        result.put("original", trimmed);
        return result;
    }
}