package com.example.brahma.demo.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tunables bound from {@code brahma.draw.*} in application.properties.
 * (The sweep interval is read directly by the {@code @Scheduled} sweep and is
 * therefore not bound here.)
 */
@ConfigurationProperties(prefix = "brahma.draw")
public class DrawProperties {

    /** How many most-recent winners are excluded from new draws (anti-repeat cooldown). */
    private int cooldownWindow = 5;

    /** How many winners each draw invites (the prize slots). */
    private int winnerCount = 10;

    /** How many extra standbys to pre-select behind the winners, to cover forfeits. */
    private int bufferSize = 30;

    /** How long a selected winner has to pay before the slot is reallocated. */
    private Duration paymentWindow = Duration.ofHours(24);

    /** HMAC secret for signing payment tokens. Override in production. */
    private String tokenSecret = "dev-secret-change-me";

    /** Base URL used when building payment links. */
    private String baseUrl = "http://localhost:8080";

    public int getCooldownWindow() {
        return cooldownWindow;
    }

    public void setCooldownWindow(int cooldownWindow) {
        this.cooldownWindow = cooldownWindow;
    }

    public int getWinnerCount() {
        return winnerCount;
    }

    public void setWinnerCount(int winnerCount) {
        this.winnerCount = winnerCount;
    }

    public int getBufferSize() {
        return bufferSize;
    }

    public void setBufferSize(int bufferSize) {
        this.bufferSize = bufferSize;
    }

    public Duration getPaymentWindow() {
        return paymentWindow;
    }

    public void setPaymentWindow(Duration paymentWindow) {
        this.paymentWindow = paymentWindow;
    }

    public String getTokenSecret() {
        return tokenSecret;
    }

    public void setTokenSecret(String tokenSecret) {
        this.tokenSecret = tokenSecret;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }
}
