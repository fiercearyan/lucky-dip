package com.example.brahma.demo.selector;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

import org.springframework.stereotype.Component;

/**
 * Uniform random selection via <em>reservoir sampling</em> (Knuth "Algorithm
 * R"). It draws {@code count} winners in a single pass over the candidate
 * stream, holding at most {@code count} of them in memory at any time — so it
 * works even when entries arrive as a cursor of unknown length, without ever
 * loading or shuffling the whole set.
 *
 * <p>How it works: seed the reservoir with the first {@code count} candidates,
 * then for the {@code i}-th candidate (0-based) keep it with probability
 * {@code count/(i+1)}, evicting a random current occupant if so. Every candidate
 * ends up in the reservoir with equal probability {@code count/n}.
 *
 * <p>Algorithm R yields a uniform random <em>subset</em>, but the occupants'
 * positions in the reservoir are not a uniform permutation. Since position
 * decides who is a winner vs. who lands in the standby buffer, we shuffle the
 * reservoir once at the end so the winners-vs-buffer split is also fair.
 */
@Component
public class ReservoirWinnerSelector implements WinnerSelector {

    @Override
    public <T> List<T> select(Iterator<T> candidates, int count) {
        if (count <= 0 || candidates == null || !candidates.hasNext()) {
            return List.of();
        }
        Random rnd = ThreadLocalRandom.current();
        List<T> reservoir = new ArrayList<>(count);

        int seen = 0;
        while (candidates.hasNext()) {
            T candidate = candidates.next();
            if (seen < count) {
                reservoir.add(candidate);
            } else {
                int j = rnd.nextInt(seen + 1); // 0..seen inclusive
                if (j < count) {
                    reservoir.set(j, candidate);
                }
            }
            seen++;
        }

        // Fair ranking: turn the uniform random subset into a uniform random order.
        Collections.shuffle(reservoir, rnd);
        return List.copyOf(reservoir);
    }
}
