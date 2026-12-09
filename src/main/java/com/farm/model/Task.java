package com.farm.model;

import java.time.LocalDateTime;

public class Task {
    private int taskId;
    private String title;
    private TaskType type;
    private User assignedTo;
    private LocalDateTime dueTime;
    private TaskStatus status;
    private InventoryItem relatedItem;

    public Task(int taskId, String title, TaskType type, User assignedTo,
                LocalDateTime dueTime, TaskStatus status, InventoryItem relatedItem) {
        this.taskId = taskId;
        this.title = title;
        this.type = type;
        this.assignedTo = assignedTo;
        this.dueTime = dueTime;
        this.status = status;
        this.relatedItem = relatedItem;
    }

    public void approve() {
        this.status = TaskStatus.APPROVED;
    }

    public void markCompleted() {
        this.status = TaskStatus.COMPLETED;
    }

    public boolean isOverdue(LocalDateTime now) {
        return status != TaskStatus.COMPLETED && dueTime != null && now.isAfter(dueTime);
    }

    public int getTaskId() { return taskId; }
    public String getTitle() { return title; }
    public TaskType getType() { return type; }
    public User getAssignedTo() { return assignedTo; }
    public LocalDateTime getDueTime() { return dueTime; }
    public TaskStatus getStatus() { return status; }
    public void setStatus(TaskStatus status) { this.status = status; }
    public InventoryItem getRelatedItem() { return relatedItem; }
}
