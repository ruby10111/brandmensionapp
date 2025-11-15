package com.example.tracker.repository;

import com.example.tracker.model.Mention;
import com.example.tracker.model.Sentiment;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.time.Instant;
import java.util.List;

public interface MentionRepository extends MongoRepository<Mention, String> {

    // Existing
    List<Mention> findByBrandOrderByTimestampDesc(String brand, Pageable pageable);

    long countByBrandAndTimestampBetween(String brand, Instant start, Instant end);

    @Query("{ 'brand': ?0, 'timestamp': { $gte: ?1, $lte: ?2 } }")
    List<Mention> findWindow(String brand, Instant start, Instant end);

    // ⭐ NEW: Get all mentions by sentiment
    List<Mention> findBySentiment(Sentiment sentiment);

    // ⭐ Optional: Get mentions filtered by both brand & sentiment
    List<Mention> findByBrandAndSentimentOrderByTimestampDesc(String brand, Sentiment sentiment, Pageable pageable);
}
