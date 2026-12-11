package com.farm.model;

public class InventoryItem {
    private String itemName;
    private ItemCategory category;
    private UnitType unit;
    private double inStock;
    private double threshold;
    private StockStatus status;

    public InventoryItem(String itemName, ItemCategory category, UnitType unit, double inStock, double threshold) {
        this.itemName = itemName;
        this.category = category;
        this.unit = unit;
        this.inStock = Math.max(0, inStock);
        this.threshold = Math.max(0, threshold);
        recalculateStatus();
    }

    public void adjustStock(double qty, boolean isAdd) {
        if (qty < 0) return;
        if (isAdd) {
            this.inStock += qty;
        } else {
            this.inStock = Math.max(0, this.inStock - qty);
        }
        recalculateStatus();
    }

    public StockStatus recalculateStatus() {
        if (inStock <= threshold * 0.5) {
            this.status = StockStatus.CRITICAL;
        } else if (inStock <= threshold) {
            this.status = StockStatus.LOW_STOCK;
        } else {
            this.status = StockStatus.NORMAL;
        }
        return this.status;
    }

    public boolean isBelowThreshold() {
        return inStock <= threshold;
    }

    public String getItemName() { return itemName; }
    public void setItemName(String itemName) { this.itemName = itemName; }
    public ItemCategory getCategory() { return category; }
    public void setCategory(ItemCategory category) { this.category = category; }
    public UnitType getUnit() { return unit; }
    public void setUnit(UnitType unit) { this.unit = unit; }
    public double getInStock() { return inStock; }
    public double getThreshold() { return threshold; }
    public void setThreshold(double threshold) { this.threshold = threshold; recalculateStatus(); }
    public StockStatus getStatus() { return status; }

    public String getFormattedStock() {
        return String.format("%,.0f %s", inStock, unit.getSymbol());
    }

    public String getFormattedThreshold() {
        return String.format("%,.0f %s", threshold, unit.getSymbol());
    }

    @Override
    public String toString() {
        return itemName + " (" + getFormattedStock() + ")";
    }
}
