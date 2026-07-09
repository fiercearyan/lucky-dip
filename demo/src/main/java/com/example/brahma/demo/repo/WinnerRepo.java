package com.example.brahma.demo.repo;

import java.time.Instant;
import java.util.List;

import com.example.brahma.demo.domain.Status;
import com.example.brahma.demo.domain.Winner;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface WinnerRepo extends MongoRepository<Winner, String> {

    List<Winner> findByStatusOrderBySelectedAtDesc(Status status, Pageable pageable);

    /** The {@code n} most-recent winners in a given status (used for the anti-repeat cooldown). */
    default List<Winner> recentWinners(Status status, int n) {
        return findByStatusOrderBySelectedAtDesc(status, PageRequest.of(0, n));
    }

    List<Winner> findByDrawId(Long drawId);

    List<Winner> findByStatusAndSelectedAtLessThan(Status status, Instant cutoff);

    /** Standbys (or any status) of a draw in promotion order — lowest rank first. */
    List<Winner> findByDrawIdAndStatusOrderByRankAsc(Long drawId, Status status);

    /** How many winners of a draw are currently in a given status. */
    long countByDrawIdAndStatus(Long drawId, Status status);
}
