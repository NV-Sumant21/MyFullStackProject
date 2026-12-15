package com.smartinvest.repository;

import com.smartinvest.AbstractIntegrationTest;
import com.smartinvest.entity.InvestorProfile;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class InvestorProfileRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private InvestorProfileRepository investorProfileRepository;

    @Test
    void findByEmailReturnsExistingInvestorProfile() {
        InvestorProfile profile = new InvestorProfile();
        profile.setName("Test Investor");
        profile.setEmail("test-profile-001@example.com");
        profile.setRiskTolerance("Medium");
        profile.setInvestmentHorizon("Long-term");
        investorProfileRepository.save(profile);

        Optional<InvestorProfile> found = investorProfileRepository.findByEmail("test-profile-001@example.com");

        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("test-profile-001@example.com");
        assertThat(found.get().getName()).isEqualTo("Test Investor");
    }

    @Test
    void findByEmailReturnsEmptyForUnknownEmail() {
        Optional<InvestorProfile> found = investorProfileRepository.findByEmail("nonexistent-profile@example.com");

        assertThat(found).isEmpty();
    }

    @Test
    void existsByEmailReturnsTrueForExistingEmail() {
        InvestorProfile profile = new InvestorProfile();
        profile.setName("Test Investor 2");
        profile.setEmail("test-profile-002@example.com");
        profile.setRiskTolerance("Low");
        profile.setInvestmentHorizon("Short-term");
        investorProfileRepository.save(profile);

        boolean exists = investorProfileRepository.existsByEmail("test-profile-002@example.com");

        assertThat(exists).isTrue();
    }

    @Test
    void existsByEmailReturnsFalseForUnknownEmail() {
        boolean exists = investorProfileRepository.existsByEmail("nonexistent-profile-002@example.com");

        assertThat(exists).isFalse();
    }
}
