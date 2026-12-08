package com.farm.persistence;

import com.farm.model.FarmData;

public interface DataStore {
    FarmData load();
    void save(FarmData data);
}
