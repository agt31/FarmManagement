package com.farm.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class FarmDataWorkflowTest {
    @Test
    void netProfitIncludesOnlyCompletedTransactionsUpToToday() {
        FarmData data = new FarmData();
        LocalDate today = LocalDate.now();
        data.addTransaction(transaction(today, 100, TransactionStatus.COMPLETED));
        data.addTransaction(transaction(today, 900, TransactionStatus.PENDING));
        data.addTransaction(transaction(today.plusDays(1), 700, TransactionStatus.COMPLETED));
        data.addTransaction(transaction(today.minusDays(31), 500, TransactionStatus.COMPLETED));

        assertEquals(100, data.calculateNetProfit(30));
    }

    @Test
    void weightChangesRecalculateMarketReadinessAndFullZoneMoveKeepsSourceMembership() {
        Zone source = new Zone("Source", Species.CATTLE, ZoneKind.PADDOCK, 2, 1, 1, null, false);
        Zone full = new Zone("Full", Species.CATTLE, ZoneKind.BARN, 1, 1, 1, null, false);
        Animal target = animal("target", source, 500, 600);
        animal("occupant", full, 400, 600);

        target.updateWeight(650);
        assertEquals(AnimalStatus.MARKET_READY, target.getStatus());
        target.updateWeight(550);
        assertEquals(AnimalStatus.FEEDING, target.getStatus());

        assertFalse(target.moveToZone(full));
        assertSame(source, target.getCurrentZone());
        assertTrue(source.getAnimals().contains(target));
        assertFalse(full.getAnimals().contains(target));
    }

    @Test
    void treatmentCannotConsumeMoreMedicationThanAvailable() {
        FarmData data = new FarmData();
        InventoryItem medication = new InventoryItem("Medicine", ItemCategory.MEDICATION, UnitType.ML, 2, 1);
        Treatment treatment = new Treatment(null, DiagnosisType.RESPIRATORY,
                HealthStatus.ILLNESS, medication, 3, false, LocalDate.now());

        assertThrows(IllegalStateException.class, () -> data.logTreatment(treatment));
        assertEquals(2, medication.getInStock());
        assertTrue(data.getTreatments().isEmpty());
    }

    @Test
    void treatmentProtocolCreatesSequentialDoseTasksAndDeductsStock() {
        FarmData data = new FarmData();
        User veterinarian = data.createUser("Vet", "vet", "vet@example.com", "A-very-long-password", Role.VETERINARIAN);
        InventoryItem medication = new InventoryItem("Medicine", ItemCategory.MEDICATION, UnitType.ML, 10, 1);
        Animal animal = animal("cow", null, 300, 500);
        Protocol protocol = new Protocol("Course", DiagnosisType.RESPIRATORY, medication, 2, 12, 1, false);
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 8, 0);

        TreatmentPlan plan = data.startTreatmentPlan(animal, protocol, veterinarian, start);
        assertEquals(2, plan.getTotalDoses());
        assertEquals(1, data.getTasks().size());

        Task firstDose = data.getTasks().get(0);
        data.completeTask(firstDose, veterinarian, start);
        assertEquals(8, medication.getInStock());
        assertEquals(1, plan.getCompletedDoses());
        assertTrue(plan.isActive());

        data.getEngine().generateTreatmentTasks(start.plusHours(12));
        assertEquals(2, data.getTasks().size());
        data.completeTask(data.getTasks().get(1), veterinarian, start.plusHours(12));
        assertEquals(6, medication.getInStock());
        assertFalse(plan.isActive());
    }

    @Test
    void approvedPurchaseOrderChangesStockOnlyWhenReceived() {
        FarmData data = new FarmData();
        InventoryItem feed = new InventoryItem("Feed", ItemCategory.FEED, UnitType.KG, 2, 10);
        Task order = data.getEngine().createAutoOrderTask(feed);
        order.approvePurchaseOrder("Supplier", 8);

        assertEquals(2, feed.getInStock());
        User admin = data.createUser("Admin", "admin", "admin@example.com", "A-very-long-password", Role.ADMIN);
        data.receivePurchaseOrder(order, admin, LocalDateTime.now());
        assertEquals(10, feed.getInStock());
        assertEquals(TaskStatus.COMPLETED, order.getStatus());
    }

    @Test
    void taskCompletionStoresTimestampAndRejectsOtherUsers() {
        FarmData data = new FarmData();
        User assigned = data.createUser("Assigned", "assigned", "assigned@example.com",
                "A-very-long-password", Role.CATTLE_HANDLER);
        User other = data.createUser("Other", "other", "other@example.com",
                "A-very-long-password", Role.COOP_WORKER);
        Task task = new Task(data.nextTaskId(), "Feed", TaskType.FEEDING, assigned,
                LocalDateTime.now(), TaskStatus.SCHEDULED, null);

        assertThrows(SecurityException.class,
                () -> data.completeTask(task, other, LocalDateTime.now()));
        LocalDateTime completedAt = LocalDateTime.now();
        data.completeTask(task, assigned, completedAt);
        assertEquals(completedAt, task.getCompletedAt());
        assertEquals(TaskStatus.COMPLETED, task.getStatus());
    }

    @Test
    void feedIssueRequiresAvailableStockAndRecordsConsumption() {
        FarmData data = new FarmData();
        Zone zone = new Zone("Paddock", Species.CATTLE, ZoneKind.PADDOCK, 10, 1, 1, null, false);
        InventoryItem feed = new InventoryItem("Feed", ItemCategory.FEED, UnitType.KG, 5, 1);
        data.getZones().add(zone);
        data.getInventory().add(feed);

        assertThrows(IllegalStateException.class, () -> data.logFeedIssue(
                zone, feed, 6, LocalDateTime.now(), "Operator"));
        data.logFeedIssue(zone, feed, 2, LocalDateTime.now(), "Operator");
        assertEquals(3, feed.getInStock());
        assertEquals(1, data.getFeedIssueRecords().size());
    }

    @Test
    void legacyPasswordHashUpgradesAfterSuccessfulAuthentication() throws Exception {
        Admin user = new Admin("001", "Admin", "admin", "legacy-password");
        String oldSalt = "legacy-salt";
        java.security.MessageDigest digest = java.security.MessageDigest.getInstance("SHA-256");
        digest.update(oldSalt.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        String oldHash = java.util.Base64.getEncoder().encodeToString(
                digest.digest("legacy-password".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        setField(user, "salt", oldSalt);
        setField(user, "passwordHash", oldHash);
        setField(user, "passwordIterations", 0);

        assertTrue(user.checkPassword("legacy-password"));
        assertTrue(user.checkPassword("legacy-password"));
        assertFalse(user.checkPassword("wrong-password"));
        assertTrue((int) getField(user, "passwordIterations") > 0);
    }

    @Test
    void defaultAccountPasswordsAreInitializedOnlyOnce() {
        FarmData data = new FarmData();
        User user = data.createUser("Admin", "admin", "old-password", Role.ADMIN);

        assertTrue(data.initializeDefaultAccountPasswords());
        assertTrue(user.checkPassword("1234"));
        assertFalse(user.checkPassword("old-password"));

        user.setPassword("changed-after-first-login");
        assertFalse(data.initializeDefaultAccountPasswords());
        assertTrue(user.checkPassword("changed-after-first-login"));
        assertFalse(user.checkPassword("1234"));
    }


    @Test
    void calculateNetProfitAllIncludesOlderCompletedTransactions() {
        FarmData data = new FarmData();
        LocalDate today = LocalDate.now();
        data.addTransaction(transaction(today.minusYears(3), 400, TransactionStatus.COMPLETED));
        data.addTransaction(transaction(today.minusDays(10), 150, TransactionStatus.COMPLETED));
        data.addTransaction(transaction(today, 999, TransactionStatus.PENDING));

        assertEquals(150, data.calculateNetProfit(30));
        assertEquals(550, data.calculateNetProfitAll());
    }

    @Test
    void addConditionSupportsCustomConditionsAndRejectsDuplicates() {
        FarmData data = new FarmData();
        data.addCondition("Mastitis");
        assertTrue(data.getHealthConditions().contains("Mastitis"));
        assertThrows(IllegalArgumentException.class, () -> data.addCondition("mastitis"));
        assertThrows(IllegalArgumentException.class, () -> data.addCondition("No Issue"));
        assertThrows(IllegalArgumentException.class, () -> data.addCondition("   "));
    }


    @Test
    void reportedAnimalHealthIssueAppearsInHealthCasesUntilClearedOrTreated() {
        FarmData data = new FarmData();
        Animal cow = animal("0077", null, 500, 600);
        data.getAnimals().add(cow);
        InventoryItem med = new InventoryItem("Meloxicam", ItemCategory.MEDICATION, UnitType.ML, 100, 10);
        data.getInventory().add(med);

        // Initially healthy -> no cases
        assertTrue(data.getHealthCases(LocalDate.now().minusDays(30)).isEmpty());

        // Reported from Rations -> appears in Veterinary health cases without a logged treatment yet
        cow.setActiveHealthIssue("Fever");
        var reported = data.getHealthCases(LocalDate.now().minusDays(30));
        assertEquals(1, reported.size());
        assertEquals("0077", reported.get(0).getAnimal().getTagId());
        assertEquals("Fever", reported.get(0).getDiagnosis());
        assertFalse(reported.get(0).isExecuted());

        // Logging a treatment for the same diagnosis replaces the pending row without duplicating it
        Treatment treatment = new Treatment(cow, "Fever", HealthStatus.ILLNESS, med, 20, false, LocalDate.now());
        data.logTreatment(treatment);
        var afterTreatment = data.getHealthCases(LocalDate.now().minusDays(30));
        assertEquals(1, afterTreatment.size());
        assertTrue(afterTreatment.get(0).isExecuted());
        assertSame(med, afterTreatment.get(0).getAssignedMed());

        // Logging a Healthy check clears the animal's active health issue
        Treatment recovery = new Treatment(cow, "Fever", HealthStatus.HEALTHY, null, 0, false, LocalDate.now());
        data.logTreatment(recovery);
        assertEquals(DiagnosisType.NO_ISSUE.toString(), cow.getActiveHealthIssue());
    }

    private static void setField(Object target, String name, Object value) throws Exception {
        var field = target.getClass().getSuperclass().getDeclaredField(name);
        field.setAccessible(true);
        field.set(target, value);
    }

    private static Object getField(Object target, String name) throws Exception {
        var field = target.getClass().getSuperclass().getDeclaredField(name);
        field.setAccessible(true);
        return field.get(target);
    }

    private static Transaction transaction(LocalDate date, double amount, TransactionStatus status) {
        return new Transaction(date, TxCategory.MILK_SOLD, "Test", TransactionType.REVENUE, amount, status);
    }

    private static Animal animal(String tag, Zone zone, double weight, double targetWeight) {
        return new Animal(tag, Species.CATTLE, "Test", Sex.FEMALE, LocalDate.of(2020, 1, 1),
                weight, targetWeight, Purpose.MEAT, zone);
    }
}
