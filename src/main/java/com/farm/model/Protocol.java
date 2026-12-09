package com.farm.model;

public class Protocol {
    private String protocolName;
    private DiagnosisType targetDiagnosis;
    private InventoryItem defaultMed;
    private double dosageMl;
    private int frequencyHours;
    private int durationDays;
    private boolean autoQuarantine;

    public Protocol(String protocolName, DiagnosisType targetDiagnosis, InventoryItem defaultMed,
                    double dosageMl, int frequencyHours, int durationDays, boolean autoQuarantine) {
        this.protocolName = protocolName;
        this.targetDiagnosis = targetDiagnosis;
        this.defaultMed = defaultMed;
        this.dosageMl = dosageMl;
        this.frequencyHours = Math.max(1, frequencyHours);
        this.durationDays = Math.max(1, durationDays);
        this.autoQuarantine = autoQuarantine;
    }

    public boolean matchesCondition(DiagnosisType d) {
        return d != null && d == this.targetDiagnosis;
    }

    public double getTotalCourseDosage() {
        int applications = (durationDays * 24) / frequencyHours;
        return applications * dosageMl;
    }

    public String getProtocolName() { return protocolName; }
    public DiagnosisType getTargetDiagnosis() { return targetDiagnosis; }
    public InventoryItem getDefaultMed() { return defaultMed; }
    public double getDosageMl() { return dosageMl; }
    public int getFrequencyHours() { return frequencyHours; }
    public int getDurationDays() { return durationDays; }
    public boolean isAutoQuarantine() { return autoQuarantine; }

    @Override
    public String toString() {
        return protocolName;
    }
}
