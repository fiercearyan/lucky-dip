package com.example.brahma.demo.repo;

import java.util.stream.Stream;

import com.example.brahma.demo.domain.Entry;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface EntryRepository extends MongoRepository<Entry, String> {

    /**
     * A cursor over just the Aadhaar hashes of a draw's entries. Backed by the
     * {@code (drawId, aadhaarHash)} index and streamed one batch at a time, so
     * memory stays constant no matter how many entries the draw has — this is
     * what lets the reservoir sampler run over a 100M-entry pool without loading
     * it into heap. MUST be consumed inside a try-with-resources so the
     * underlying MongoDB cursor is closed.
     */
    Stream<HashOnly> streamByDrawId(Long drawId);

    /** Fast dedup check backed by the unique index. */
    boolean existsByAadhaarHashAndDrawId(String aadhaarHash, Long drawId);

    /** Projection that pulls only the hash, keeping the draw query index-backed. */
    interface HashOnly {
        String getAadhaarHash();
    }
}
