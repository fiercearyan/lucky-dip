package com.example.brahma.demo.web;

import java.util.List;
import java.util.Map;

import com.example.brahma.demo.domain.Draw;
import com.example.brahma.demo.domain.Winner;
import com.example.brahma.demo.dto.EntryRequest;
import com.example.brahma.demo.dto.IngestResult;
import com.example.brahma.demo.repo.DrawRepository;
import com.example.brahma.demo.repo.WinnerRepo;
import com.example.brahma.demo.service.DrawService;
import com.example.brahma.demo.service.IngestionService;
import com.example.brahma.demo.service.PaymentService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** REST surface for opening draws, submitting entries, and running draws. */
@RestController
@RequestMapping("/api")
public class DrawController {

    private final IngestionService ingestion;
    private final DrawService drawService;
    private final PaymentService payments;
    private final DrawRepository draws;
    private final WinnerRepo winners;

    public DrawController(IngestionService ingestion, DrawService drawService, PaymentService payments,
                          DrawRepository draws, WinnerRepo winners) {
        this.ingestion = ingestion;
        this.drawService = drawService;
        this.payments = payments;
        this.draws = draws;
        this.winners = winners;
    }

    /** Open a draw */
    @PostMapping("/draws/{drawId}")
    public ResponseEntity<Draw> openDraw(@PathVariable Long drawId) {
        Draw draw = draws.findById(drawId).orElseGet(() -> draws.save(new Draw(drawId)));
        return ResponseEntity.ok(draw);
    }

    /**
     * Submit an entry.
     *
     * <p>SCALABILITY (100M users): this invokes the entry processor synchronously
     * on the request thread. At scale a <b>Kafka</b> topic should sit in front of
     * ingest — this handler would publish the raw {@code {aadhaar, drawId}} and
     * return {@code 202 Accepted}, while a consumer group runs
     * {@link IngestionService} off the topic. That absorbs enrolment spikes,
     * decouples request latency from Mongo write throughput, and lets ingest
     * scale horizontally by adding partitions/consumers.
     */
    @PostMapping("/entries")
    public ResponseEntity<IngestResult> ingest(@RequestBody EntryRequest req) {
        IngestResult result = ingestion.ingest(req.aadhaar(), req.drawId());
        HttpStatus code = switch (result.status()) {
            case ACCEPTED -> HttpStatus.CREATED;
            case DUPLICATE -> HttpStatus.CONFLICT;
            case REJECTED -> HttpStatus.BAD_REQUEST;
        };
        return ResponseEntity.status(code).body(result);
    }

    /** Run the draw: pick the winners plus a standby buffer, invite the winners. */
    @PostMapping("/draws/{drawId}/run")
    public ResponseEntity<List<Winner>> run(@PathVariable Long drawId) {
        return ResponseEntity.ok(drawService.runDraw(drawId));
    }

    /** All candidates produced by a draw — winners and the standby buffer. */
    @GetMapping("/draws/{drawId}/winners")
    public List<Winner> winners(@PathVariable Long drawId) {
        return winners.findByDrawId(drawId);
    }

    /** Manually trigger the expiry sweep (otherwise runs on a schedule). */
    @PostMapping("/admin/sweep")
    public Map<String, Integer> sweep() {
        return Map.of("swept", payments.sweepExpired());
    }
}
