package com.example.brahma.demo.dto;

/** Incoming request body for submitting an entry. */
public record EntryRequest(String aadhaar, Long drawId) {
}
