package com.farm.persistence;

import com.farm.model.FarmData;

import java.io.IOException;

/**
 * Primary online Firebase store that also mirrors every load/save to the local JSON backup file.
 */
public class CloudSyncedDataStore implements DataStore {
    private final FirebaseDataStore cloudStore;
    private final JsonDataStore localBackupStore;

    public CloudSyncedDataStore(FirebaseDataStore cloudStore, JsonDataStore localBackupStore) {
        this.cloudStore = cloudStore;
        this.localBackupStore = localBackupStore;
    }

    @Override
    public FarmData load() throws IOException {
        FarmData cloudData = cloudStore.load();
        mirrorLocally(cloudData);
        return cloudData;
    }

    @Override
    public void save(FarmData data) throws IOException {
        String json = FarmGsonFactory.create().toJson(data);
        saveRawJson(json);
    }

    @Override
    public void saveRawJson(String json) throws IOException {
        // Persist local mirror first so local copy is always safe even if network fails
        mirrorRawLocally(json);
        cloudStore.saveRawJson(json);
    }

    private void mirrorLocally(FarmData data) {
        if (localBackupStore == null || data == null) return;
        try {
            localBackupStore.save(data);
        } catch (IOException e) {
            System.err.println("Warning: Failed to update local cache copy: " + e.getMessage());
        }
    }

    private void mirrorRawLocally(String json) {
        if (localBackupStore == null || json == null) return;
        try {
            localBackupStore.saveRawJson(json);
        } catch (IOException e) {
            System.err.println("Warning: Failed to update local cache copy: " + e.getMessage());
        }
    }

    public FirebaseDataStore getCloudStore() {
        return cloudStore;
    }

    public JsonDataStore getLocalBackupStore() {
        return localBackupStore;
    }
}
