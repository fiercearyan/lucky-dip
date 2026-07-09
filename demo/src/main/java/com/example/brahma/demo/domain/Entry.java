package com.example.brahma.demo.domain;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A single person's entry into a draw. We never store the raw Aadhaar number —
 * only its SHA-256 hash. The unique index on {@code (aadhaarHash, drawId)}
 * enforces "one entry per person per draw" at the database level, so even a
 * race between two requests cannot create a duplicate.
 */
@Document("entries")
@CompoundIndexes({
        // Enforces "one entry per person per draw" at the database level.
        @CompoundIndex(name = "uniq_entry_per_draw", def = "{'aadhaarHash': 1, 'drawId': 1}", unique = true),
        // Serves the draw's streaming scan of a whole draw's entries by drawId.
        @CompoundIndex(name = "entry_by_draw", def = "{'drawId': 1, 'aadhaarHash': 1}")
})
public class Entry {

    @Id
    private String id;
    private String aadhaarHash;
    private Long drawId;
    private Instant createdAt;

    public Entry() {
    }

    public Entry(String aadhaarHash, Long drawId) {
        this.aadhaarHash = aadhaarHash;
        this.drawId = drawId;
        this.createdAt = Instant.now();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getAadhaarHash() {
        return aadhaarHash;
    }

    public void setAadhaarHash(String aadhaarHash) {
        this.aadhaarHash = aadhaarHash;
    }

    public Long getDrawId() {
        return drawId;
    }

    public void setDrawId(Long drawId) {
        this.drawId = drawId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
