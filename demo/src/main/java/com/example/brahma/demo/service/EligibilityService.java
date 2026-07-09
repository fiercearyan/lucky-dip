package com.example.brahma.demo.service;

import java.util.Set;
import java.util.stream.Collectors;

import com.example.brahma.demo.config.DrawProperties;
import com.example.brahma.demo.domain.Winner;
import com.example.brahma.demo.repo.WinnerRepo;
import org.springframework.stereotype.Service;

/**
 * Enforces the anti-repeat rule: the {@code cooldownWindow} most-recent winners
 * are excluded, so the same person cannot win twice in quick succession.
 */
@Service
public class EligibilityService {

    private final WinnerRepo winners;
    private final DrawProperties props;

    public EligibilityService(WinnerRepo winners, DrawProperties props) {
        this.winners = winners;
        this.props = props;
    }

    /** Hashes of the last N winners — nobody in this set may be drawn or enter. */
    public Set<String> buildExclusionSet(Long drawId) {
        return winners.lastNWinners(props.getCooldownWindow()).stream()
                .map(Winner::getAadhaarHash)
                .collect(Collectors.toSet());
    }

    public boolean isEligible(String aadhaarHash) {
        return !buildExclusionSet(null).contains(aadhaarHash);
    }
}
