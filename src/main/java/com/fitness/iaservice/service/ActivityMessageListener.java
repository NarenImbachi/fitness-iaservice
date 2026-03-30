package com.fitness.iaservice.service;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Service;

import com.fitness.iaservice.model.Activity;
import com.fitness.iaservice.model.Recommendation;
import com.fitness.iaservice.repo.RecommendationRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@RequiredArgsConstructor
@Slf4j
public class ActivityMessageListener {

    private final ActivityAIService activityAIService;
    private final RecommendationRepository recommendationRepository;

    @RabbitListener(queues = "activity.queue")
    public void procesosActivityMessage(Activity activity) {
        log.info("Received activity for processing: {}", activity.getId());
        //log.info("Generated recommendation: {}", activityAIService.generateRecommendation(activity));

        Recommendation recommendation = activityAIService.generateRecommendation(activity);
        recommendationRepository.save(recommendation);
    }
}
