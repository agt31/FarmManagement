package com.farm.model;

public enum DiagnosisType {
    NO_ISSUE("No Issue"),
    RESPIRATORY("Respiratory"),
    DIARRHEA("Diarrhea"),
    LAMENESS("Lameness"),
    BLOAT("Bloat"),
    FEVER("Fever"),
    WOUND("Wound"),
    LETHARGY("Lethargy");

    private final String displayName;

    DiagnosisType(String displayName) {
        this.displayName = displayName;
    }

    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return NO_ISSUE.displayName;
        }
        String trimmed = raw.trim();
        for (DiagnosisType dt : values()) {
            if (dt.name().equalsIgnoreCase(trimmed) || dt.displayName.equalsIgnoreCase(trimmed)) {
                return dt.displayName;
            }
        }
        return trimmed;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
