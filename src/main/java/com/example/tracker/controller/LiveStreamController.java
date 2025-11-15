package com.example.tracker.controller;

import com.rometools.rome.feed.synd.SyndEntry;
import com.rometools.rome.feed.synd.SyndFeed;
import com.rometools.rome.io.SyndFeedInput;
import com.rometools.rome.io.XmlReader;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.InputStream;
import java.net.URL;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@RestController
@RequestMapping("/live")
public class LiveStreamController {

    private final List<SseEmitter> emitters = new CopyOnWriteArrayList<>();

    @GetMapping(path = "/stream", produces = "text/event-stream")
    public SseEmitter stream() {
        SseEmitter emitter = new SseEmitter(0L); // never timeout
        emitters.add(emitter);

        emitter.onCompletion(() -> emitters.remove(emitter));
        emitter.onTimeout(() -> emitters.remove(emitter));

        return emitter;
    }

    @Scheduled(fixedRate = 3000)
    public void fetchBrandNews() {
        Map<String, String> urlsToBrands = Map.of(
                "https://news.google.com/rss/search?q=BrandX", "BrandX",
                "https://news.google.com/rss/search?q=BrandY", "BrandY"
        );

        for (Map.Entry<String, String> entry : urlsToBrands.entrySet()) {
            String url = entry.getKey();
            String brand = entry.getValue();

            try (InputStream in = new URL(url).openStream()) {
                SyndFeed feed = new SyndFeedInput().build(new XmlReader(in));
                for (SyndEntry e : feed.getEntries()) {
                    Map<String, Object> mention = Map.of(
                            "brand", brand, // assign the correct brand here
                            "content", e.getTitle(),
                            "source", e.getLink(),
                            "timestamp", e.getPublishedDate().toInstant()
                    );

                    // broadcast to SSE
                    List<SseEmitter> deadEmitters = new ArrayList<>();
                    for (SseEmitter emitter : emitters) {
                        try { emitter.send(SseEmitter.event().name("mention").data(mention)); }
                        catch (Exception ex) { deadEmitters.add(emitter); }
                    }
                    emitters.removeAll(deadEmitters);
                }
            } catch (Exception ignored) {}
        }
    }


}
