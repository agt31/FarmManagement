package com.farm.model;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class FarmData {
    private List<Animal> animals = new ArrayList<>();
    private List<Zone> zones = new ArrayList<>();
    private List<InventoryItem> inventory = new ArrayList<>();
    private List<Treatment> treatments = new ArrayList<>();
    private List<Protocol> protocols = new ArrayList<>();
    private List<Transaction> transactions = new ArrayList<>();
    private List<User> users = new ArrayList<>();
    private List<Duty> duties = new ArrayList<>();
    private List<Task> tasks = new ArrayList<>();
    private List<Alert> alerts = new ArrayList<>();

    private int taskCounter = 1;
    private int alertCounter = 1;
    private int userCounter = 1;

    private transient AutomationEngine engine;

    public FarmData() {
        this.engine = new AutomationEngine(this);
    }

    public void rebuildReferences() {
        if (animals == null) animals = new ArrayList<>();
        if (zones == null) zones = new ArrayList<>();
        if (inventory == null) inventory = new ArrayList<>();
        if (treatments == null) treatments = new ArrayList<>();
        if (protocols == null) protocols = new ArrayList<>();
        if (transactions == null) transactions = new ArrayList<>();
        if (users == null) users = new ArrayList<>();
        if (duties == null) duties = new ArrayList<>();
        if (tasks == null) tasks = new ArrayList<>();
        if (alerts == null) alerts = new ArrayList<>();

        if (this.engine == null) {
            this.engine = new AutomationEngine(this);
        } else {
            this.engine.setFarmData(this);
        }

        for (Zone z : zones) {
            z.getAnimals().clear();
        }
        for (Animal a : animals) {
            if (a.getCurrentZoneName() != null) {
                Zone z = findZoneByName(a.getCurrentZoneName());
                if (z != null) {
                    z.addAnimal(a);
                }
            }
        }
    }

    public void logTreatment(Treatment t) {
        if (t == null) return;
        t.executeTreatment();
        treatments.add(t);
        if (t.getAssignedMed() != null) {
            getEngine().onStockChanged(t.getAssignedMed());
        }
        getEngine().onTreatmentLogged(t);
    }

    public void adjustInventory(InventoryItem i, double qty, boolean isAdd) {
        if (i == null) return;
        i.adjustStock(qty, isAdd);
        getEngine().onStockChanged(i);
    }

    public void addTransaction(Transaction tx) {
        if (tx != null) {
            transactions.add(tx);
        }
    }

    public List<Task> getTasksFor(User u) {
        if (u == null) return new ArrayList<>();
        if (u.getRole() == Role.ADMIN) {
            return new ArrayList<>(tasks);
        }
        return tasks.stream()
                .filter(t -> t.getAssignedTo() != null
                        && t.getAssignedTo().getUserId().equals(u.getUserId()))
                .collect(Collectors.toList());
    }

    public List<InventoryItem> getLowStockItems() {
        return inventory.stream()
                .filter(InventoryItem::isBelowThreshold)
                .collect(Collectors.toList());
    }

    public double calculateNetProfit(int days) {
        LocalDate cutoff = LocalDate.now().minusDays(days);
        return transactions.stream()
                .filter(tx -> !tx.getDate().isBefore(cutoff))
                .mapToDouble(Transaction::getSignedAmount)
                .sum();
    }

    public User authenticate(String username, String password) {
        if (username == null || password == null) return null;
        for (User u : users) {
            if (u.getUsername().equalsIgnoreCase(username.trim()) && u.checkPassword(password)) {
                return u;
            }
        }
        return null;
    }

    public User findUserByUsername(String username) {
        if (username == null) return null;
        return users.stream()
                .filter(u -> u.getUsername().equalsIgnoreCase(username.trim()))
                .findFirst()
                .orElse(null);
    }

    public User createUser(String fullName, String username, String password, Role role) {
        String id = String.format("%03d", userCounter++);
        User newUser = switch (role) {
            case ADMIN -> new Admin(id, fullName, username, password);
            case VETERINARIAN -> new Veterinarian(id, fullName, username, password);
            case CATTLE_HANDLER -> new CattleHandler(id, fullName, username, password);
            case COOP_WORKER -> new CoopWorker(id, fullName, username, password);
        };
        users.add(newUser);
        return newUser;
    }

    public boolean deleteUser(User user) {
        if (user == null || user.getRole() == Role.ADMIN) {
            return false;
        }
        duties.removeIf(d -> d.getAssignedUser() != null
                && d.getAssignedUser().getUserId().equals(user.getUserId()));
        return users.remove(user);
    }

    public User getFirstAdmin() {
        return users.stream()
                .filter(u -> u.getRole() == Role.ADMIN)
                .findFirst()
                .orElse(null);
    }

    public Zone findZoneByName(String name) {
        return zones.stream()
                .filter(z -> z.getName().equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
    }

    public Zone findQuarantineZone(Species species) {
        return zones.stream()
                .filter(z -> z.isQuarantine() && z.getAnimalType() == species)
                .findFirst()
                .orElseGet(() -> zones.stream().filter(Zone::isQuarantine).findFirst().orElse(null));
    }

    public Animal findAnimalByTag(String tagId) {
        return animals.stream()
                .filter(a -> a.getTagId().equalsIgnoreCase(tagId))
                .findFirst()
                .orElse(null);
    }

    public int nextTaskId() { return taskCounter++; }
    public int nextAlertId() { return alertCounter++; }

    public AutomationEngine getEngine() {
        if (engine == null) engine = new AutomationEngine(this);
        return engine;
    }

    public List<Animal> getAnimals() { return animals; }
    public List<Zone> getZones() { return zones; }
    public List<InventoryItem> getInventory() { return inventory; }
    public List<Treatment> getTreatments() { return treatments; }
    public List<Protocol> getProtocols() { return protocols; }
    public List<Transaction> getTransactions() { return transactions; }
    public List<User> getUsers() { return users; }
    public List<Duty> getDuties() { return duties; }
    public List<Task> getTasks() { return tasks; }
    public List<Alert> getAlerts() { return alerts; }
}
