package com.mouli.reconapp.repository;


import com.mouli.reconapp.entity.PasswordResetOtp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PasswordResetOtpRepository
        extends JpaRepository<PasswordResetOtp, Long> {

    void deleteByEmail(String email);

    Optional<PasswordResetOtp> findByEmailAndOtpAndVerifiedFalse(
            String email, String otp);

    Optional<PasswordResetOtp> findTopByEmailAndVerifiedTrueOrderByExpiryTimeDesc(
            String email);
}
