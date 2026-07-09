package com.example.brahma.demo.dto;

/** Outcome of an ingestion attempt, returned to the caller. */
public record IngestResult(Status status, String aadhaarHash, String message) {

    public enum Status {
        /** Entry stored. */
        ACCEPTED,
        /** Same person already entered this draw. */
        DUPLICATE,
        /** Rejected — bad input, closed draw, or cooldown. */
        REJECTED
    }

    public static IngestResult accepted(String aadhaarHash) {
        return new IngestResult(Status.ACCEPTED, aadhaarHash, "Entry accepted");
    }

    public static IngestResult duplicate(String aadhaarHash) {
        return new IngestResult(Status.DUPLICATE, aadhaarHash, "Already entered this draw");
    }

    public static IngestResult rejected(String message) {
        return new IngestResult(Status.REJECTED, null, message);
    }
}
