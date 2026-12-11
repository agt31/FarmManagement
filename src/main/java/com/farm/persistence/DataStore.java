package com.farm.persistence;

import com.farm.model.FarmData;

import java.io.IOException;

public interface DataStore {
    FarmData load() throws IOException;
    void save(FarmData data) throws IOException;

    default void saveRawJson(String json) throws IOException {
        FarmData parsed = FarmGsonFactory.create().fromJson(json, FarmData.class);
        if (parsed != null) {
            parsed.rebuildReferences();
            save(parsed);
        }
    }
}
