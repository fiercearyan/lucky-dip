package com.example.brahma.demo.service;

import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

import com.example.brahma.demo.config.DrawProperties;
import com.example.brahma.demo.domain.Draw;
import com.example.brahma.demo.domain.DrawState;
import com.example.brahma.demo.domain.Entry;
import com.example.brahma.demo.domain.Winner;
import com.example.brahma.demo.repo.DrawRepository;
import com.example.brahma.demo.repo.EntryRepository;
import com.example.brahma.demo.repo.WinnerRepo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The "Draw engine": exclude recent winners, select one at random, and (on a
 * forfeited winner) re-allocate to someone else until a retry cap is hit.
 */
@Service
public class DrawService {

    private static final Logger log = LoggerFactory.getLogger(DrawService.class);

    private final EligibilityService elig;
    private final NotificationService notifier;
    private final WinnerRepo winners;
    private final EntryRepository entries;
    private final DrawRepository draws;
    private final DrawProperties props;

    public DrawService(EligibilityService elig, NotificationService notifier, WinnerRepo winners,
                       EntryRepository entries, DrawRepository draws, DrawProperties props) {
        this.elig = elig;
        this.notifier = notifier;
        this.winners = winners;
        this.entries = entries;
        this.draws = draws;
        this.props = props;
    }

    /** Run a draw end-to-end: pick a winner and send the payment link. */
    public Winner runDraw(Long drawId) {
        draws.findById(drawId).orElseThrow(
                () -> new IllegalArgumentException("Unknown draw " + drawId));
        Winner winner = selectWinner(entries.findByDrawId(drawId));
        notifier.sendPaymentLink(winner);
        log.info("Draw {} run — winner {}", drawId, winner.getId());
        return winner;
    }

    /** Pick a random eligible entry, persist it as a PENDING winner, mark the draw DRAWING. */
    public Winner selectWinner(List<Entry> pool) {
        Set<String> exclude = elig.buildExclusionSet(null);
        List<Entry> eligible = pool.stream()
                .filter(e -> !exclude.contains(e.getAadhaarHash()))
                .toList();
        if (eligible.isEmpty()) {
            throw new IllegalStateException("No eligible entries to draw from");
        }

        Entry pick = eligible.get(ThreadLocalRandom.current().nextInt(eligible.size()));
        Winner winner = winners.save(new Winner(pick.getDrawId(), pick.getAadhaarHash(), Instant.now()));

        draws.findById(pick.getDrawId()).ifPresent(draw -> {
            draw.setState(DrawState.DRAWING);
            draws.save(draw);
            log.info("Draw {} now DRAWING with winner {}", draw.getDrawId(), winner.getId());
        });
        return winner;
    }

    /** Re-run a draw after a forfeit, up to {@code maxRetries} times. */
    public Winner reallocate(Draw draw) {
        draw.incrementRetry();
        if (draw.getRetryCount() > props.getMaxRetries()) {
            draw.close();
            draws.save(draw);
            log.warn("Draw {} abandoned after {} retries", draw.getDrawId(), draw.getRetryCount());
            return null;
        }
        draws.save(draw);

        Winner winner = selectWinner(entries.findByDrawId(draw.getDrawId()));
        notifier.sendPaymentLink(winner);
        log.info("Draw {} reallocated to winner {} (retry {})",
                draw.getDrawId(), winner.getId(), draw.getRetryCount());
        return winner;
    }
}
