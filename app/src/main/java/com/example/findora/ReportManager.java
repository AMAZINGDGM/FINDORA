
package com.example.findora;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class ReportManager {

    private final FirebaseFirestore firestore;
    private final FirebaseAuth firebaseAuth;

    public ReportManager() {

        firestore = FirebaseFirestore.getInstance();
        firebaseAuth = FirebaseAuth.getInstance();
    }

    // =====================================
    // REPORT CALLBACK
    // =====================================

    public interface ReportCallback {

        void onSuccess(String documentId);

        void onFailure(String errorMessage);
    }

    // =====================================
    // OLD METHOD COMPATIBILITY
    // =====================================

    public void submitReport(
            String reportType,
            String itemName,
            String category,
            String description,
            String location,
            String incidentDate,
            String reporterName,
            ReportCallback callback
    ) {

        // Default condition: Unknown (0)

        submitReport(
                reportType,
                itemName,
                category,
                description,
                location,
                incidentDate,
                reporterName,
                0,
                callback
        );
    }

    // =====================================
    // SUBMIT REPORT WITH ITEM CONDITION
    // =====================================

    public void submitReport(
            String reportType,
            String itemName,
            String category,
            String description,
            String location,
            String incidentDate,
            String reporterName,
            int itemCondition,
            ReportCallback callback
    ) {

        if (callback == null) {
            return;
        }

        // CHECK AUTHENTICATION

        FirebaseUser user = firebaseAuth.getCurrentUser();

        if (user == null) {

            callback.onFailure(
                    "Please login before submitting a report."
            );

            return;
        }

        // VALIDATE REPORT TYPE

        if (reportType == null) {

            callback.onFailure(
                    "Report type is required."
            );

            return;
        }

        String type = reportType.trim()
                .toUpperCase(Locale.US);

        if (!type.equals("LOST")
                && !type.equals("FOUND")) {

            callback.onFailure(
                    "Invalid report type."
            );

            return;
        }

        // VALIDATE REQUIRED FIELDS

        if (isEmpty(itemName)
                || isEmpty(category)
                || isEmpty(description)
                || isEmpty(location)
                || isEmpty(incidentDate)) {

            callback.onFailure(
                    "Please complete all required fields."
            );

            return;
        }

        if (!incidentDate.trim().matches("\\d{4}-\\d{2}-\\d{2}")) {

            callback.onFailure(
                    "Use YYYY-MM-DD date format."
            );

            return;
        }

        // VALIDATE ITEM CONDITION

        if (itemCondition < 0 || itemCondition > 5) {

            callback.onFailure(
                    "Item condition must be between 0 and 5."
            );

            return;
        }

        // REPORTER INFORMATION

        String uid = user.getUid();

        String cleanReporterName =
                isEmpty(reporterName)
                        ? "Student"
                        : reporterName.trim();

        String reporterEmail = user.getEmail() == null
                ? ""
                : user.getEmail();

        // PREPARE FIRESTORE DOCUMENT

        Map<String, Object> report = new HashMap<>();

        // REPORT INFORMATION

        report.put("reportType", type);

        report.put("itemName", itemName.trim());

        report.put(
                "itemNameLowercase",
                itemName.trim().toLowerCase(Locale.ROOT)
        );

        report.put("category", category.trim());

        report.put("description", description.trim());

        report.put("location", location.trim());

        report.put("incidentDate", incidentDate.trim());

        // ITEM CONDITION INFORMATION

        report.put("itemCondition", itemCondition);

        report.put(
                "itemConditionLabel",
                getConditionLabel(itemCondition)
        );

        // REPORTER IDENTIFICATION

        report.put("createdBy", uid);

        report.put("reporterUid", uid);

        report.put("reporterName", cleanReporterName);

        report.put("reporterEmail", reporterEmail);

        // INITIAL REPORT STATUS

        report.put("status", "PENDING_REVIEW");

        // TIMESTAMPS

        report.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        report.put(
                "updatedAt",
                FieldValue.serverTimestamp()
        );

        // SAVE TO FIRESTORE

        firestore.collection("reports")
                .add(report)

                .addOnSuccessListener(documentReference -> {

                    callback.onSuccess(
                            documentReference.getId()
                    );
                })

                .addOnFailureListener(exception -> {

                    String errorMessage =
                            exception.getLocalizedMessage();

                    if (errorMessage == null
                            || errorMessage.trim().isEmpty()) {

                        errorMessage =
                                "Failed to submit report.";
                    }

                    callback.onFailure(errorMessage);
                });
    }

    // =====================================
    // ITEM CONDITION LABEL
    // =====================================

    private String getConditionLabel(int condition) {

        switch (condition) {

            case 0:
                return "Unknown";

            case 1:
                return "Poor";

            case 2:
                return "Fair";

            case 3:
                return "Good";

            case 4:
                return "Very Good";

            case 5:
                return "Excellent";

            default:
                return "Unknown";
        }
    }

    // =====================================
    // VALIDATION HELPER
    // =====================================

    private boolean isEmpty(String value) {

        return value == null || value.trim().isEmpty();
    }
}
