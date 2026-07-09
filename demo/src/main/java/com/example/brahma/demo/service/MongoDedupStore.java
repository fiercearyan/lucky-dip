package com.example.brahma.demo.service;

import com.example.brahma.demo.repo.EntryRepository;
import org.springframework.stereotype.Service;

/**
 * Mongo-backed dedup: an existence check against the unique index.
 *
 * <p>SCALABILITY (100M users): this issues one Mongo query per entry, on the hot
 * ingest path. At scale a <b>Redis</b>-backed {@link DedupStore} should serve
 * this from memory — e.g. a per-draw SET of seen hashes (or a Bloom filter when
 * the set is huge) — keeping the unique Mongo index only as the final,
 * race-proof backstop enforced on write. The {@link DedupStore} interface exists
 * precisely so that swap needs no change here or upstream in the processor.
 */
@Service
public class MongoDedupStore implements DedupStore {

    private final EntryRepository entries;

    public MongoDedupStore(EntryRepository entries) {
        this.entries = entries;
    }

    @Override
    public boolean seen(String aadhaarHash, Long drawId) {
        return entries.existsByAadhaarHashAndDrawId(aadhaarHash, drawId);
    }
}
