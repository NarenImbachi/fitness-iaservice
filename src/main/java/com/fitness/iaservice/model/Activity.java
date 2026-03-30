package com.fitness.iaservice.model;

import java.time.LocalDateTime;
import java.util.Map;

import lombok.Data;

@Data
public class Activity{
    private String id;
    private String userId;
    private String type; // e.g., Running, Cycling, Swimming
    private int duration; // in minutes
    private int caloriesBurned;
    private LocalDateTime startTime;
    private Map<String, Object> additionalMetrics; // For any extra data specific to the activity type
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}