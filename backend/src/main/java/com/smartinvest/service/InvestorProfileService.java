package com.smartinvest.service;

import com.smartinvest.dto.CreateInvestorProfileRequest;
import com.smartinvest.dto.InvestorProfileResponse;
import com.smartinvest.dto.InvestorProfileSummary;
import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.exception.DuplicateEmailException;
import com.smartinvest.exception.InvestorProfileNotFoundException;
import com.smartinvest.repository.InvestorProfileRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.SQLException;

@Service
public class InvestorProfileService {

    private static final String UNIQUE_VIOLATION_SQL_STATE = "23505";
    private static final String EMAIL_UNIQUE_CONSTRAINT = "investor_profiles_email_key";

    private final InvestorProfileRepository investorProfileRepository;

    public InvestorProfileService(InvestorProfileRepository investorProfileRepository) {
        this.investorProfileRepository = investorProfileRepository;
    }

    @Transactional
    public InvestorProfileResponse createInvestorProfile(CreateInvestorProfileRequest request) {
        if (investorProfileRepository.existsByEmail(request.email())) {
            throw new DuplicateEmailException("Duplicate email address.");
        }

        InvestorProfile profile = new InvestorProfile();
        profile.setName(request.name());
        profile.setEmail(request.email());
        profile.setRiskTolerance(request.riskTolerance());
        profile.setInvestmentHorizon(request.investmentHorizon());

        try {
            InvestorProfile saved = investorProfileRepository.saveAndFlush(profile);
            return mapToResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            if (isEmailUniqueViolation(ex)) {
                throw new DuplicateEmailException("Duplicate email address.");
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public InvestorProfileSummary getInvestorProfileById(Long id) {
        InvestorProfile profile = investorProfileRepository.findById(id)
                .orElseThrow(() -> new InvestorProfileNotFoundException("Investor profile not found with id: " + id));
        return mapToProfileSummary(profile);
    }

    private boolean isEmailUniqueViolation(DataIntegrityViolationException ex) {
        Throwable cause = ex.getCause();
        while (cause != null) {
            if (cause instanceof SQLException sqlEx) {
                if (UNIQUE_VIOLATION_SQL_STATE.equals(sqlEx.getSQLState())
                        && sqlEx.getMessage() != null
                        && sqlEx.getMessage().contains(EMAIL_UNIQUE_CONSTRAINT)) {
                    return true;
                }
            }
            cause = cause.getCause();
        }
        return false;
    }

    private InvestorProfileResponse mapToResponse(InvestorProfile profile) {
        return new InvestorProfileResponse(
                profile.getId(),
                profile.getName(),
                profile.getEmail(),
                profile.getRiskTolerance(),
                profile.getInvestmentHorizon(),
                profile.getCreatedAt(),
                profile.getUpdatedAt()
        );
    }

    private InvestorProfileSummary mapToProfileSummary(InvestorProfile profile) {
        return new InvestorProfileSummary(
                profile.getId(),
                profile.getName(),
                profile.getRiskTolerance(),
                profile.getInvestmentHorizon()
        );
    }
}