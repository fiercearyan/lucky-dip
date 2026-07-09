package com.example.brahma.demo.service;

import com.example.brahma.demo.domain.Draw;
import com.example.brahma.demo.domain.DrawState;
import com.example.brahma.demo.domain.Entry;
import com.example.brahma.demo.dto.IngestResult;
import com.example.brahma.demo.repo.DrawRepository;
import com.example.brahma.demo.repo.EntryRepository;
import com.example.brahma.demo.support.AadhaarHash;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;

/**
 * The "Entry processor" from the HLD: hash → validate → dedup → persist.
 * Everything downstream works off the hash only.
 *
 * <p>SCALABILITY (100M users): at scale this runs as the consumer behind a
 * <b>Kafka</b> ingestion queue (see {@code DrawController#ingest}) instead of
 * inline on the request thread, so bursts are buffered and drained at a steady,
 * Mongo-friendly rate. The two per-entry reads below (eligibility + dedup) are
 * the hot path — both should be served from a Redis cache, see
 * {@link EligibilityService#buildExclusionSet} and {@link MongoDedupStore}.
 */
@Service
public class IngestionService {

    private final DedupStore dedup;
    private final EligibilityService eligibility;
    private final EntryRepository entries;
    private final DrawRepository draws;

    public IngestionService(DedupStore dedup, EligibilityService eligibility,
                            EntryRepository entries, DrawRepository draws) {
        this.dedup = dedup;
        this.eligibility = eligibility;
        this.entries = entries;
        this.draws = draws;
    }

    public IngestResult ingest(String aadhaar, Long drawId) {
        if (aadhaar == null || !aadhaar.matches("\\d{12}")) {
            return IngestResult.rejected("Aadhaar must be exactly 12 digits");
        }
        if (drawId == null) {
            return IngestResult.rejected("drawId is required");
        }

        Draw draw = draws.findById(drawId).orElse(null);
        if (draw == null) {
            return IngestResult.rejected("Unknown draw " + drawId);
        }
        if (draw.getState() != DrawState.OPEN) {
            return IngestResult.rejected("Draw " + drawId + " is not open for entries");
        }

        String hash = AadhaarHash.of(aadhaar);

        if (!eligibility.isEligible(hash)) {
            return IngestResult.rejected("Recent winner — in cooldown, cannot enter yet");
        }
        if (dedup.seen(hash, drawId)) {
            return IngestResult.duplicate(hash);
        }

        try {
            entries.save(new Entry(hash, drawId));
        } catch (DuplicateKeyException race) {
            // Two concurrent requests for the same person; the unique index won.
            return IngestResult.duplicate(hash);
        }
        return IngestResult.accepted(hash);
    }

    public boolean isDuplicate(String aadhaarHash, Long drawId) {
        return dedup.seen(aadhaarHash, drawId);
    }
}
