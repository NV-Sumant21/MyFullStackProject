package com.smartinvest.service;

import com.smartinvest.dto.CreateInvestorProfileRequest;
import com.smartinvest.dto.InvestorProfileResponse;
import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.exception.DuplicateEmailException;
import com.smartinvest.repository.InvestorProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.sql.SQLException;
import java.time.OffsetDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class InvestorProfileServiceTest {

    @Mock
    private InvestorProfileRepository investorProfileRepository;

    @InjectMocks
    private InvestorProfileService investorProfileService;

    private CreateInvestorProfileRequest request() {
        return new CreateInvestorProfileRequest(
            "Test Investor",
            "test-investor@example.com",
            "Medium",
            "Long-term"
        );
    }

    @Test
    void createInvestorProfileReturnsMappedResponse() {
        InvestorProfile saved = new InvestorProfile();
        saved.setId(1L);
        saved.setName("Test Investor");
        saved.setEmail("test-investor@example.com");
        saved.setRiskTolerance("Medium");
        saved.setInvestmentHorizon("Long-term");
        saved.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        saved.setUpdatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));

        when(investorProfileRepository.existsByEmail("test-investor@example.com")).thenReturn(false);
        when(investorProfileRepository.saveAndFlush(ArgumentMatchers.any(InvestorProfile.class))).thenReturn(saved);

        InvestorProfileResponse response = investorProfileService.createInvestorProfile(request());

        assertThat(response.id()).isEqualTo(1L);
        assertThat(response.name()).isEqualTo("Test Investor");
        assertThat(response.email()).isEqualTo("test-investor@example.com");
        assertThat(response.riskTolerance()).isEqualTo("Medium");
        assertThat(response.investmentHorizon()).isEqualTo("Long-term");
        assertThat(response.createdAt()).isEqualTo(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        assertThat(response.updatedAt()).isEqualTo(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
    }

    @Test
    void createInvestorProfileThrowsWhenEmailExists() {
        when(investorProfileRepository.existsByEmail("test-investor@example.com")).thenReturn(true);

        assertThatThrownBy(() -> investorProfileService.createInvestorProfile(request()))
            .isInstanceOf(DuplicateEmailException.class)
            .hasMessage("Duplicate email address.");
    }

    @Test
    void createInvestorProfileThrowsOnUniqueConstraintViolation() {
        DataIntegrityViolationException dive = new DataIntegrityViolationException(
            "Unique constraint violation",
            new SQLException("duplicate key value violates unique constraint \"investor_profiles_email_key\"", "23505")
        );

        when(investorProfileRepository.existsByEmail("test-investor@example.com")).thenReturn(false);
        when(investorProfileRepository.saveAndFlush(ArgumentMatchers.any(InvestorProfile.class))).thenThrow(dive);

        assertThatThrownBy(() -> investorProfileService.createInvestorProfile(request()))
            .isInstanceOf(DuplicateEmailException.class)
            .hasMessage("Duplicate email address.");
    }

    @Test
    void createInvestorProfileRethrowsUnrelatedDataIntegrityViolation() {
        DataIntegrityViolationException dive = new DataIntegrityViolationException(
            "Check constraint violation",
            new SQLException("check constraint violated", "23514")
        );

        when(investorProfileRepository.existsByEmail("test-investor@example.com")).thenReturn(false);
        when(investorProfileRepository.saveAndFlush(ArgumentMatchers.any(InvestorProfile.class))).thenThrow(dive);

        assertThatThrownBy(() -> investorProfileService.createInvestorProfile(request()))
            .isSameAs(dive);
    }
}
