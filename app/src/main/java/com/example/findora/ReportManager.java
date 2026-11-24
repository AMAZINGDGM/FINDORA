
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
    // SUBMIT LOST / FOUND REPORT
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

        if (callback == null) {
            return;
        }

        // =====================================
        // CHECK AUTHENTICATION
        // =====================================

        FirebaseUser user = firebaseAuth.getCurrentUser();

        if (user == null) {

            callback.onFailure(
                    "Please login before submitting a report."
            );

            return;
        }

        // =====================================
        // VALIDATE REPORT TYPE
        // =====================================

        if (reportType == null) {

            callback.onFailure(
                    "Report type is required."
            );

            return;
        }

        String type = reportType.trim()
                .toUpperCase(Locale.US);

        if (!type.equals("LOST") && !type.equals("FOUND")) {

            callback.onFailure(
                    "Invalid report type."
            );

            return;
        }

        // =====================================
        // VALIDATE REQUIRED FIELDS
        // =====================================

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

        // =====================================
        // REPORTER INFORMATION
        // =====================================

        String uid = user.getUid();

        String cleanReporterName =
                isEmpty(reporterName)
                        ? "Student"
                        : reporterName.trim();

        String reporterEmail = user.getEmail() == null
                ? ""
                : user.getEmail();

        // =====================================
        // PREPARE FIRESTORE DOCUMENT
        // =====================================

        Map<String, Object> report = new HashMap<>();

        // Report information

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

        // =====================================
        // REPORTER IDENTIFICATION
        // =====================================

        report.put("createdBy", uid);

        report.put("reporterUid", uid);

        report.put("reporterName", cleanReporterName);

        report.put("reporterEmail", reporterEmail);

        // =====================================
        // INITIAL REPORT STATUS
        // =====================================

        // Must match Firestore Security Rules.

        report.put("status", "PENDING_REVIEW");

        // =====================================
        // TIMESTAMPS
        // =====================================

        report.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        report.put(
                "updatedAt",
                FieldValue.serverTimestamp()
        );

        // =====================================
        // SAVE TO FIRESTORE
        // =====================================

        firestore.collection("reports")
                .add(report)

                .addOnSuccessListener(documentReference -> {

                    String documentId = documentReference.getId();

                    callback.onSuccess(documentId);
                })

                .addOnFailureListener(exception -> {

                    String errorMessage =
                            exception.getLocalizedMessage();

                    if (errorMessage == null
                            || errorMessage.trim().isEmpty()) {

                        errorMessage = "Failed to submit report.";
                    }

                    callback.onFailure(errorMessage);
                });
    }

    // =====================================
    // VALIDATION HELPER
    // =====================================

    private boolean isEmpty(String value) {

        return value == null || value.trim().isEmpty();
    }
}
