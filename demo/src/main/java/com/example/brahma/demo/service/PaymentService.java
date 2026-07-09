package com.example.brahma.demo.service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import com.example.brahma.demo.config.DrawProperties;
import com.example.brahma.demo.domain.Status;
import com.example.brahma.demo.domain.Winner;
import com.example.brahma.demo.repo.WinnerRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Verifies payment tokens and, on expiry, forfeits the winner and asks the
 * draw engine to re-allocate. A scheduled sweep catches winners who never pay.
 */
@Service
public class PaymentService {

    private static final Logger log = LoggerFactory.getLogger(PaymentService.class);

    private final WinnerRepo winners;
    private final DrawProperties props;
    private final DrawService drawService;

    public PaymentService(WinnerRepo winners, DrawProperties props, DrawService drawService) {
        this.winners = winners;
        this.props = props;
        this.drawService = drawService;
    }

    /** True if the token is valid, unexpired, and the winner was still PENDING. */
    public boolean verifyPayment(String token) {
        Optional<String> subject = Tokens.verify(token, props.getTokenSecret());
        if (subject.isEmpty()) {
            return false;
        }
        Winner winner = winners.findById(subject.get()).orElse(null);
        if (winner == null || winner.getStatus() != Status.PENDING) {
            return false;
        }
        winner.markPaid();
        winners.save(winner);
        drawService.maybeCloseDraw(winner.getDrawId());
        log.info("Payment verified for winner {} (draw {})", winner.getId(), winner.getDrawId());
        return true;
    }

    /** Forfeit a winner who didn't pay in time and promote the next standby. */
    public void onExpiry(Winner winner) {
        winner.markForfeited();
        winners.save(winner);
        log.info("Winner {} forfeited (draw {}); promoting from buffer", winner.getId(), winner.getDrawId());
        drawService.promoteFromBuffer(winner.getDrawId());
    }

    /** Background sweep: forfeit every PENDING winner past their payment window. */
    @Scheduled(fixedDelayString = "${brahma.draw.sweep-interval}")
    public int sweepExpired() {
        Instant cutoff = Instant.now().minus(props.getPaymentWindow());
        List<Winner> expired = winners.findByStatusAndSelectedAtLessThan(Status.PENDING, cutoff);
        for (Winner winner : expired) {
            onExpiry(winner);
        }
        if (!expired.isEmpty()) {
            log.info("Swept {} expired winner(s)", expired.size());
        }
        return expired.size();
    }
}
