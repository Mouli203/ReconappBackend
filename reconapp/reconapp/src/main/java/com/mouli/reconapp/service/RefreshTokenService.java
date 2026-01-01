package com.mouli.reconapp.service;

import com.mouli.reconapp.entity.Empolyee;
import com.mouli.reconapp.entity.RefreshToken;
import com.mouli.reconapp.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
public class RefreshTokenService {

    @Autowired
    private RefreshTokenRepository repo;

    public RefreshToken create(Empolyee empolyee, boolean rememberMe) {

        long days = rememberMe ? 30 : 1;

        RefreshToken token = new RefreshToken();
        token.setEmpolyee(empolyee);
        token.setToken(UUID.randomUUID().toString());
        token.setExpiryDate(
                Instant.now().plus(days, ChronoUnit.DAYS)
        );

        return repo.save(token);
    }

    public RefreshToken verify(String token) {

        return repo.findByToken(token)
                .filter(rt -> rt.getExpiryDate().isAfter(Instant.now()))
                .orElse(null); // ✅ RETURN NULL, NOT EXCEPTION
    }

    public void deleteByEmployee(Empolyee empolyee) {
        repo.deleteByEmpolyee(empolyee);
    }
}

