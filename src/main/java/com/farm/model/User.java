package com.farm.model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;

public abstract class User {
    private String userId;
    private String fullName;
    private String username;
    private String passwordHash;
    private String salt;
    private Role role;

    public User(String userId, String fullName, String username, String rawPassword, Role role) {
        this.userId = userId;
        this.fullName = fullName;
        this.username = username;
        this.role = role;
        setPassword(rawPassword);
    }

    public void setPassword(String pw) {
        this.salt = generateSalt();
        this.passwordHash = hashPassword(pw, this.salt);
    }

    public boolean checkPassword(String pw) {
        if (pw == null || this.salt == null || this.passwordHash == null) {
            return false;
        }
        String candidateHash = hashPassword(pw, this.salt);
        return this.passwordHash.equals(candidateHash);
    }

    private String generateSalt() {
        byte[] bytes = new byte[16];
        new SecureRandom().nextBytes(bytes);
        return Base64.getEncoder().encodeToString(bytes);
    }

    private String hashPassword(String password, String salt) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(salt.getBytes(StandardCharsets.UTF_8));
            byte[] hashed = md.digest(password.getBytes(StandardCharsets.UTF_8));
            return Base64.getEncoder().encodeToString(hashed);
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("SHA-256 algorithm not found", e);
        }
    }

    public abstract List<String> getAllowedScreens();

    public String getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public Role getRole() { return role; }

    @Override
    public String toString() {
        return userId + " - " + username + " (" + fullName + ")";
    }
}
