package com.example.brahma.demo.repo;

import java.util.List;

import com.example.brahma.demo.domain.Entry;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface EntryRepository extends MongoRepository<Entry, String> {

    /** All entries in a draw — the pool the winner is picked from. */
    List<Entry> findByDrawId(Long drawId);

    /** Fast dedup check backed by the unique index. */
    boolean existsByAadhaarHashAndDrawId(String aadhaarHash, Long drawId);
}
