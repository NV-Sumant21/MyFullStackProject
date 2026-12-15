package com.smartinvest.calculation;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CalculationServiceTest {

    private final CalculationService service = new CalculationService();

    @Test
    void calculateInvestmentAmountReturnsCorrectProduct() {
        BigDecimal unitPrice = new BigDecimal("100.50");
        Integer units = 10;

        BigDecimal result = service.calculateInvestmentAmount(unitPrice, units);

        assertThat(result).isEqualByComparingTo(new BigDecimal("1005.00"));
    }

    @Test
    void calculateInvestmentAmountPreservesBigDecimalPrecision() {
        BigDecimal unitPrice = new BigDecimal("123.456");
        Integer units = 3;

        BigDecimal result = service.calculateInvestmentAmount(unitPrice, units);

        assertThat(result).isEqualByComparingTo(new BigDecimal("370.368"));
    }

    @Test
    void calculateInvestmentAmountThrowsForNullUnitPrice() {
        assertThatThrownBy(() -> service.calculateInvestmentAmount(null, 10))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Unit price must not be null");
    }

    @Test
    void calculateInvestmentAmountThrowsForNullUnits() {
        assertThatThrownBy(() -> service.calculateInvestmentAmount(new BigDecimal("100"), null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Units must be a positive integer");
    }

    @Test
    void calculateInvestmentAmountThrowsForZeroUnits() {
        assertThatThrownBy(() -> service.calculateInvestmentAmount(new BigDecimal("100"), 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Units must be a positive integer");
    }

    @Test
    void calculateInvestmentAmountThrowsForNegativeUnits() {
        assertThatThrownBy(() -> service.calculateInvestmentAmount(new BigDecimal("100"), -5))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Units must be a positive integer");
    }

    @Test
    void parseReturnRangeReturnsMinMaxAndOriginal() {
        Map<String, Object> result = service.parseReturnRange("9-11");

        assertThat(result).containsKeys("min", "max", "original");
        assertThat(result.get("min")).isInstanceOf(BigDecimal.class);
        assertThat(result.get("max")).isInstanceOf(BigDecimal.class);
        assertThat(((BigDecimal) result.get("min"))).isEqualByComparingTo(new BigDecimal("9"));
        assertThat(((BigDecimal) result.get("max"))).isEqualByComparingTo(new BigDecimal("11"));
        assertThat(result.get("original")).isEqualTo("9-11");
    }

    @Test
    void parseReturnRangePreservesOriginalTrimmedInput() {
        Map<String, Object> result = service.parseReturnRange("  12.5-16.8  ");

        assertThat(result.get("original")).isEqualTo("12.5-16.8");
        assertThat(((BigDecimal) result.get("min"))).isEqualByComparingTo(new BigDecimal("12.5"));
        assertThat(((BigDecimal) result.get("max"))).isEqualByComparingTo(new BigDecimal("16.8"));
    }

    @Test
    void parseReturnRangeThrowsForNullInput() {
        assertThatThrownBy(() -> service.parseReturnRange(null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must not be null or blank");
    }

    @Test
    void parseReturnRangeThrowsForBlankInput() {
        assertThatThrownBy(() -> service.parseReturnRange(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must not be null or blank");

        assertThatThrownBy(() -> service.parseReturnRange("   "))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must not be null or blank");
    }

    @Test
    void parseReturnRangeThrowsForNoDash() {
        assertThatThrownBy(() -> service.parseReturnRange("9"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must contain exactly one dash (e.g., '9-11')");

        assertThatThrownBy(() -> service.parseReturnRange("9 11"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must contain exactly one dash (e.g., '9-11')");
    }

    @Test
    void parseReturnRangeThrowsForMultipleDashes() {
        assertThatThrownBy(() -> service.parseReturnRange("9-11-13"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must contain exactly one dash (e.g., '9-11')");

        assertThatThrownBy(() -> service.parseReturnRange("-5-11"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must contain exactly one dash (e.g., '9-11')");

        assertThatThrownBy(() -> service.parseReturnRange("9--11"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must contain exactly one dash (e.g., '9-11')");
    }

    @Test
    void parseReturnRangeThrowsForNonNumericMin() {
        assertThatThrownBy(() -> service.parseReturnRange("a-11"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range min and max must be numeric values");
    }

    @Test
    void parseReturnRangeThrowsForNonNumericMax() {
        assertThatThrownBy(() -> service.parseReturnRange("9-b"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range min and max must be numeric values");
    }

    @Test
    void parseReturnRangeThrowsForEmptyMin() {
        assertThatThrownBy(() -> service.parseReturnRange("-11"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must have both min and max values");
    }

    @Test
    void parseReturnRangeThrowsForEmptyMax() {
        assertThatThrownBy(() -> service.parseReturnRange("9-"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range must have both min and max values");
    }

    @Test
    void parseReturnRangeThrowsForReversedRange() {
        assertThatThrownBy(() -> service.parseReturnRange("11-9"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Return range min must not exceed max");
    }
}