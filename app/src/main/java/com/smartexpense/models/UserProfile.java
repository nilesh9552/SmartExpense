package com.smartexpense.models;

import java.io.Serializable;

/**
 * Model representing a registered user's profile stored in Cloud Firestore at `users/{uid}`.
 */
public class UserProfile implements Serializable {

    public static final String ROLE_USER = "user";
    public static final String ROLE_ADMIN = "admin";

    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_DISABLED = "disabled";

    public static final String[] OCCUPATIONS = new String[]{
            "Salaried / Job",
            "Business",
            "Student",
            "Self Employed",
            "Other"
    };

    private String uid;
    private String fullName;
    private String email;
    private String mobileNumber;
    private double monthlyIncome;
    private double monthlyBudget;
    private String occupation;
    private String role;
    private String accountStatus;
    private long createdAt;
    private long updatedAt;
    private long lastActiveAt;

    public UserProfile() {
        this.role = ROLE_USER;
        this.accountStatus = STATUS_ACTIVE;
    }

    public UserProfile(String uid, String fullName, String email, String mobileNumber,
                       double monthlyIncome, double monthlyBudget, String occupation) {
        this.uid = uid;
        this.fullName = fullName;
        this.email = email;
        this.mobileNumber = mobileNumber != null ? mobileNumber : "";
        this.monthlyIncome = monthlyIncome;
        this.monthlyBudget = monthlyBudget;
        this.occupation = occupation;
        this.role = ROLE_USER;
        this.accountStatus = STATUS_ACTIVE;
        long now = System.currentTimeMillis();
        this.createdAt = now;
        this.updatedAt = now;
        this.lastActiveAt = now;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getMobileNumber() {
        return mobileNumber;
    }

    public void setMobileNumber(String mobileNumber) {
        this.mobileNumber = mobileNumber;
    }

    public double getMonthlyIncome() {
        return monthlyIncome;
    }

    public void setMonthlyIncome(double monthlyIncome) {
        this.monthlyIncome = monthlyIncome;
    }

    public double getMonthlyBudget() {
        return monthlyBudget;
    }

    public void setMonthlyBudget(double monthlyBudget) {
        this.monthlyBudget = monthlyBudget;
    }

    public String getOccupation() {
        return occupation;
    }

    public void setOccupation(String occupation) {
        this.occupation = occupation;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getAccountStatus() {
        return accountStatus != null && !accountStatus.isEmpty() ? accountStatus : STATUS_ACTIVE;
    }

    public void setAccountStatus(String accountStatus) {
        this.accountStatus = accountStatus;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(long createdAt) {
        this.createdAt = createdAt;
    }

    public long getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(long updatedAt) {
        this.updatedAt = updatedAt;
    }

    public long getLastActiveAt() {
        return lastActiveAt;
    }

    public void setLastActiveAt(long lastActiveAt) {
        this.lastActiveAt = lastActiveAt;
    }

    public boolean isDisabled() {
        return STATUS_DISABLED.equalsIgnoreCase(getAccountStatus());
    }

    public boolean isRecentlyActive(long nowMillis) {
        if (isDisabled()) return false;
        long thirtyDaysMs = 30L * 24L * 60L * 60L * 1000L;
        long ref = lastActiveAt > 0 ? lastActiveAt : updatedAt;
        return ref > 0 && (nowMillis - ref) <= thirtyDaysMs;
    }
}
