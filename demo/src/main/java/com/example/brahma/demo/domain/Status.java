package com.example.brahma.demo.domain;

/** Lifecycle of a selected winner, from standby buffer through payment. */
public enum Status {
    /** Selected into the buffer, waiting behind the active winners; not yet invited. */
    STANDBY,
    /** Invited and holding a slot — awaiting payment within the window. */
    PENDING,
    PAID,
    FORFEITED
}
