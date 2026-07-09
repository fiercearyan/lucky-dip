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

    /** Open a draw (idempotent — returns the existing draw if already open). */
    @PostMapping("/draws/{drawId}")
    public ResponseEntity<Draw> openDraw(@PathVariable Long drawId) {
        Draw draw = draws.findById(drawId).orElseGet(() -> draws.save(new Draw(drawId)));
        return ResponseEntity.ok(draw);
    }

    /** Submit an entry. Maps the ingestion outcome onto a fitting HTTP status. */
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

    /** Run the draw and pick a winner. */
    @PostMapping("/draws/{drawId}/run")
    public ResponseEntity<Winner> run(@PathVariable Long drawId) {
        return ResponseEntity.ok(drawService.runDraw(drawId));
    }

    /** All winners produced by a draw (includes forfeited + reallocated ones). */
    @GetMapping("/draws/{drawId}/winners")
    public List<Winner> winners(@PathVariable Long drawId) {
        return winners.findByDrawId(drawId);
    }

    /** Manually trigger the expiry sweep (otherwise it runs on a schedule). */
    @PostMapping("/admin/sweep")
    public Map<String, Integer> sweep() {
        return Map.of("swept", payments.sweepExpired());
    }
}
