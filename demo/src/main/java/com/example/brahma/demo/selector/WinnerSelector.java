package com.example.brahma.demo.selector;

import java.util.Iterator;
import java.util.List;

/**
 * The random selection engine. Given a one-pass stream of candidates it returns
 * up to {@code count} of them, in the order they were drawn — the first fills
 * the top winner slot, the rest fill the remaining slots and then the standby
 * buffer.
 *
 * <p>The input is an {@link Iterator} (typically a live DB cursor) rather than a
 * materialised list on purpose: the engine must never require the whole pool in
 * memory at once, so it scales to arbitrarily many candidates.
 *
 * <p>It's an interface so the randomness strategy is pluggable (reservoir
 * sampling today; weighted/seeded/secure variants later) without touching the
 * draw logic.
 */
public interface WinnerSelector {

    /**
     * @param candidates a single-pass iterator over the pool (consumed fully);
     *                   the caller owns and closes any backing resource
     * @param count      how many to draw; capped at the number of candidates
     * @return up to {@code count} candidates, in a fair random draw order
     */
    <T> List<T> select(Iterator<T> candidates, int count);
}
