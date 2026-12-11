package com.farm.persistence;

import com.farm.model.*;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class FirebaseDataStoreTest {
    @TempDir
    Path temporaryDirectory;

    @Test
    void validatesHttpsAndLocalhostUrlsOnly() {
        assertFalse(new FirebaseDataStore("").isConfigured());
        assertFalse(new FirebaseDataStore("http://example.com").isConfigured());
        assertTrue(new FirebaseDataStore("https://demo-default-rtdb.europe-west1.firebasedatabase.app").isConfigured());
        assertTrue(new FirebaseDataStore("http://127.0.0.1:9000").isConfigured());
    }

    @Test
    void savesAndReloadsFarmDataOverHttpAndMirrorsLocally() throws IOException {
        AtomicReference<String> storedJson = new AtomicReference<>("null");
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/farmData.json", exchange -> {
            if ("PUT".equalsIgnoreCase(exchange.getRequestMethod())) {
                String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
                storedJson.set(body);
                byte[] resp = body.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, resp.length);
                exchange.getResponseBody().write(resp);
            } else {
                byte[] resp = storedJson.get().getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200, resp.length);
                exchange.getResponseBody().write(resp);
            }
            exchange.close();
        });
        server.start();

        try {
            String baseUrl = "http://127.0.0.1:" + server.getAddress().getPort();
            FirebaseDataStore cloudStore = new FirebaseDataStore(baseUrl);
            JsonDataStore localStore = new JsonDataStore(temporaryDirectory.resolve("cache.json").toString());
            CloudSyncedDataStore syncedStore = new CloudSyncedDataStore(cloudStore, localStore);

            // Empty cloud database ("null") falls back to SeedDataFactory defaults
            FarmData initial = syncedStore.load();
            assertFalse(initial.getUsers().isEmpty());

            // Modify and save to cloud + local mirror
            Zone paddock = initial.getZones().get(0);
            Animal added = new Animal("TR-9001", Species.CATTLE, "Holstein", Sex.FEMALE,
                    LocalDate.of(2025, 2, 1), 310, 500, Purpose.DAIRY, paddock);
            initial.getAnimals().add(added);
            syncedStore.save(initial);

            // Reload from cloud and verify polymorphic Users + Zone <-> Animal references
            FarmData reloaded = syncedStore.load();
            Animal loadedAnimal = reloaded.findAnimalByTag("TR-9001");
            assertNotNull(loadedAnimal);
            assertSame(reloaded.findZoneByName(paddock.getName()), loadedAnimal.getCurrentZone());
            assertTrue(reloaded.getUsers().stream().anyMatch(u -> u instanceof Admin));

            // Local mirror also received the update
            assertNotNull(localStore.load().findAnimalByTag("TR-9001"));
        } finally {
            server.stop(0);
        }
    }
}
