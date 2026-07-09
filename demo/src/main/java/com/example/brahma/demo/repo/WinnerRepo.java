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

    default List<Winner> lastNWinners(int n) {
        return findByOrderBySelectedAtDesc(PageRequest.of(0, n));
    }

    List<Winner> findByDrawId(Long drawId);

    List<Winner> findByStatusAndSelectedAtLessThan(Status status, Instant cutoff);
}
