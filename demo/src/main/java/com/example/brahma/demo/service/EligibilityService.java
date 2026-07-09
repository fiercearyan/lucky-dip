package com.example.brahma.demo.service;

import java.util.Set;
import java.util.stream.Collectors;

import com.example.brahma.demo.config.DrawProperties;
import com.example.brahma.demo.domain.Status;
import com.example.brahma.demo.domain.Winner;
import com.example.brahma.demo.repo.WinnerRepo;
import org.springframework.stereotype.Service;

/**
 * Enforces the anti-repeat rule: the {@code cooldownWindow} most-recent actual
 * winners (those who took a prize, i.e. PAID) are excluded, so the same person
 * cannot win twice in quick succession. Standby-buffer candidates who never won
 * are not penalised.
 */
@Service
public class EligibilityService {

    private final WinnerRepo winners;
    private final DrawProperties props;

    public EligibilityService(WinnerRepo winners, DrawProperties props) {
        this.winners = winners;
        this.props = props;
    }

    /** Hashes of the last N paid winners — nobody in this set may be drawn or enter. */
    // SCALABILITY (100M users): isEligible() calls this on every ingest, so it
    // fires a Mongo query per entry for a set that only changes when a draw
    // produces a new PAID winner. Cache the exclusion set in Redis (one small
    // key, keyed by the cooldown window) and invalidate it on each new PAID
    // winner, so the hot ingest path never hits Mongo for this check.
    public Set<String> buildExclusionSet(Long drawId) {
        return winners.recentWinners(Status.PAID, props.getCooldownWindow()).stream()
                .map(Winner::getAadhaarHash)
                .collect(Collectors.toSet());
    }

    public boolean isEligible(String aadhaarHash) {
        return !buildExclusionSet(null).contains(aadhaarHash);
    }
}
