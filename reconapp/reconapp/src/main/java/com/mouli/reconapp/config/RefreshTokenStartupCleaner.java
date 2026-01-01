package com.mouli.reconapp.config;

import com.mouli.reconapp.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.stereotype.Component;

@Component
public class RefreshTokenStartupCleaner {

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    /**
     * This method runs EVERY TIME the server starts or restarts
     */
    @EventListener(ApplicationReadyEvent.class)
    public void clearRefreshTokensOnRestart() {
        refreshTokenRepository.deleteAll();
        System.out.println("✅ All refresh tokens cleared on server restart");
    }
}

