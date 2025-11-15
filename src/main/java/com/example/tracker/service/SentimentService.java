package com.example.tracker.service;

import com.example.tracker.model.Sentiment;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;


import jakarta.annotation.PostConstruct;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;


@Service
public class SentimentService {


    private Set<String> positive = new HashSet<>();
    private Set<String> negative = new HashSet<>();


    @PostConstruct
    public void loadDictionaries() {
// very small demo dictionaries; extend or plug ML model
        String[] pos = new String[]{"good","great","excellent","love","awesome","happy","fantastic","best","amazing"};
        String[] neg = new String[]{"bad","terrible","hate","awful","worst","angry","disappointed","poor","negative"};
        for (String p : pos) positive.add(p);
        for (String n : neg) negative.add(n);
    }


    public double score(String text) {
        if (StringUtils.isBlank(text)) return 0.0;
        String[] tokens = text.toLowerCase(Locale.ROOT).split("\\W+");
        int ps = 0, ns = 0;
        for (String t : tokens) {
            if (positive.contains(t)) ps++;
            if (negative.contains(t)) ns++;
        }
        if (ps + ns == 0) return 0.0;
        return (ps - ns) / (double)(ps + ns);
    }


    public Sentiment classify(String text) {
        double s = score(text);
        if (s > 0.1) return Sentiment.POSITIVE;
        if (s < -0.1) return Sentiment.NEGATIVE;
        return Sentiment.NEUTRAL;
    }
}