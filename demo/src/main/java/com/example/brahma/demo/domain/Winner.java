package com.example.brahma.demo.domain;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.CompoundIndexes;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * A candidate drawn for a given draw, tracked through the payment lifecycle.
 * Each run produces several winners plus a standby buffer; {@code rank} is the
 * draw order (0 = first drawn), so the buffer is promoted lowest-rank first.
 */
@Document("winners")
@CompoundIndexes({
        // Serves per-draw lookups, status counts, and lowest-rank-first buffer promotion.
        @CompoundIndex(name = "winner_by_draw", def = "{'drawId': 1, 'status': 1, 'rank': 1}"),
        // Serves the expiry sweep: PENDING winners past their payment window.
        @CompoundIndex(name = "winner_sweep", def = "{'status': 1, 'selectedAt': 1}")
})
public class Winner {

    @Id
    private String id;
    private Long drawId;
    private String aadhaarHash;
    private Status status;
    private Instant selectedAt;
    /** Draw order within this draw; lower ranks win/promote first. */
    private int rank;

    public Winner() {
    }

    public Winner(Long drawId, String aadhaarHash, Instant selectedAt, int rank, Status status) {
        this.drawId = drawId;
        this.aadhaarHash = aadhaarHash;
        this.selectedAt = selectedAt;
        this.rank = rank;
        this.status = status;
    }

    public void markPaid() {
        this.status = Status.PAID;
    }

    public void markForfeited() {
        this.status = Status.FORFEITED;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public Long getDrawId() {
        return drawId;
    }

    public void setDrawId(Long drawId) {
        this.drawId = drawId;
    }

    public String getAadhaarHash() {
        return aadhaarHash;
    }

    public void setAadhaarHash(String aadhaarHash) {
        this.aadhaarHash = aadhaarHash;
    }

    public Status getStatus() {
        return status;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public Instant getSelectedAt() {
        return selectedAt;
    }

    public void setSelectedAt(Instant selectedAt) {
        this.selectedAt = selectedAt;
    }

    public int getRank() {
        return rank;
    }

    public void setRank(int rank) {
        this.rank = rank;
    }
}
