package com.example.brahma.demo.domain;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** A winner drawn for a given draw, tracked through the payment lifecycle. */
@Document("winners")
public class Winner {

    @Id
    private String id;
    private Long drawId;
    private String aadhaarHash;
    private Status status;
    private Instant selectedAt;

    public Winner() {
    }

    public Winner(Long drawId, String aadhaarHash, Instant selectedAt) {
        this.drawId = drawId;
        this.aadhaarHash = aadhaarHash;
        this.selectedAt = selectedAt;
        this.status = Status.PENDING;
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
}
