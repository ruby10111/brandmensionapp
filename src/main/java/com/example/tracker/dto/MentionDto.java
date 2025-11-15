package com.example.tracker.dto;

import lombok.Data;


import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;


@Data
public class MentionDto {
    @NotBlank
    private String brand;
    @NotBlank
    private String source;
    private String author;
    @NotBlank
    private String content;
    @NotNull
    private Instant timestamp;
}