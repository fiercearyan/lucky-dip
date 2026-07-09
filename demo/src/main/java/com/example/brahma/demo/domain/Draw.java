package com.example.brahma.demo.domain;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/**
 * One lucky-dip round. The {@code drawId} is supplied by the caller (e.g. a
 * daily/hourly draw number) and is the Mongo {@code _id}.
 */
@Document("draws")
public class Draw {

    @Id
    private Long drawId;
    private DrawState state;
    private Instant drawnAt;
    private int retryCount;

    public Draw() {
    }

    public Draw(Long drawId) {
        this.drawId = drawId;
        this.state = DrawState.OPEN;
        this.retryCount = 0;
    }

    /** Finish the draw (winner paid, or abandoned). */
    public void close() {
        this.state = DrawState.CLOSED;
        this.drawnAt = Instant.now();
    }

    /** Bump the reallocation counter after a forfeited winner. */
    public void incrementRetry() {
        this.retryCount++;
    }

    public Long getDrawId() {
        return drawId;
    }

    public void setDrawId(Long drawId) {
        this.drawId = drawId;
    }

    public DrawState getState() {
        return state;
    }

    public void setState(DrawState state) {
        this.state = state;
    }

    public Instant getDrawnAt() {
        return drawnAt;
    }

    public void setDrawnAt(Instant drawnAt) {
        this.drawnAt = drawnAt;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(int retryCount) {
        this.retryCount = retryCount;
    }
}
