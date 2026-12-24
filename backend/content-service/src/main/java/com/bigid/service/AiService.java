package com.bigid.service;

import com.bigid.domain.UserAccount;
import com.bigid.dto.ApiDtos.AiAssistRequest;
import com.bigid.dto.ApiDtos.AiAssistResponse;
import com.bigid.dto.ApiDtos.AiStatusResponse;
import com.bigid.dto.ApiDtos.CommentResponse;
import com.bigid.dto.ApiDtos.PostResponse;
import com.bigid.exception.ApiException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Service
public class AiService {

    private static final Pattern WORD = Pattern.compile("[A-Za-z][A-Za-z0-9]{2,}");
    private static final Set<String> STOP = Set.of(
            "the", "and", "for", "with", "this", "that", "from", "your", "have", "are", "was", "were",
            "you", "our", "their", "about", "into", "just", "what", "when", "where", "which", "will",
            "can", "not", "but", "all", "any", "how", "who", "why", "has", "had", "been", "they", "them"
    );

    private final PostService posts;
    private final JsonMapper jsonMapper;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    private final String apiKey;
    private final String baseUrl;
    private final String model;

    public AiService(
            PostService posts,
            JsonMapper jsonMapper,
            @Value("${bigid.ai.api-key:}") String apiKey,
            @Value("${bigid.ai.base-url:https://api.openai.com/v1}") String baseUrl,
            @Value("${bigid.ai.model:gpt-4o-mini}") String model
    ) {
        this.posts = posts;
        this.jsonMapper = jsonMapper;
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.model = model;
    }

    public AiStatusResponse status() {
        boolean remote = !apiKey.isBlank();
        return new AiStatusResponse(true, remote ? "model" : "assist", remote ? model : "BIGID Assist");
    }

    public AiAssistResponse assist(UserAccount user, AiAssistRequest request) {
        String action = request.action() == null ? "" : request.action().trim().toUpperCase(Locale.ROOT);
        return switch (action) {
            case "COMPOSE" -> compose(request);
            case "SUMMARY" -> summarize(user, request.postId());
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Use COMPOSE or SUMMARY");
        };
    }

    private AiAssistResponse compose(AiAssistRequest request) {
        String title = blankToEmpty(request.title());
        String body = blankToEmpty(request.body());
        if (title.isBlank() && body.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Add a title or details before using AI");
        }
        if (!apiKey.isBlank()) {
            AiAssistResponse remote = remoteCompose(title, body, request.type());
            if (remote != null) {
                return remote;
            }
        }
        String nextTitle = polishTitle(title, body);
        String nextBody = polishBody(body);
        return new AiAssistResponse(nextTitle, nextBody, suggestTags(nextTitle, nextBody, request.type()), null, "assist");
    }

    private AiAssistResponse summarize(UserAccount user, Long postId) {
        if (postId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Post id is required to summarize");
        }
        PostResponse post = posts.get(postId, user);
        List<CommentResponse> comments = posts.listComments(postId);
        if (!apiKey.isBlank()) {
            AiAssistResponse remote = remoteSummary(post, comments);
            if (remote != null) {
                return remote;
            }
        }
        return new AiAssistResponse(post.title(), post.body(), List.of(), localSummary(post, comments), "assist");
    }

    private AiAssistResponse remoteCompose(String title, String body, String type) {
        String prompt = """
                Improve this BIGID community post. Keep the original meaning.
                Return JSON only with keys title, body, tags.
                title: a clear headline under 90 characters.
                body: 2-4 concise sentences.
                tags: array of 3-6 lowercase tags without #.
                Type: %s
                Title: %s
                Body: %s
                """.formatted(blankToEmpty(type), title, body);
        JsonNode json = completeJson(prompt);
        if (json == null) {
            return null;
        }
        String nextTitle = text(json, "title", polishTitle(title, body));
        String nextBody = text(json, "body", polishBody(body));
        List<String> tags = new ArrayList<>();
        if (json.get("tags") != null && json.get("tags").isArray()) {
            json.get("tags").forEach(node -> {
                String tag = node.asString("").trim().toLowerCase(Locale.ROOT).replace("#", "");
                if (!tag.isBlank()) {
                    tags.add(tag);
                }
            });
        }
        if (tags.isEmpty()) {
            tags.addAll(suggestTags(nextTitle, nextBody, type));
        }
        return new AiAssistResponse(nextTitle, nextBody, tags.stream().distinct().limit(6).toList(), null, "model");
    }

    private AiAssistResponse remoteSummary(PostResponse post, List<CommentResponse> comments) {
        StringBuilder thread = new StringBuilder();
        thread.append("Title: ").append(blankToEmpty(post.title())).append('\n');
        thread.append("Body: ").append(blankToEmpty(post.body())).append('\n');
        comments.forEach(comment -> thread.append("- ").append(comment.username()).append(": ").append(comment.content()).append('\n'));
        String prompt = """
                Summarize this BIGID thread in 3 short sentences for a community reader.
                Return JSON only with key summary.
                %s
                """.formatted(thread);
        JsonNode json = completeJson(prompt);
        if (json == null) {
            return null;
        }
        String summary = text(json, "summary", localSummary(post, comments));
        return new AiAssistResponse(post.title(), post.body(), List.of(), summary, "model");
    }

    private JsonNode completeJson(String prompt) {
        try {
            String payload = jsonMapper.writeValueAsString(java.util.Map.of(
                    "model", model,
                    "temperature", 0.4,
                    "messages", List.of(
                            java.util.Map.of("role", "system", "content", "You help a location-based community app. Reply with JSON only."),
                            java.util.Map.of("role", "user", "content", prompt)
                    )
            ));
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/chat/completions"))
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                return null;
            }
            JsonNode root = jsonMapper.readTree(response.body());
            String content = root.path("choices").path(0).path("message").path("content").asString("");
            int start = content.indexOf('{');
            int end = content.lastIndexOf('}');
            if (start < 0 || end <= start) {
                return null;
            }
            return jsonMapper.readTree(content.substring(start, end + 1));
        } catch (Exception ex) {
            return null;
        }
    }

    private String localSummary(PostResponse post, List<CommentResponse> comments) {
        String place = List.of(blankToEmpty(post.location()), blankToEmpty(post.country())).stream()
                .filter(value -> !value.isBlank())
                .reduce((left, right) -> left + ", " + right)
                .orElse("the community");
        String lead = firstSentence(blankToEmpty(post.body()));
        if (comments.isEmpty()) {
            return "This " + (post.type() == null ? "post" : post.type().name().toLowerCase(Locale.ROOT)) + " from " + place
                    + " is about " + blankToEmpty(post.title()) + ". " + lead
                    + " No replies yet, so this is a good thread to start.";
        }
        String voices = comments.stream().map(CommentResponse::username).distinct().limit(3).reduce((a, b) -> a + ", " + b).orElse("members");
        String latest = comments.get(comments.size() - 1).content();
        return comments.size() + " replies from " + voices + " discuss " + blankToEmpty(post.title())
                + " in " + place + ". " + lead + " Latest note: " + firstSentence(latest);
    }

    private String polishTitle(String title, String body) {
        String source = title.isBlank() ? firstSentence(body) : title;
        String cleaned = source.replaceAll("\\s+", " ").trim();
        if (cleaned.isBlank()) {
            return "Community update";
        }
        cleaned = cleaned.substring(0, 1).toUpperCase(Locale.ROOT) + cleaned.substring(1);
        if (cleaned.length() > 90) {
            cleaned = cleaned.substring(0, 87).trim() + "...";
        }
        return cleaned;
    }

    private String polishBody(String body) {
        String cleaned = body.replaceAll("\\s+", " ").trim();
        if (cleaned.isBlank()) {
            return "Sharing this with the community so people nearby can weigh in.";
        }
        StringBuilder next = new StringBuilder();
        for (String sentence : cleaned.split("(?<=[.!?])\\s+")) {
            String part = sentence.trim();
            if (part.isBlank()) {
                continue;
            }
            next.append(part.substring(0, 1).toUpperCase(Locale.ROOT)).append(part.substring(1));
            if (!part.matches(".*[.!?]$")) {
                next.append('.');
            }
            next.append(' ');
        }
        return next.toString().trim();
    }

    private List<String> suggestTags(String title, String body, String type) {
        LinkedHashSet<String> tags = new LinkedHashSet<>();
        if (type != null && !type.isBlank()) {
            tags.add(type.toLowerCase(Locale.ROOT));
        }
        var matcher = WORD.matcher((title + " " + body).toLowerCase(Locale.ROOT));
        while (matcher.find() && tags.size() < 6) {
            String word = matcher.group();
            if (!STOP.contains(word)) {
                tags.add(word);
            }
        }
        return List.copyOf(tags);
    }

    private String firstSentence(String value) {
        String cleaned = value.replaceAll("\\s+", " ").trim();
        if (cleaned.isBlank()) {
            return "";
        }
        int end = cleaned.length();
        for (char mark : new char[] {'.', '!', '?'}) {
            int index = cleaned.indexOf(mark);
            if (index > 12 && index < end) {
                end = index + 1;
            }
        }
        return cleaned.substring(0, Math.min(end, 180)).trim();
    }

    private String text(JsonNode json, String field, String fallback) {
        String value = json.path(field).asString("");
        return value.isBlank() ? fallback : value.trim();
    }

    private String blankToEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
