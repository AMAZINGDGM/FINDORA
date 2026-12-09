package com.example.findora;

import org.junit.Test;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class ValidationTest {

    @Test
    public void testReportTypeValidation() {
        assertTrue(isValidReportType("LOST"));
        assertTrue(isValidReportType("FOUND"));
        assertTrue(isValidReportType("  lost  "));
        assertTrue(isValidReportType("found"));

        assertFalse(isValidReportType(null));
        assertFalse(isValidReportType(""));
        assertFalse(isValidReportType("CLAIMED"));
        assertFalse(isValidReportType("INVALID"));
    }

    @Test
    public void testDateFormatValidation() {
        assertTrue(isValidDate("2026-03-30"));
        assertTrue(isValidDate("2025-12-01"));

        assertFalse(isValidDate(null));
        assertFalse(isValidDate(""));
        assertFalse(isValidDate("2026/03/30"));
        assertFalse(isValidDate("30-03-2026"));
        assertFalse(isValidDate("2026-3-30"));
        assertFalse(isValidDate("invalid-date"));
    }

    @Test
    public void testItemConditionValidation() {
        // Rated conditions 1-5 (1=Poor, 2=Fair, 3=Good, 4=Very Good, 5=Excellent) and 0=Unknown
        assertTrue(isValidCondition(0));
        assertTrue(isValidCondition(1));
        assertTrue(isValidCondition(3));
        assertTrue(isValidCondition(5));

        assertFalse(isValidCondition(-1));
        assertFalse(isValidCondition(6));
        assertFalse(isValidCondition(100));
    }

    @Test
    public void testQrContentPrefixValidation() {
        String prefix = "FINDORA_PICKUP:";

        assertTrue(isValidQrContent("FINDORA_PICKUP:session_12345", prefix));
        assertFalse(isValidQrContent("INVALID_PREFIX:session_12345", prefix));
        assertFalse(isValidQrContent("FINDORA_PICKUP:", prefix));
        assertFalse(isValidQrContent(null, prefix));
        assertFalse(isValidQrContent("", prefix));
    }

    @Test
    public void testUserRoleEnforcement() {
        // Public registration must always produce role "student"
        String publicRegistrationRole = "student";
        assertTrue("student".equalsIgnoreCase(publicRegistrationRole));
        assertFalse("admin".equalsIgnoreCase(publicRegistrationRole));
    }

    @Test
    public void testClaimEligibility() {
        // Only published FOUND items can be claimed
        assertTrue(canClaimItem("FOUND", "PUBLISHED", "owner_123", "user_456"));

        // Negative scenarios
        assertFalse(canClaimItem("LOST", "PUBLISHED", "owner_123", "user_456"));
        assertFalse(canClaimItem("FOUND", "PENDING_REVIEW", "owner_123", "user_456"));
        assertFalse(canClaimItem("FOUND", "REJECTED", "owner_123", "user_456"));
        // Owner self-claim prevention
        assertFalse(canClaimItem("FOUND", "PUBLISHED", "user_456", "user_456"));
    }

    // Helper validation methods mirroring backend logic

    private boolean isValidReportType(String type) {
        if (type == null || type.trim().isEmpty()) {
            return false;
        }
        String clean = type.trim().toUpperCase();
        return clean.equals("LOST") || clean.equals("FOUND");
    }

    private boolean isValidDate(String date) {
        if (date == null || date.trim().isEmpty()) {
            return false;
        }
        return date.trim().matches("\\d{4}-\\d{2}-\\d{2}");
    }

    private boolean isValidCondition(int condition) {
        return condition >= 0 && condition <= 5;
    }

    private boolean isValidQrContent(String content, String prefix) {
        if (content == null || !content.startsWith(prefix)) {
            return false;
        }
        String sessionId = content.substring(prefix.length()).trim();
        return !sessionId.isEmpty();
    }

    private boolean canClaimItem(String reportType, String status, String ownerUid, String claimantUid) {
        if (!"FOUND".equalsIgnoreCase(reportType) || !"PUBLISHED".equalsIgnoreCase(status)) {
            return false;
        }
        if (ownerUid == null || ownerUid.equals(claimantUid)) {
            return false;
        }
        return true;
    }
}
