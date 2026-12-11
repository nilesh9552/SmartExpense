package com.smartexpense.models;

import java.util.ArrayList;
import java.util.List;

/**
 * Aggregated metrics displayed on the Admin Dashboard.
 */
public class AdminDashboardMetrics {
    public int totalRegisteredUsers;
    public int activeAccountUsers;
    public int recentlyActiveUsers30d;
    public int totalExpenseCount;
    public double totalExpenseAmount;
    public List<UserProfile> users = new ArrayList<>();
}
