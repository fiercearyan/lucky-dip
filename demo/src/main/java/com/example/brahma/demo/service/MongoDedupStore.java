package com.example.brahma.demo.service;

import com.example.brahma.demo.repo.EntryRepository;
import org.springframework.stereotype.Service;

/** Mongo-backed dedup: an existence check against the unique index. */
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
