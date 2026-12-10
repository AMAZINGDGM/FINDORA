package com.example.findora;

import com.google.firebase.firestore.DocumentSnapshot;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

public class ItemMatcher {

    public static class MatchResult {
        public final DocumentSnapshot report;
        public final int scorePercent;
        public final List<String> matchedReasons;

        public MatchResult(DocumentSnapshot report, int scorePercent, List<String> matchedReasons) {
            this.report = report;
            this.scorePercent = scorePercent;
            this.matchedReasons = matchedReasons;
        }
    }

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList(
            "the", "a", "an", "and", "or", "in", "on", "at", "to", "for",
            "of", "with", "my", "is", "it", "was", "found", "lost", "item"
    ));

    /**
     * Find matching opposite-type reports (LOST <-> FOUND) above the user's sensitivity threshold.
     */
    public static List<MatchResult> findMatches(
            DocumentSnapshot targetReport,
            List<DocumentSnapshot> candidateReports,
            int minThresholdPercent
    ) {
        List<MatchResult> results = new ArrayList<>();
        if (targetReport == null || candidateReports == null) {
            return results;
        }

        String targetType = getSafeString(targetReport, "reportType").toUpperCase(Locale.US);
        String expectedOppositeType = "LOST".equals(targetType) ? "FOUND" : "LOST";
        String targetId = targetReport.getId();

        int effectiveThreshold = Math.max(20, Math.min(90, minThresholdPercent));

        for (DocumentSnapshot candidate : candidateReports) {
            if (candidate == null || candidate.getId().equals(targetId)) {
                continue;
            }

            String candidateType = getSafeString(candidate, "reportType").toUpperCase(Locale.US);
            String candidateStatus = getSafeString(candidate, "status").toUpperCase(Locale.US);

            if (!expectedOppositeType.equals(candidateType) || !"PUBLISHED".equals(candidateStatus)) {
                continue;
            }

            MatchResult match = evaluatePair(targetReport, candidate);
            if (match.scorePercent >= effectiveThreshold) {
                results.add(match);
            }
        }

        Collections.sort(results, (a, b) -> Integer.compare(b.scorePercent, a.scorePercent));
        return results;
    }

    /**
     * Calculate weighted similarity score (0 - 100) between two reports.
     */
    public static MatchResult evaluatePair(DocumentSnapshot source, DocumentSnapshot candidate) {
        double totalScore = 0.0;
        List<String> reasons = new ArrayList<>();

        // 1. Category Similarity (Weight: 30)
        String catA = getSafeString(source, "category").toLowerCase(Locale.ROOT);
        String catB = getSafeString(candidate, "category").toLowerCase(Locale.ROOT);
        if (!catA.isEmpty() && !catB.isEmpty()) {
            if (catA.equals(catB)) {
                totalScore += 30.0;
                reasons.add("Exact category match");
            } else if (catA.contains(catB) || catB.contains(catA) || calculateTokenJaccard(catA, catB) >= 0.5) {
                totalScore += 20.0;
                reasons.add("Related category");
            }
        }

        // 2. Item Name Similarity (Weight: 30)
        String nameA = getSafeString(source, "itemName").toLowerCase(Locale.ROOT);
        String nameB = getSafeString(candidate, "itemName").toLowerCase(Locale.ROOT);
        if (!nameA.isEmpty() && !nameB.isEmpty()) {
            if (nameA.equals(nameB)) {
                totalScore += 30.0;
                reasons.add("Exact item name");
            } else if (nameA.contains(nameB) || nameB.contains(nameA)) {
                totalScore += 24.0;
                reasons.add("Similar item name");
            } else {
                double nameJaccard = calculateTokenJaccard(nameA, nameB);
                if (nameJaccard > 0) {
                    totalScore += nameJaccard * 30.0;
                    reasons.add("Matching keywords in name");
                }
            }
        }

        // 3. Description & Color/Feature Keywords (Weight: 20)
        String descA = getSafeString(source, "description").toLowerCase(Locale.ROOT);
        String descB = getSafeString(candidate, "description").toLowerCase(Locale.ROOT);
        String combinedA = nameA + " " + descA;
        String combinedB = nameB + " " + descB;
        double detailJaccard = calculateTokenJaccard(combinedA, combinedB);
        if (detailJaccard > 0) {
            double detailPoints = Math.min(20.0, detailJaccard * 35.0);
            totalScore += detailPoints;
            if (detailPoints >= 8.0) {
                reasons.add("Shared visual/description details");
            }
        }

        // 4. Campus Location Proximity (Weight: 10)
        String locA = getSafeString(source, "location").toLowerCase(Locale.ROOT);
        String locB = getSafeString(candidate, "location").toLowerCase(Locale.ROOT);
        if (!locA.isEmpty() && !locB.isEmpty()) {
            if (locA.equals(locB) || locA.contains(locB) || locB.contains(locA)) {
                totalScore += 10.0;
                reasons.add("Same campus location");
            } else if (calculateTokenJaccard(locA, locB) > 0) {
                totalScore += 6.0;
                reasons.add("Nearby campus area");
            }
        }

        // 5. Incident Date Proximity & Condition (Weight: 10)
        String dateA = getSafeString(source, "incidentDate");
        String dateB = getSafeString(candidate, "incidentDate");
        long dayDiff = getDaysDifference(dateA, dateB);
        if (dayDiff >= 0) {
            if (dayDiff <= 1) {
                totalScore += 7.0;
                reasons.add("Reported within 24 hours");
            } else if (dayDiff <= 4) {
                totalScore += 5.0;
                reasons.add("Reported within same week");
            } else if (dayDiff <= 14) {
                totalScore += 2.0;
            }
        }

        int condA = getSafeInt(source, "itemCondition");
        int condB = getSafeInt(candidate, "itemCondition");
        if (condA > 0 && condB > 0 && Math.abs(condA - condB) <= 1) {
            totalScore += 3.0;
        }

        int finalScore = (int) Math.min(100, Math.round(totalScore));
        return new MatchResult(candidate, finalScore, reasons);
    }

    private static double calculateTokenJaccard(String textA, String textB) {
        Set<String> tokensA = tokenize(textA);
        Set<String> tokensB = tokenize(textB);
        if (tokensA.isEmpty() || tokensB.isEmpty()) {
            return 0.0;
        }

        Set<String> intersection = new HashSet<>(tokensA);
        intersection.retainAll(tokensB);

        Set<String> union = new HashSet<>(tokensA);
        union.addAll(tokensB);

        return (double) intersection.size() / (double) union.size();
    }

    private static Set<String> tokenize(String text) {
        Set<String> tokens = new HashSet<>();
        if (text == null) {
            return tokens;
        }
        String[] parts = text.replaceAll("[^a-z0-9\\s]", " ").split("\\s+");
        for (String part : parts) {
            if (part.length() >= 2 && !STOP_WORDS.contains(part)) {
                tokens.add(part);
            }
        }
        return tokens;
    }

    private static long getDaysDifference(String dateStrA, String dateStrB) {
        if (dateStrA.isEmpty() || dateStrB.isEmpty()) {
            return -1;
        }
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        sdf.setLenient(false);
        try {
            Date dA = sdf.parse(dateStrA);
            Date dB = sdf.parse(dateStrB);
            if (dA == null || dB == null) {
                return -1;
            }
            long diffMillis = Math.abs(dA.getTime() - dB.getTime());
            return TimeUnit.DAYS.convert(diffMillis, TimeUnit.MILLISECONDS);
        } catch (ParseException e) {
            return -1;
        }
    }

    private static String getSafeString(DocumentSnapshot doc, String field) {
        Object val = doc.get(field);
        return val == null ? "" : String.valueOf(val).trim();
    }

    private static int getSafeInt(DocumentSnapshot doc, String field) {
        Object val = doc.get(field);
        if (val instanceof Number) {
            return ((Number) val).intValue();
        }
        return 0;
    }
}