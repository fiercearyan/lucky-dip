package com.example.brahma.demo.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import com.example.brahma.demo.config.DrawProperties;
import com.example.brahma.demo.domain.Draw;
import com.example.brahma.demo.domain.DrawState;
import com.example.brahma.demo.domain.Status;
import com.example.brahma.demo.domain.Winner;
import com.example.brahma.demo.repo.DrawRepository;
import com.example.brahma.demo.repo.EntryRepository;
import com.example.brahma.demo.repo.WinnerRepo;
import com.example.brahma.demo.selector.ReservoirWinnerSelector;
import com.example.brahma.demo.selector.WinnerSelector;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * The "Draw engine": exclude recent winners, then use the {@link WinnerSelector}
 * to draw {@code winnerCount} winners plus a {@code bufferSize} standby buffer in
 * one shot. Winners are invited to pay; standbys wait. When a winner forfeits,
 * the lowest-ranked standby is promoted and invited in their place.
 */
@Service
public class DrawService {

    private static final Logger log = LoggerFactory.getLogger(DrawService.class);

    private final EligibilityService elig;
    private final NotificationService notifier;
    private final WinnerRepo winners;
    private final EntryRepository entries;
    private final DrawRepository draws;
    private final ReservoirWinnerSelector selector;
    private final DrawProperties props;

    public DrawService(EligibilityService elig, NotificationService notifier, WinnerRepo winners,
                       EntryRepository entries, DrawRepository draws, ReservoirWinnerSelector selector,
                       DrawProperties props) {
        this.elig = elig;
        this.notifier = notifier;
        this.winners = winners;
        this.entries = entries;
        this.draws = draws;
        this.selector = selector;
        this.props = props;
    }

    /**
     * Run a draw end-to-end: draw the winners + standby buffer, invite the
     * winners to pay, and return the invited winners.
     */
    public List<Winner> runDraw(Long drawId) {
        Draw draw = draws.findById(drawId).orElseThrow(
                () -> new IllegalArgumentException("Unknown draw " + drawId));

        Set<String> exclude = elig.buildExclusionSet(drawId);
        int slots = props.getWinnerCount() + props.getBufferSize();

        // Stream the entry pool through the reservoir sampler: a single pass with
        // O(slots) memory, so even a 100M-entry draw never lands in the heap.
        List<String> picked;
        try (Stream<EntryRepository.HashOnly> pool = entries.streamByDrawId(drawId)) {
            picked = selector.select(
                    pool.map(EntryRepository.HashOnly::getAadhaarHash)
                            .filter(hash -> !exclude.contains(hash))
                            .iterator(),
                    slots);
        }
        if (picked.isEmpty()) {
            throw new IllegalStateException("No eligible entries to draw from");
        }

        List<Winner> invited = new ArrayList<>();
        for (int rank = 0; rank < picked.size(); rank++) {
            boolean isWinner = rank < props.getWinnerCount();
            Status status = isWinner ? Status.PENDING : Status.STANDBY;
            Winner w = winners.save(new Winner(drawId, picked.get(rank), Instant.now(), rank, status));
            if (isWinner) {
                notifier.sendPaymentLink(w);
                invited.add(w);
            }
        }

        draw.setState(DrawState.DRAWING);
        draws.save(draw);
        log.info("Draw {} run — {} winners invited, {} in standby buffer",
                drawId, invited.size(), picked.size() - invited.size());
        return invited;
    }

    /**
     * Promote the next standby in a draw's buffer to an invited winner and send
     * the payment link. Returns the promoted winner, or {@code null} if the
     * buffer is exhausted (in which case the draw is closed if fully resolved).
     */
    public Winner promoteFromBuffer(Long drawId) {
        List<Winner> standbys = winners.findByDrawIdAndStatusOrderByRankAsc(drawId, Status.STANDBY);
        if (standbys.isEmpty()) {
            log.warn("Draw {} buffer exhausted — no standby to promote", drawId);
            maybeCloseDraw(drawId);
            return null;
        }
        Winner next = standbys.get(0);
        next.setStatus(Status.PENDING);
        next.setSelectedAt(Instant.now()); // payment clock starts when invited
        winners.save(next);
        notifier.sendPaymentLink(next);
        log.info("Draw {} promoted standby {} (rank {}) to winner", drawId, next.getId(), next.getRank());
        return next;
    }

    /** Close a draw once no winners are still awaiting payment and the buffer is empty. */
    public void maybeCloseDraw(Long drawId) {
        long pending = winners.countByDrawIdAndStatus(drawId, Status.PENDING);
        long standby = winners.countByDrawIdAndStatus(drawId, Status.STANDBY);
        if (pending == 0 && standby == 0) {
            draws.findById(drawId).ifPresent(draw -> {
                draw.close();
                draws.save(draw);
                log.info("Draw {} closed — all winners resolved", drawId);
            });
        }
    }
}
