package com.farm.persistence;

import com.farm.model.*;
import com.google.gson.*;

import java.io.*;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class JsonDataStore implements DataStore {
    private final File file;
    private final Gson gson;

    public JsonDataStore(String filePath) {
        this.file = new File(filePath);
        this.gson = new GsonBuilder()
                .setPrettyPrinting()
                .registerTypeAdapter(LocalDate.class, new LocalDateAdapter())
                .registerTypeAdapter(LocalDateTime.class, new LocalDateTimeAdapter())
                .registerTypeAdapter(User.class, new UserPolymorphicAdapter())
                .create();
    }

    @Override
    public FarmData load() {
        if (!file.exists()) {
            return SeedDataFactory.createDefaultFarmData();
        }
        try (Reader reader = new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8)) {
            FarmData data = gson.fromJson(reader, FarmData.class);
            if (data == null) {
                return SeedDataFactory.createDefaultFarmData();
            }
            data.rebuildReferences();
            return data;
        } catch (Exception e) {
            System.err.println("Failed to load JSON data, loading defaults: " + e.getMessage());
            return SeedDataFactory.createDefaultFarmData();
        }
    }

    @Override
    public void save(FarmData data) {
        try {
            if (file.getParentFile() != null) {
                file.getParentFile().mkdirs();
            }
            try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
                gson.toJson(data, writer);
            }
        } catch (IOException e) {
            System.err.println("Failed to save JSON data: " + e.getMessage());
        }
    }

    private static class LocalDateAdapter implements JsonSerializer<LocalDate>, JsonDeserializer<LocalDate> {
        @Override
        public JsonElement serialize(LocalDate src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.toString());
        }

        @Override
        public LocalDate deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            return LocalDate.parse(json.getAsString());
        }
    }

    private static class LocalDateTimeAdapter implements JsonSerializer<LocalDateTime>, JsonDeserializer<LocalDateTime> {
        @Override
        public JsonElement serialize(LocalDateTime src, Type typeOfSrc, JsonSerializationContext context) {
            return new JsonPrimitive(src.toString());
        }

        @Override
        public LocalDateTime deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) {
            return LocalDateTime.parse(json.getAsString());
        }
    }

    private static class UserPolymorphicAdapter implements JsonSerializer<User>, JsonDeserializer<User> {
        @Override
        public JsonElement serialize(User src, Type typeOfSrc, JsonSerializationContext context) {
            return context.serialize(src, src.getClass());
        }

        @Override
        public User deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
                throws JsonParseException {
            JsonObject obj = json.getAsJsonObject();
            String roleStr = obj.get("role").getAsString();
            Role role = Role.valueOf(roleStr);
            return switch (role) {
                case ADMIN -> context.deserialize(json, Admin.class);
                case VETERINARIAN -> context.deserialize(json, Veterinarian.class);
                case CATTLE_HANDLER -> context.deserialize(json, CattleHandler.class);
                case COOP_WORKER -> context.deserialize(json, CoopWorker.class);
            };
        }
    }
}
