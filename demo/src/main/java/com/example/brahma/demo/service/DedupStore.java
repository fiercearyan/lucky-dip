package com.example.brahma.demo.service;

/**
 * Abstraction for the "have we seen this person in this draw?" check. In the
 * HLD this is the cache of dedup keys; here it is backed by Mongo, but the
 * interface lets a Redis/Bloom-filter implementation drop in unchanged.
 */
public interface DedupStore {

    boolean seen(String aadhaarHash, Long drawId);
}
