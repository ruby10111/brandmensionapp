package com.example.tracker.service;

import org.apache.commons.text.similarity.CosineDistance;
import org.springframework.stereotype.Service;


import java.util.*;
import java.util.stream.Collectors;


@Service
public class TopicService {


    // very simple keyword-based topic extractor for demo
    private final Map<String, List<String>> topicKeywords = new HashMap<>();


    public TopicService() {
        topicKeywords.put("pricing", Arrays.asList("price","pricing","cost","expensive","cheap","discount"));
        topicKeywords.put("product_quality", Arrays.asList("quality","broken","defect","durable","fault","reliability"));
        topicKeywords.put("customer_service", Arrays.asList("support","customer service","help","rude","support team","service"));
        topicKeywords.put("features", Arrays.asList("feature","update","release","beta","launch","improvement"));
        topicKeywords.put("competitor", Arrays.asList("competitor","vs","better than","alternative","compare"));
    }


    public List<String> extractTopics(String text) {
        if (text == null) return Collections.emptyList();
        String low = text.toLowerCase(Locale.ROOT);
        List<String> hits = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : topicKeywords.entrySet()) {
            for (String kw : e.getValue()) {
                if (low.contains(kw)) {
                    hits.add(e.getKey());
                    break;
                }
            }
        }
        if (hits.isEmpty()) {
// fallback: pick top N frequent words as synthetic topic tokens
            String[] tokens = low.replaceAll("[^a-z0-9 ]"," ").split("\\s+");
            Map<String,Integer> freq = new HashMap<>();
            for (String t : tokens) {
                if (t.length()<3) continue;
                freq.put(t, freq.getOrDefault(t,0)+1);
            }
            List<String> top = freq.entrySet().stream()
                    .sorted((a,b)->b.getValue()-a.getValue())
                    .limit(2)
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());
            return top;
        }
        return hits;
    }
}