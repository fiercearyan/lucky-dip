package com.example.brahma.demo.domain;

/** Lifecycle of a single draw. */
public enum DrawState {
    /** Accepting entries. */
    OPEN,
    /** A winner has been selected and is awaiting payment. */
    DRAWING,
    /** Finished — winner paid, or draw abandoned after too many retries. */
    CLOSED
}
