package com.farm.persistence;

import com.farm.model.FarmData;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Online JSON persistence backed by Firebase Realtime Database REST API using Gson.
 */
public class FirebaseDataStore implements DataStore {
    private static final HttpClient HTTP_CLIENT = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(8))
            .build();

    private final String databaseUrl;
    private final Gson gson;

    public FirebaseDataStore() {
        this(ConnectionConfig.getFirebaseUrl());
    }

    public FirebaseDataStore(String databaseUrl) {
        this.databaseUrl = databaseUrl == null ? "" : databaseUrl.trim();
        this.gson = FarmGsonFactory.create();
    }

    public boolean isConfigured() {
        if (databaseUrl.isBlank()) {
            return false;
        }
        try {
            URI uri = URI.create(databaseUrl);
            return uri.getHost() != null
                    && ("https".equalsIgnoreCase(uri.getScheme())
                    || ("http".equalsIgnoreCase(uri.getScheme())
                    && ("localhost".equalsIgnoreCase(uri.getHost()) || "127.0.0.1".equals(uri.getHost()))));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public String getDatabaseUrl() {
        return databaseUrl;
    }

    @Override
    public FarmData load() throws IOException {
        if (!isConfigured()) {
            throw new IOException("Firebase Realtime Database URL is not configured.");
        }

        HttpRequest request = HttpRequest.newBuilder(buildEndpoint())
                .timeout(Duration.ofSeconds(12))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> response;
        try {
            response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while loading farm data from Firebase.", e);
        }

        if (response.statusCode() != 200) {
            throw new IOException("Firebase returned HTTP " + response.statusCode() + " while loading farm data.");
        }

        String body = response.body() == null ? "" : response.body().trim();
        if (body.isEmpty() || "null".equals(body)) {
            return SeedDataFactory.createDefaultFarmData();
        }

        try {
            FarmData data = gson.fromJson(body, FarmData.class);
            if (data == null) {
                return SeedDataFactory.createDefaultFarmData();
            }
            data.rebuildReferences();
            return data;
        } catch (JsonParseException | IllegalStateException | IllegalArgumentException | NullPointerException e) {
            throw new IOException("Cloud farm data JSON is invalid and could not be parsed.", e);
        }
    }

    @Override
    public void save(FarmData data) throws IOException {
        saveRawJson(gson.toJson(data));
    }

    @Override
    public void saveRawJson(String json) throws IOException {
        if (!isConfigured()) {
            throw new IOException("Firebase Realtime Database URL is not configured.");
        }

        HttpRequest request = HttpRequest.newBuilder(buildEndpoint())
                .timeout(Duration.ofSeconds(12))
                .header("Content-Type", "application/json; charset=UTF-8")
                .PUT(HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;
        try {
            response = HTTP_CLIENT.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while saving farm data to Firebase.", e);
        }

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("Firebase returned HTTP " + response.statusCode() + " while saving farm data.");
        }
    }

    private URI buildEndpoint() {
        String base = databaseUrl.endsWith("/") ? databaseUrl : databaseUrl + "/";
        return URI.create(base + "farmData.json");
    }
}
