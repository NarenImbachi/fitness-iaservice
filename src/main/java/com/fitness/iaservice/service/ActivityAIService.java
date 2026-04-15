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
                .replaceAll("```json", "")
                .replaceAll("```", "")
                .trim();

            //log.info("PARSED RESPONSE FROM AI: {}", jsonContent);
            JsonNode analysisJson = mapper.readTree(jsonContent);

            //This processin to extract the analysis sections and format them in a more readable way
            JsonNode analysisNode = analysisJson.path("analysis");

            StringBuilder fullAnalysis = new StringBuilder();
            addAnalysisSection(fullAnalysis, analysisNode, "overall", "General:");
            addAnalysisSection(fullAnalysis, analysisNode, "pace", "Ritmo:");
            addAnalysisSection(fullAnalysis, analysisNode, "heartRate", "Frecuencia Cardíaca:");
            addAnalysisSection(fullAnalysis, analysisNode, "caloriesBurned", "Calorías Quemadas:");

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
            List.of("No se identificaron puntos de seguridad específicos.") : safetyPoints;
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
            List.of("No se identificaron sugerencias específicas.") : suggestionList;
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
            List.of("No se identificaron mejoras específicas.") : improvementList;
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
                        Analiza esta actividad física y proporciona recomendaciones detalladas en el siguiente formato JSON EXACTO:
                        {
                            "analysis":{
                                "overall": "analisis general aqui",
                                "pace": "analisis de ritmo aqui",
                                "heartRate": "analisis de frecuencia cardíaca aqui",
                                "caloriesBurned": "analisis de calorías quemadas aqui"
                            }
                        },
                        "improvements": [
                            {
                                "area": "nombre de area",
                                "recommendation": "Recomendación detallada"
                            }
                        ],
                        "suggestions": [
                            {
                                "workout": "nombre del entrenamiento",
                                "description": "descripción detallada del entrenamiento"
                            }
                        ],
                        safety:[
                            "Punto de seguridad 1",
                            "Punto de seguridad 2"
                        ]
                        }

                        Analiza esta actividad:
                        Activity Type: %s
                        Duration: %d minutes
                        Calories Burned: %d
                        Additional Metrics: %s

                        Proporciona un análisis detallado centrado en el rendimiento, mejoras, sugerencias para el próximo entrenamiento y pautas de seguridad. Asegúrate de que la respuesta siga el formato JSON EXACTO que se muestra arriba.
                        """,
                    
                    activity.getType(), 
                    activity.getDuration(), 
                    activity.getCaloriesBurned(), 
                    activity.getAdditionalMetrics()
                );
    }

}
