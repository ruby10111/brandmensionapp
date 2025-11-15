package com.example.tracker.service;

import com.example.tracker.dto.AlertDto;
import com.example.tracker.dto.MentionDto;
import com.example.tracker.model.Mention;
import com.example.tracker.model.Sentiment;
import com.example.tracker.repository.MentionRepository;
import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import com.example.tracker.config.WebSocketHandler;

import java.io.InputStream;
import java.net.URL;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Collectors;

@Service
public class AggregationService {

    private final MentionRepository mentionRepository;
    private final SentimentService sentimentService;
    private final TopicService topicService;

    // SSE emitter list
    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();
    private final ExecutorService sseExecutor = Executors.newCachedThreadPool();
    private final WebSocketHandler wsHandler;

    @Value("${spike.window.minutes:5}")
    private long spikeWindowMinutes;

    @Value("${spike.threshold.multiplier:3.0}")
    private double spikeMultiplier;

    public AggregationService(
            MentionRepository mentionRepository,
            SentimentService sentimentService,
            TopicService topicService, WebSocketHandler wsHandler
    ) {
        this.mentionRepository = mentionRepository;
        this.sentimentService = sentimentService;
        this.topicService = topicService;
        this.wsHandler = wsHandler;
    }

    @Scheduled(fixedRate = 30000)
    public void fetchBrandNews() {
        // Map feed URL -> brand name
        Map<String, String> feedMap = Map.of(
                "https://news.google.com/rss/search?q=BrandX", "BrandX",
                "https://news.google.com/rss/search?q=BrandY", "BrandY"
        );

        for (Map.Entry<String, String> entry : feedMap.entrySet()) {
            String url = entry.getKey();
            String brand = entry.getValue();

            try (InputStream in = new URL(url).openStream()) {
                SyndFeed feed = new SyndFeedInput().build(new XmlReader(in));
                for (SyndEntry rssEntry : feed.getEntries()) {
                    Mention m = new Mention();
                    m.setBrand(brand); // dynamically set brand
                    m.setContent(rssEntry.getTitle());
                    m.setSource(rssEntry.getLink());
                    m.setTimestamp(rssEntry.getPublishedDate().toInstant());


                }
            } catch (Exception e) {
                System.err.println("Failed to fetch RSS for " + brand + ": " + e.getMessage());
            }
        }
    }



    @Scheduled(fixedRate = 15000)
    public void sendHeartbeat() {
        List<SseEmitter> dead = new ArrayList<>();
        for (SseEmitter emitter : emitters) {
            try {
                emitter.send(SseEmitter.event().name("heartbeat").data("ping"));
            } catch (Exception e) {
                dead.add(emitter);
            }
        }
        emitters.removeAll(dead);
    }




    // ----------------------------------------------------------
// Generic broadcast method
// ----------------------------------------------------------
    public void broadcast(Object data, String eventName) {
        List<SseEmitter> dead = new ArrayList<>();

        for (SseEmitter emitter : emitters) {
            try {
                sseExecutor.submit(() -> {
                    try {
                        emitter.send(SseEmitter.event().name(eventName).data(data));
                    } catch (Exception ignored) {}
                });
            } catch (Exception e) {
                dead.add(emitter);
            }
        }

        emitters.removeAll(dead);
    }


    // ----------------------------------------------------------
    // CREATE MENTION
    // ----------------------------------------------------------
    public Mention ingest(MentionDto dto) {
        Mention m = new Mention();
        m.setBrand(dto.getBrand());
        m.setSource(dto.getSource());
        m.setAuthor(dto.getAuthor());
        m.setContent(dto.getContent());
        m.setTimestamp(dto.getTimestamp());

        // Sentiment
        double score = sentimentService.score(dto.getContent());
        m.setSentimentScore(score);
        m.setSentiment(sentimentService.classify(dto.getContent()));

        // Topics
        m.setTopics(topicService.extractTopics(dto.getContent()));

        Mention saved = mentionRepository.save(m);

        return saved;
    }




    // ----------------------------------------------------------
    // GET RECENT MENTIONS FOR A BRAND
    // ----------------------------------------------------------
    public List<Mention> recentMentions(String brand, int limit) {
        return mentionRepository.findByBrandOrderByTimestampDesc(
                brand,
                PageRequest.of(0, limit)
        );
    }

    // ----------------------------------------------------------
    // GET ALL MENTIONS
    // ----------------------------------------------------------
    public List<Mention> getAllMentions() {
        return mentionRepository.findAll();
    }

    // ----------------------------------------------------------
    // GET BY SENTIMENT
    // ----------------------------------------------------------
    public List<Mention> getMentionsBySentiment(String sentiment) {
        Sentiment s;
        try {
            s = Sentiment.valueOf(sentiment.toUpperCase());
        } catch (Exception e) {
            throw new IllegalArgumentException("Invalid sentiment: " + sentiment);
        }
        return mentionRepository.findBySentiment(s);
    }

    // ----------------------------------------------------------
    // DELETE MENTION
    // ----------------------------------------------------------
    public void deleteMention(String id) {
        mentionRepository.deleteById(id);
    }

    // ----------------------------------------------------------
    // SPIKE DETECTION (used by controller & scheduled job)
    // ----------------------------------------------------------
    public List<AlertDto> detectSpikes() {
        List<AlertDto> alerts = new ArrayList<>();

        Instant now = Instant.now();
        Instant windowStart = now.minus(spikeWindowMinutes, ChronoUnit.MINUTES);

        // distinct brands
        List<String> brands = mentionRepository.findAll().stream()
                .map(Mention::getBrand)
                .distinct()
                .toList();

        for (String brand : brands) {

            List<Mention> window = mentionRepository.findWindow(brand, windowStart, now);
            if (window.isEmpty()) continue;

            Map<Long, Long> counts = window.stream().collect(
                    Collectors.groupingBy(
                            m -> m.getTimestamp()
                                    .truncatedTo(ChronoUnit.MINUTES)
                                    .getEpochSecond(),
                            Collectors.counting()
                    )
            );

            double mean = counts.values().stream().mapToLong(v -> v).average().orElse(0.0);
            double std = Math.sqrt(
                    counts.values().stream()
                            .mapToDouble(v -> Math.pow(v - mean, 2))
                            .average()
                            .orElse(0.0)
            );

            long currentMinute = now.truncatedTo(ChronoUnit.MINUTES).getEpochSecond();
            long latestCount = counts.getOrDefault(currentMinute, 0L);

            if (latestCount > mean + spikeMultiplier * std && latestCount > 3) {
                AlertDto alert = new AlertDto();
                alert.setBrand(brand);
                alert.setType("SPIKE");
                alert.setMessage(
                        String.format(
                                "Detected spike for %s: %d mentions in last minute (mean=%.2f, std=%.2f)",
                                brand, latestCount, mean, std
                        )
                );
                alert.setTimestamp(now);

                alerts.add(alert);
                broadcastAlert(alert);
            }
        }

        return alerts;
    }

    // Scheduled job calls the same spike detection
    @Scheduled(fixedRateString = "60000")
    public void scheduledSpikeJob() {
        detectSpikes();
    }

    // ----------------------------------------------------------
    // SSE Methods
    // ----------------------------------------------------------


    public SseEmitter registerEmitter() {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));

        return emitter;
    }

    // Replace pushSse() and broadcastAlert() with:
    private void pushWebSocket(Mention m) {
        wsHandler.broadcastMention(m);
    }

    private void broadcastAlertWs(AlertDto alert) {
        wsHandler.broadcastAlert(alert);
    }
    private void broadcastAlert(AlertDto alert) {
        List<SseEmitter> dead = new ArrayList<>();

        for (SseEmitter emitter : emitters) {
            try {
                sseExecutor.submit(() -> {
                    try {
                        emitter.send(SseEmitter.event().name("alert").data(alert));
                    } catch (Exception ignored) {}
                });
            } catch (Exception e) {
                dead.add(emitter);
            }
        }

        emitters.removeAll(dead);
    }
    public Map<Instant, Long> getHourlyMentionCounts(String brand, int hoursBack) {

        Instant now = Instant.now();
        Instant start = now.minus(hoursBack, ChronoUnit.HOURS);

        // fetch mentions for the given window
        List<Mention> window = mentionRepository.findWindow(brand, start, now);

        // group by hour
        return window.stream().collect(
                Collectors.groupingBy(
                        m -> m.getTimestamp().truncatedTo(ChronoUnit.HOURS),
                        TreeMap::new,      // Sorted output
                        Collectors.counting()
                )
        );
    }

}
