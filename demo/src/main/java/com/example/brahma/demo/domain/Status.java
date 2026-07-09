package com.example.brahma.demo.domain;

/** Payment status of a selected winner. */
public enum Status {
    /** Selected, payment link sent, waiting for confirmation. */
    PENDING,
    /** Winner confirmed payment in time. */
    PAID,
    /** Payment window elapsed; slot is reallocated. */
    FORFEITED
}
