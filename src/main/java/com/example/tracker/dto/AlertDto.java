package com.example.tracker.dto;

import lombok.Data;


import java.time.Instant;


@Data
public class AlertDto {
    private String id;
    private String brand;
    private String type; // "SPIKE", "NEGATIVE_SURGE" etc
    private String message;
    private Instant timestamp;
}