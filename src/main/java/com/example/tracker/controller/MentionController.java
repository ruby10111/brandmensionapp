package com.example.tracker.controller;

import com.example.tracker.dto.AlertDto;
import com.example.tracker.dto.MentionDto;
import com.example.tracker.model.Mention;
import com.example.tracker.service.AggregationService;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MentionController {

    private final AggregationService aggregationService;

    public MentionController(AggregationService aggregationService) {
        this.aggregationService = aggregationService;
    }

    // --------------------- CREATE ---------------------
    @PostMapping("/mentions")
    public ResponseEntity<Mention> ingest(@Validated @RequestBody MentionDto dto) {
        Mention saved = aggregationService.ingest(dto);
        return ResponseEntity.ok(saved);
    }

    // --------------------- GET RECENT FOR BRAND ---------------------
    @GetMapping("/mentions/{brand}")
    public ResponseEntity<List<Mention>> recent(
            @PathVariable String brand,
            @RequestParam(defaultValue = "50") int limit
    ) {
        List<Mention> list = aggregationService.recentMentions(brand, limit);
        return ResponseEntity.ok(list);
    }

    // --------------------- GET ALL ---------------------
    @GetMapping("/mentions")
    public ResponseEntity<List<Mention>> getAllMentions() {
        List<Mention> list = aggregationService.getAllMentions();
        return ResponseEntity.ok(list);
    }

    // --------------------- GET BY SENTIMENT ---------------------
    @GetMapping("/mentions/sentiment/{sentiment}")
    public ResponseEntity<List<Mention>> getBySentiment(@PathVariable String sentiment) {
        List<Mention> mentions = aggregationService.getMentionsBySentiment(sentiment);
        return ResponseEntity.ok(mentions);
    }

    // --------------------- GET SPIKE ALERTS ---------------------
    @GetMapping("/mentions/spikes")
    public ResponseEntity<List<AlertDto>> getSpikeAlerts() {
        List<AlertDto> alerts = aggregationService.detectSpikes();
        return ResponseEntity.ok(alerts);
    }

    // --------------------- DELETE MENTION ---------------------
    @DeleteMapping("/mentions/{id}")
    public ResponseEntity<Void> deleteMention(@PathVariable String id) {
        aggregationService.deleteMention(id);
        return ResponseEntity.noContent().build();
    }

    // --------------------- SSE REAL-TIME STREAM ---------------------
    @GetMapping(path = "/stream", produces = "text/event-stream")
    public SseEmitter stream() {
        return aggregationService.registerEmitter();
    }
    @GetMapping("/mentions/{brand}/hourly")
    public ResponseEntity<Map<Instant, Long>> hourlyCounts(
            @PathVariable String brand,
            @RequestParam(defaultValue = "24") int hours
    ) {
        return ResponseEntity.ok(aggregationService.getHourlyMentionCounts(brand, hours));
    }

}
