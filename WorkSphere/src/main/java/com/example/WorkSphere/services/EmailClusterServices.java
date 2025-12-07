package com.example.WorkSphere.services;

import com.example.WorkSphere.model.*;
import com.example.WorkSphere.repositories.EmailClusterRepository;
import com.example.WorkSphere.repositories.EmailRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class EmailClusterServices {

    @Autowired private EmailClusterRepository emailClusterRepository;
    @Autowired private EmailRepository emailRepository;

    private final WebClient webClient;

    @Value("${gemini.api.key}")
    private String apiKey;

    public EmailClusterServices(WebClient.Builder webClientBuilder) {
        this.webClient = webClientBuilder.baseUrl("https://generativelanguage.googleapis.com").build();
    }

    public Mono<EmailCluster> determineClusterWithAI(String subject, String snippet, User user) {
        // --- CORRECTED MODEL NAME ---
        String url = "/v1/models/gemini-2.5-flash:generateContent?key=" + apiKey;

        String prompt = "You are an expert email classifier. Your task is to classify an email into exactly ONE of the following categories: " +
                        "'Meeting Invitation', 'Work', 'OTP', 'Advertisement', 'Shopping', 'Job Offer', 'Social', 'Finance', 'Travel', 'Others'.\n\n" +
                        "Analyze the subject and snippet. Respond with ONLY the category name and nothing else. For example, if the category is OTP, your entire response should be just 'OTP'.\n\n" +
                        "---\n" +
                        "Subject: " + subject + "\n" +
                        "Snippet: " + snippet + "\n" +
                        "---\n" +
                        "Category:";

        PartDto part = new PartDto();
        part.setText(prompt);
        ContentDto content = new ContentDto();
        content.setParts(List.of(part));
        GeminiRequestDto requestDto = new GeminiRequestDto();
        requestDto.setContents(List.of(content));

        return webClient.post()
                .uri(url)
                .body(BodyInserters.fromValue(requestDto))
                .retrieve()
                .bodyToMono(JsonNode.class)
                .doOnError(error -> {
                    System.err.println("Error calling Gemini API for email clustering: " + error.getMessage());
                })
                .map(responseNode -> {
                    if (responseNode.has("candidates") && !responseNode.get("candidates").isEmpty()) {
                        String clusterName = responseNode.path("candidates").get(0).path("content").path("parts").get(0).path("text").asText("Others").trim();
                        if (clusterName.isEmpty() || clusterName.length() > 50) {
                            return findOrCreateCluster("Others", user);
                        }
                        return findOrCreateCluster(clusterName, user);
                    } else {
                        System.err.println("Gemini response did not contain any candidates. Defaulting to 'Others'.");
                        return findOrCreateCluster("Others", user);
                    }
                })
                .onErrorResume(e -> {
                    System.err.println("Caught exception during Gemini API call. Defaulting to 'Others'.");
                    return Mono.just(findOrCreateCluster("Others", user));
                });
    }

    public EmailCluster findOrCreateCluster(String name, User user) {
        return emailClusterRepository.findByNameAndOwner(name, user)
            .orElseGet(() -> {
                EmailCluster newCluster = new EmailCluster();
                newCluster.setName(name);
                newCluster.setOwner(user);
                return emailClusterRepository.save(newCluster);
            });
    }

    public List<String> getClusterNamesForUser(User user) {
        return emailClusterRepository.findAllByOwner(user).stream()
                .map(EmailCluster::getName)
                .collect(Collectors.toList());
    }

    public Page<Email> getEmailsByClusterName(User user, String clusterName, Pageable pageable) {
        return emailClusterRepository.findByNameAndOwner(clusterName, user)
                .map(cluster -> emailRepository.findByOwnerAndCluster(user, cluster, pageable))
                .orElse(Page.empty());
    }

    public Map<String, Long> getClusterStats(User user) {
        return emailClusterRepository.findAllByOwner(user).stream()
                .collect(Collectors.toMap(
                        EmailCluster::getName,
                        cluster -> (long) cluster.getEmails().size()
                ));
    }
}