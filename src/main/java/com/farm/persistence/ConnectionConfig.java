package com.farm.persistence;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class ConnectionConfig {
    private static final String CLOUD_RESOURCE = "/com/farm/persistence/cloud-config.properties";
    private static final String EMAIL_RESOURCE = "/com/farm/persistence/email-service.properties";

    private ConnectionConfig() {}

    public static Path userConfigPath() {
        return Path.of(System.getProperty("user.home"), ".farm-management-app", "connection.properties");
    }

    public static String getFirebaseUrl() {
        Properties userProps = loadUserProperties();
        Properties resProps = loadResourceProperties(CLOUD_RESOURCE);
        return firstNonBlank(
                System.getProperty("farm.firebase.url"),
                System.getenv("FARM_FIREBASE_URL"),
                userProps.getProperty("firebase.database.url", ""),
                resProps.getProperty("firebase.database.url", "")
        );
    }

    public static String getEmailServiceUrl() {
        Properties userProps = loadUserProperties();
        Properties resProps = loadResourceProperties(EMAIL_RESOURCE);
        return firstNonBlank(
                System.getProperty("farm.email.url"),
                System.getenv("FARM_EMAIL_URL"),
                userProps.getProperty("reset.api.url", ""),
                resProps.getProperty("reset.api.url", "")
        );
    }

    public static void saveUserSettings(String firebaseUrl, String emailServiceUrl) throws IOException {
        Path path = userConfigPath();
        if (path.getParent() != null) {
            Files.createDirectories(path.getParent());
        }
        Properties props = new Properties();
        props.setProperty("firebase.database.url", firebaseUrl == null ? "" : firebaseUrl.trim());
        props.setProperty("reset.api.url", emailServiceUrl == null ? "" : emailServiceUrl.trim());
        try (OutputStream out = Files.newOutputStream(path)) {
            props.store(out, "Farm Management Application - Cloud & Email Service Configuration");
        }
    }

    private static Properties loadUserProperties() {
        Properties props = new Properties();
        Path path = userConfigPath();
        if (Files.isRegularFile(path)) {
            try (InputStream in = Files.newInputStream(path)) {
                props.load(in);
            } catch (IOException ignored) {
            }
        }
        return props;
    }

    private static Properties loadResourceProperties(String resourcePath) {
        Properties props = new Properties();
        try (InputStream in = ConnectionConfig.class.getResourceAsStream(resourcePath)) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
        }
        return props;
    }

    private static String firstNonBlank(String... values) {
        for (String v : values) {
            if (v != null && !v.isBlank()) {
                return v.trim();
            }
        }
        return "";
    }
}
