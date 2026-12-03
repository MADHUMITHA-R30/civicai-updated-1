package com.civicai.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Service
public class AIServiceClient {

    @Value("${civicai.ai.serviceUrl:http://localhost:8000}")
    private String aiServiceUrl;

    @Value("${AI_SERVICE_TOKEN:}")
    private String aiServiceToken;

    private final RestTemplate restTemplate = new RestTemplate();

    private HttpEntity<Map<String, Object>> authenticatedRequest(Map<String, Object> body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        if (aiServiceToken != null && !aiServiceToken.isBlank()) {
            headers.set("X-CivicAI-Service-Token", aiServiceToken);
        }
        return new HttpEntity<>(body, headers);
    }

    public Map<String, Object> analyzeComplaint(String rawText, int citizenHistoryCount) {
        try {
            String url = aiServiceUrl + "/api/ai/analyze-complaint";
            Map<String, Object> req = new HashMap<>();
            req.put("raw_text", rawText);
            req.put("citizen_history_count", citizenHistoryCount);

            ResponseEntity<Map> resp = restTemplate.postForEntity(url, authenticatedRequest(req), Map.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                return (Map<String, Object>) resp.getBody().get("extracted");
            }
        } catch (Exception e) {
            System.err.println("AI Service connection fallback: " + e.getMessage());
        }

        // Local Fallback if AI Service is offline
        Map<String, Object> fallback = new HashMap<>();
        fallback.put("issue_category", "Other");
        fallback.put("department", "General Civic Services");
        fallback.put("description", rawText);
        fallback.put("address", "Location not extracted");
        fallback.put("contact_number", "");
        fallback.put("severity", "MEDIUM");
        fallback.put("priority_score", 50);
        fallback.put("confidence", 0.25);
        fallback.put("reasons", List.of("AI service unavailable; neutral fallback used. Manual review required."));
        return fallback;
    }

    public Map<String, Object> transcribeVoice(String audioBase64) {
        try {
            String url = aiServiceUrl + "/api/ai/transcribe";
            Map<String, Object> req = new HashMap<>();
            req.put("audio_base64", audioBase64);

            ResponseEntity<Map> resp = restTemplate.postForEntity(url, authenticatedRequest(req), Map.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                return resp.getBody();
            }
        } catch (Exception e) {
            System.err.println("AI Transcribe fallback: " + e.getMessage());
        }

        Map<String, Object> fallback = new HashMap<>();
        fallback.put("success", false);
        fallback.put("text", "");
        fallback.put("confidence", 0.0);
        fallback.put("language_detected", "unknown");
        fallback.put("message", "Speech-to-text service is unavailable. Please enter the complaint as text.");
        return fallback;
    }

    public Map<String, Object> detectDuplicate(Long categoryId, String description, String address, Double lat, Double lon, List<Map<String, Object>> existingComplaints) {
        try {
            String url = aiServiceUrl + "/api/ai/detect-duplicate";
            Map<String, Object> req = new HashMap<>();
            req.put("category_id", categoryId);
            req.put("description", description);
            req.put("address", address);
            req.put("latitude", lat);
            req.put("longitude", lon);
            req.put("existing_complaints", existingComplaints);

            ResponseEntity<Map> resp = restTemplate.postForEntity(url, authenticatedRequest(req), Map.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                return resp.getBody();
            }
        } catch (Exception e) {
            System.err.println("AI Duplicate Detection fallback: " + e.getMessage());
        }

        Map<String, Object> fallback = new HashMap<>();
        fallback.put("is_duplicate", false);
        fallback.put("highest_similarity", 0.0);
        fallback.put("primary_cluster_complaint_id", null);
        fallback.put("matched_complaints", Collections.emptyList());
        return fallback;
    }

    public Map<String, Object> calculateUserRisk(int totalSubmitted, int verifiedCount, int falseSpamCount) {
        try {
            String url = aiServiceUrl + "/api/ai/calculate-risk";
            Map<String, Object> req = new HashMap<>();
            req.put("total_submitted", totalSubmitted);
            req.put("verified_count", verifiedCount);
            req.put("false_spam_count", falseSpamCount);

            ResponseEntity<Map> resp = restTemplate.postForEntity(url, authenticatedRequest(req), Map.class);
            if (resp.getStatusCode().is2xxSuccessful() && resp.getBody() != null) {
                return resp.getBody();
            }
        } catch (Exception e) {
            System.err.println("AI Risk calculation fallback: " + e.getMessage());
        }

        Map<String, Object> fallback = new HashMap<>();
        fallback.put("reliability_score", 95.0);
        fallback.put("risk_level", "LOW");
        fallback.put("flagged_recommendation", false);
        return fallback;
    }
}
