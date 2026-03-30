package com.fitness.iaservice.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.iaservice.model.Activity;
import com.fitness.iaservice.model.Recommendation;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Service
@Slf4j
@RequiredArgsConstructor
public class ActivityAIService {

    private final GeminiAIService geminiAIService;

    public Recommendation generateRecommendation(Activity activity) {
        String promt = createPromtForActivity(activity);
        String iaResponse = geminiAIService.getAnswer(promt);
        //log.info("IA response for activity : {}", iaResponse);

        Recommendation recommendation = processAiResponse(activity, iaResponse);

        return recommendation;
    }

    private Recommendation processAiResponse(Activity activity, String aiResponse) {
        try {
            ObjectMapper mapper = new ObjectMapper();

            JsonNode root = mapper.readTree(aiResponse);

            JsonNode textNode = root.path("candidates")
                .get(0)
                .path("content")
                .path("parts")
                .get(0)
                .path("text");

            String jsonContent = textNode.asText()
                .replaceAll("'''json\\n", "")
                .replaceAll("\\n'''", "");

            //log.info("PARSED RESPONSE FROM AI: {}", jsonContent);
            JsonNode analysisJson = mapper.readTree(jsonContent);

            //This processin to extract the analysis sections and format them in a more readable way
            JsonNode analysisNode = analysisJson.path("analysis");

            StringBuilder fullAnalysis = new StringBuilder();
            addAnalysisSection(fullAnalysis, analysisNode, "overall", "Overall:");
            addAnalysisSection(fullAnalysis, analysisNode, "pace", "Pace:");
            addAnalysisSection(fullAnalysis, analysisNode, "heartRate", "Heart Rate:");
            addAnalysisSection(fullAnalysis, analysisNode, "caloriesBurned", "Calories Burned:");

            List<String> improvements = extractImprovements(analysisJson.path("improvements"));

            List<String> suggestions = extractSuggestions(analysisJson.path("suggestions"));

            List<String> safetyPoints = extractSafetyPoints(analysisJson.path("safety"));

            return Recommendation.builder()
                .activityId(activity.getId())
                .userId(activity.getUserId())
                .activityType(activity.getType())
                .recommendation(fullAnalysis.toString().trim())
                .improvements(improvements)
                .suggestions(suggestions)
                .safety(safetyPoints)
                .createdAt(LocalDateTime.now())
                .build();

        } catch (Exception e) {
            e.printStackTrace();
            return Recommendation.builder()
                .activityId(activity.getId())
                .userId(activity.getUserId())
                .activityType(activity.getType())
                .recommendation("Unable to generate detailed analysis for this activity at the moment.")
                .improvements(List.of("Unable to identify specific improvements at the moment."))
                .suggestions(List.of("Consider consulting a fitness professional for personalized workout suggestions."))
                .safety(List.of(
                    "Ensure proper warm-up and cool-down routines.",
                    "Stay hydrated and listen to your body during workouts.",
                    "If you experience pain or discomfort, stop exercising and seek medical advice."
                ))
                .createdAt(LocalDateTime.now())
                .build();
        }
    }

    private List<String> extractSafetyPoints(JsonNode safetyNode) {
        List<String> safetyPoints = new ArrayList<>();

        if (safetyNode.isArray()) {
            safetyNode.forEach(safetyPoint -> safetyPoints.add(safetyPoint.asText()));
        }

        return safetyPoints.isEmpty() ? 
            List.of("No specific safety guidelines identified.") : safetyPoints;
    }

    private List<String> extractSuggestions(JsonNode suggestionsNode) {
        List<String> suggestionList = new ArrayList<>();

        if (suggestionsNode.isArray()) {
            suggestionsNode.forEach(suggestion -> {
                String workout = suggestion.path("workout").asText();
                String description = suggestion.path("description").asText();

                suggestionList.add(String.format("%s: %s", workout, description));
            });
        }

        return suggestionList.isEmpty() ? 
            List.of("No specific suggestions identified.") : suggestionList;
    }

    private List<String> extractImprovements(JsonNode improvementsNode) {
        List<String> improvementList = new ArrayList<>();

        if (improvementsNode.isArray()) {
            improvementsNode.forEach(improvement -> {
                String area = improvement.path("area").asText();
                String detail = improvement.path("recommendation").asText();

                improvementList.add(String.format("%s: %s", area, detail));
            });
        }

        return improvementList.isEmpty() ? 
            List.of("No specific improvements identified.") : improvementList;
    }

    private void addAnalysisSection(StringBuilder fullAnalysis, JsonNode analysisNode, String key, String prefix) {
        
        if(!analysisNode.path(key).isMissingNode()) {
            fullAnalysis.append(prefix)
                .append(analysisNode.path(key).asText())
                .append("\n\n");
        }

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
