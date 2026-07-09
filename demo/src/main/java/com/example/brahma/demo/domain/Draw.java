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

    public Draw() {
    }

    public Draw(Long drawId) {
        this.drawId = drawId;
        this.state = DrawState.OPEN;
    }

    public void close() {
        this.state = DrawState.CLOSED;
        this.drawnAt = Instant.now();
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
}
