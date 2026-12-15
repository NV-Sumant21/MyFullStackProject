package com.smartinvest.repository;

import com.smartinvest.entity.InvestorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface InvestorProfileRepository extends JpaRepository<InvestorProfile, Long> {

    Optional<InvestorProfile> findByEmail(String email);

    boolean existsByEmail(String email);
}
