package com.fitness.iaservice.service;

import org.springframework.stereotype.Service;

import com.fitness.iaservice.model.Activity;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityAIService {

    private final GeminiAIService geminiAIService;

    public String generateRecommendation(Activity activity) {
        String promt = createPromtForActivity(activity);
        String iaResponse = geminiAIService.getAnswer(promt);
        log.info("IA response for activity : {}", iaResponse);
        return iaResponse;
    }

    private String createPromtForActivity(Activity activity) {
        return String
                .format("""
                        Analize this fitness activity and provide deiled recommendations in the following in the following EXACT JSON format:
                        {
                            "analysis":{
                                "overall": "overall analysis here",
                                "pace": "pace analysis here",
                                "heartRate": "heart rate analysis here",
                                "caloriesBurned": "calories burned analysis here"
                            }
                        },
                        "improvements": [
                            {
                                "area": "area name",
                                "recommendation": "Detailed recommendation"
                            }
                        ],
                        "suggestions": [
                            {
                                "workout": "workout name",
                                "description": "detailed description of the workout"
                            }
                        ],
                        safety:[
                            "Safety point 1",
                            "Safety point 2"
                        ]
                        }

                        Analyze this activity:
                        Activity Type: %s
                        Duration: %d minutes
                        Calories Burned: %d
                        Additional Metrics: %s

                        Provide detailed analysis focusing on performance, improvements, next workout suggestions, and safety guidelines.
                        Ensure the response follows the EXACT JSON format show abone.
                        """,
                    
                    activity.getType(), 
                    activity.getDuration(), 
                    activity.getCaloriesBurned(), 
                    activity.getAdditionalMetrics()
                );
    }

}
