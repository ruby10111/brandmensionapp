package com.example.tracker.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;


import java.time.Instant;
import java.util.List;


@Data
@Document(collection = "mentions")
public class Mention {
    @Id
    private String id;
    private String brand; // e.g., "AcmeCo"
    private String source; // "twitter", "news", "reddit" etc
    private String author;
    private String content;
    private Instant timestamp;
    private Sentiment sentiment;
    private List<String> topics;
    private double sentimentScore; // numeric score
}