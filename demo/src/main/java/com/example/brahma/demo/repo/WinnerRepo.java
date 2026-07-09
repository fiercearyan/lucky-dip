package com.example.brahma.demo.repo;

import java.time.Instant;
import java.util.List;

import com.example.brahma.demo.domain.Status;
import com.example.brahma.demo.domain.Winner;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface WinnerRepo extends MongoRepository<Winner, String> {

    List<Winner> findByOrderBySelectedAtDesc(Pageable pageable);

    /** The {@code n} most-recent winners — the cooldown / exclusion set. */
    default List<Winner> lastNWinners(int n) {
        return findByOrderBySelectedAtDesc(PageRequest.of(0, n));
    }

    List<Winner> findByDrawId(Long drawId);

    /** Pending winners selected before {@code cutoff} — i.e. expired, unpaid. */
    List<Winner> findByStatusAndSelectedAtLessThan(Status status, Instant cutoff);
}
