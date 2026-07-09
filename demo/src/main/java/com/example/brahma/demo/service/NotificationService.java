package com.example.brahma.demo.service;

import com.example.brahma.demo.config.DrawProperties;
import com.example.brahma.demo.domain.Winner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Builds a signed, time-limited payment link for a winner and "sends" it. In a
 * real system this hands off to the Email/SMS provider; here it logs the link
 * so you can copy it straight into a browser or curl.
 */
@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final DrawProperties props;

    public NotificationService(DrawProperties props) {
        this.props = props;
    }

    public void sendPaymentLink(Winner winner) {
        long expiresAt = winner.getSelectedAt().plus(props.getPaymentWindow()).toEpochMilli();
        String token = Tokens.mint(winner.getId(), expiresAt, props.getTokenSecret());
        String link = props.getBaseUrl() + "/api/payments/verify?token=" + token;
        log.info("[NOTIFY] Winner {} of draw {} — pay within {} via: {}",
                winner.getId(), winner.getDrawId(), props.getPaymentWindow(), link);
    }
}
