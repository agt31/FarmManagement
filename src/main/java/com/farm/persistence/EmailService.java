package com.farm.persistence;

import com.google.gson.Gson;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class EmailService {
    private static final Gson GSON = new Gson();
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    private final String explicitServiceUrl;

    public EmailService() {
        this.explicitServiceUrl = null;
    }

    EmailService(String serviceUrl) {
        this.explicitServiceUrl = serviceUrl == null ? "" : serviceUrl.trim();
    }

    private String resolveUrl() {
        if (explicitServiceUrl != null) {
            return explicitServiceUrl;
        }
        return ConnectionConfig.getEmailServiceUrl();
    }

    public boolean isConfigured() {
        return isValidServiceUrl(resolveUrl());
    }

    public static boolean isValidServiceUrl(String candidate) {
        if (candidate == null || candidate.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(candidate.trim());
            return uri.getHost() != null
                    && ("https".equalsIgnoreCase(uri.getScheme())
                    || ("http".equalsIgnoreCase(uri.getScheme())
                    && ("localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost()))));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public String checkHealth() throws IOException, InterruptedException {
        String url = resolveUrl();
        if (!isValidServiceUrl(url)) {
            throw new IllegalStateException("Email service URL is missing or invalid.");
        }
        String baseUrl = url.endsWith("/") ? url : url + "/";
        URI endpoint = URI.create(baseUrl).resolve("health");
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(15))
                .GET()
                .build();
        HttpResponse<String> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) {
            throw new IOException("Health check returned HTTP " + response.statusCode());
        }
        return response.body();
    }

    public void sendVerificationCode(String recipient, String code) throws IOException, InterruptedException {
        String url = resolveUrl();
        if (!isValidServiceUrl(url)) {
            throw new IllegalStateException("The hosted email service URL is not configured.");
        }
        if (recipient == null || recipient.isBlank() || code == null || !code.matches("\\d{6}")) {
            throw new IllegalArgumentException("A recipient and six-digit verification code are required.");
        }

        String baseUrl = url.endsWith("/") ? url : url + "/";
        URI endpoint = URI.create(baseUrl).resolve("api/reset-code");
        String requestBody = GSON.toJson(new ResetCodeRequest(recipient, code));
        HttpRequest request = HttpRequest.newBuilder(endpoint)
                .timeout(Duration.ofSeconds(90))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                .build();

        HttpResponse<Void> response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.discarding());
        if (response.statusCode() != 202) {
            throw new IOException("The email service returned HTTP " + response.statusCode() + ".");
        }
    }

    private record ResetCodeRequest(String recipient, String code) {}
}
