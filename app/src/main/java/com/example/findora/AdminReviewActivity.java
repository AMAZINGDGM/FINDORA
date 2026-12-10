
package com.example.findora;

import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class AdminReviewActivity extends AppCompatActivity {

    // =====================================
    // COLORS
    // =====================================

    private final int NAVY = Color.rgb(20, 32, 57);
    private final int GOLD = Color.rgb(198, 164, 90);
    private final int BACKGROUND = Color.rgb(244, 245, 248);
    private final int GRAY = Color.rgb(110, 110, 110);
    private final int RED = Color.rgb(190, 55, 55);
    private final int GREEN = Color.rgb(35, 135, 85);

    // =====================================
    // FIREBASE
    // =====================================

    private FirebaseFirestore firestore;
    private FirebaseAuth firebaseAuth;

    private String adminUid;

    // =====================================
    // UI
    // =====================================

    private LinearLayout reportList;
    private TextView statusText;
    private Button refreshButton;

    private boolean isAdminVerified = false;

    // =====================================
    // ON CREATE
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        firestore = FirebaseFirestore.getInstance();
        firebaseAuth = FirebaseAuth.getInstance();

        buildScreen();
        verifyAdminAccess();
    }

    // =====================================
    // BUILD SCREEN
    // =====================================

    private void buildScreen() {

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);

        root.setPadding(
                dp(20),
                dp(24),
                dp(20),
                dp(24)
        );

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, insets) -> {
            int bottomInset = insets.getSystemWindowInsetBottom();
            int targetBottomPadding = Math.max(dp(24), bottomInset + dp(12));
            v.setPadding(dp(20), dp(24), dp(20), targetBottomPadding);
            return insets;
        });

        // TITLE

        TextView title = createText(
                "Review Reports",
                26,
                NAVY,
                true
        );

        root.addView(title);

        // SUBTITLE

        TextView subtitle = createText(
                "Review and verify student lost and found submissions.",
                14,
                GRAY,
                false
        );

        LinearLayout.LayoutParams subtitleParams =
                new LinearLayout.LayoutParams(-1, -2);

        subtitleParams.topMargin = dp(6);

        root.addView(subtitle, subtitleParams);

        // REFRESH BUTTON

        refreshButton = createButton(
                "Refresh Reports",
                NAVY
        );

        LinearLayout.LayoutParams refreshParams =
                new LinearLayout.LayoutParams(-1, dp(50));

        refreshParams.topMargin = dp(20);

        root.addView(refreshButton, refreshParams);

        refreshButton.setOnClickListener(v -> {

            if (isAdminVerified) {
                loadPendingReports();
            }
        });

        // STATUS

        statusText = createText(
                "Checking admin access...",
                14,
                GRAY,
                false
        );

        LinearLayout.LayoutParams statusParams =
                new LinearLayout.LayoutParams(-1, -2);

        statusParams.topMargin = dp(18);

        root.addView(statusText, statusParams);

        // REPORT LIST

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(false);

        reportList = new LinearLayout(this);
        reportList.setOrientation(LinearLayout.VERTICAL);

        reportList.setPadding(
                0,
                dp(15),
                0,
                dp(20)
        );

        scrollView.addView(reportList);

        root.addView(
                scrollView,
                new LinearLayout.LayoutParams(
                        -1,
                        0,
                        1
                )
        );

        // BACK BUTTON

        Button backButton = createButton(
                "Back",
                GOLD
        );

        LinearLayout.LayoutParams backParams =
                new LinearLayout.LayoutParams(-1, dp(48));

        backParams.bottomMargin = dp(8);

        root.addView(backButton, backParams);

        backButton.setOnClickListener(v -> finish());

        setContentView(root);
    }

    // =====================================
    // VERIFY ADMIN ACCESS
    // =====================================

    private void verifyAdminAccess() {

        FirebaseUser user = firebaseAuth.getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    this,
                    "Please login first.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        adminUid = user.getUid();

        firestore.collection("users")
                .document(adminUid)
                .get()
                .addOnSuccessListener(document -> {

                    if (!document.exists()) {
                        denyAccess();
                        return;
                    }

                    String role = document.getString("role");

                    if (role == null ||
                            !role.trim().equalsIgnoreCase("admin")) {

                        denyAccess();
                        return;
                    }

                    isAdminVerified = true;

                    statusText.setText("Admin access verified.");

                    loadPendingReports();
                })
                .addOnFailureListener(exception -> {

                    statusText.setText(
                            "Unable to verify admin account: "
                                    + getErrorMessage(exception)
                    );

                    refreshButton.setEnabled(false);
                });
    }

    // =====================================
    // DENY ACCESS
    // =====================================

    private void denyAccess() {

        Toast.makeText(
                this,
                "Admin access only.",
                Toast.LENGTH_LONG
        ).show();

        finish();
    }

    // =====================================
    // CHECK PENDING STATUS
    // =====================================

    private boolean isPendingStatus(String status) {

        if (status == null) {
            return false;
        }

        String normalized = status.trim()
                .toUpperCase(Locale.US)
                .replace(" ", "_")
                .replace("-", "_");

        return normalized.equals("PENDING_REVIEW")
                || normalized.equals("PENDING");
    }

    // =====================================
    // DISPLAY STATUS
    // =====================================

    private String displayStatus(String status) {

        if (status == null) {
            return "Unknown";
        }

        String normalized = status.trim()
                .toUpperCase(Locale.US);

        if (isPendingStatus(status)) {
            return "Pending Review";
        }

        if (normalized.equals("PUBLISHED")) {
            return "Published";
        }

        if (normalized.equals("REJECTED")) {
            return "Rejected";
        }

        return status;
    }

    // =====================================
    // LOAD PENDING REPORTS
    // =====================================

    private void loadPendingReports() {

        if (!isAdminVerified) {
            return;
        }

        refreshButton.setEnabled(false);
        refreshButton.setText("Loading...");

        statusText.setText("Loading reports...");

        reportList.removeAllViews();

        // Retrieve all reports first.
        // Filter pending statuses locally to support
        // both new and legacy report documents.

        firestore.collection("reports")
                .get()
                .addOnSuccessListener(snapshot -> {

                    refreshButton.setEnabled(true);
                    refreshButton.setText("Refresh Reports");

                    reportList.removeAllViews();

                    List<DocumentSnapshot> pendingReports =
                            new ArrayList<>();

                    for (DocumentSnapshot document :
                            snapshot.getDocuments()) {

                        String status =
                                document.getString("status");

                        if (isPendingStatus(status)) {
                            pendingReports.add(document);
                        }
                    }

                    // EMPTY STATE

                    if (pendingReports.isEmpty()) {

                        statusText.setText(
                                "No pending reports. Total reports checked: "
                                        + snapshot.size()
                        );

                        addTextToList(
                                "No reports with Pending Review status were found.",
                                15,
                                GRAY,
                                false
                        );

                        return;
                    }

                    // REPORT COUNT

                    statusText.setText(
                            pendingReports.size()
                                    + " report(s) awaiting review"
                    );

                    // DISPLAY REPORTS

                    for (DocumentSnapshot document : pendingReports) {
                        addReportCard(document);
                    }
                })
                .addOnFailureListener(exception -> {

                    refreshButton.setEnabled(true);
                    refreshButton.setText("Refresh Reports");

                    statusText.setText(
                            "Failed to load reports: "
                                    + getErrorMessage(exception)
                    );

                    Toast.makeText(
                            this,
                            "Unable to load reports.",
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // =====================================
    // REPORT CARD
    // =====================================

    private void addReportCard(DocumentSnapshot document) {

        LinearLayout card = new LinearLayout(this);

        card.setOrientation(LinearLayout.VERTICAL);

        card.setPadding(
                dp(18),
                dp(18),
                dp(18),
                dp(18)
        );

        card.setBackground(
                roundBackground(Color.WHITE, 16)
        );

        card.setElevation(dp(2));

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.bottomMargin = dp(16);

        reportList.addView(card, cardParams);

        // ITEM NAME

        TextView itemTitle = createText(
                getValue(document, "itemName"),
                19,
                NAVY,
                true
        );

        card.addView(itemTitle);

        // REPORT TYPE

        TextView typeText = createText(
                "Report Type: "
                        + getValue(document, "reportType"),
                13,
                GOLD,
                true
        );

        LinearLayout.LayoutParams typeParams =
                new LinearLayout.LayoutParams(-1, -2);

        typeParams.topMargin = dp(7);

        card.addView(typeText, typeParams);

        // REPORT DETAILS

        addCardDetail(
                card,
                "Category",
                getValue(document, "category")
        );

        addCardDetail(
                card,
                "Description",
                getValue(document, "description")
        );

        addCardDetail(
                card,
                "Location",
                getValue(document, "location")
        );

        addCardDetail(
                card,
                "Incident Date",
                getValue(document, "incidentDate")
        );

        addCardDetail(
                card,
                "Reporter",
                getValue(document, "reporterName")
        );

        addCardDetail(
                card,
                "Reporter Email",
                getValue(document, "reporterEmail")
        );

        addCardDetail(
                card,
                "Current Status",
                displayStatus(getValue(document, "status"))
        );

        // DIVIDER

        View divider = new View(this);

        divider.setBackgroundColor(
                Color.rgb(225, 225, 225)
        );

        LinearLayout.LayoutParams dividerParams =
                new LinearLayout.LayoutParams(-1, dp(1));

        dividerParams.topMargin = dp(15);
        dividerParams.bottomMargin = dp(15);

        card.addView(divider, dividerParams);

        // ACTION BUTTONS

        LinearLayout actions = new LinearLayout(this);
        actions.setOrientation(LinearLayout.HORIZONTAL);

        Button approveButton = createButton(
                "Approve",
                GREEN
        );

        Button rejectButton = createButton(
                "Reject",
                RED
        );

        LinearLayout.LayoutParams approveParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1
                );

        approveParams.rightMargin = dp(6);

        actions.addView(approveButton, approveParams);

        LinearLayout.LayoutParams rejectParams =
                new LinearLayout.LayoutParams(
                        0,
                        dp(48),
                        1
                );

        rejectParams.leftMargin = dp(6);

        actions.addView(rejectButton, rejectParams);

        card.addView(actions);

        // APPROVE

        approveButton.setOnClickListener(v -> {

            updateReportStatus(
                    document.getId(),
                    "PUBLISHED",
                    approveButton,
                    rejectButton
            );
        });

        // REJECT

        rejectButton.setOnClickListener(v -> {

            updateReportStatus(
                    document.getId(),
                    "REJECTED",
                    approveButton,
                    rejectButton
            );
        });
    }

    // =====================================
    // UPDATE REPORT STATUS
    // =====================================

    private void updateReportStatus(
            String reportId,
            String newStatus,
            Button approveButton,
            Button rejectButton
    ) {

        if (!isAdminVerified) {
            return;
        }

        if (reportId == null || reportId.trim().isEmpty()) {
            return;
        }

        approveButton.setEnabled(false);
        rejectButton.setEnabled(false);

        approveButton.setText("Please wait...");
        rejectButton.setText("Please wait...");

        Map<String, Object> updates = new HashMap<>();

        updates.put("status", newStatus);

        updates.put("reviewedBy", adminUid);

        updates.put(
                "reviewedAt",
                FieldValue.serverTimestamp()
        );

        updates.put(
                "updatedAt",
                FieldValue.serverTimestamp()
        );

        firestore.collection("reports")
                .document(reportId)
                .update(updates)
                .addOnSuccessListener(unused -> {

                    String message;

                    if (newStatus.equals("PUBLISHED")) {
                        message = "Report approved and published!";
                    } else {
                        message = "Report rejected successfully.";
                    }

                    Toast.makeText(
                            this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();

                    loadPendingReports();
                })
                .addOnFailureListener(exception -> {

                    approveButton.setEnabled(true);
                    rejectButton.setEnabled(true);

                    approveButton.setText("Approve");
                    rejectButton.setText("Reject");

                    Toast.makeText(
                            this,
                            "Update failed: "
                                    + getErrorMessage(exception),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // =====================================
    // CARD DETAIL
    // =====================================

    private void addCardDetail(
            LinearLayout card,
            String label,
            String value
    ) {

        TextView detail = createText(
                label + ": " + value,
                13,
                GRAY,
                false
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.topMargin = dp(9);

        card.addView(detail, params);
    }

    // =====================================
    // EMPTY STATE
    // =====================================

    private void addTextToList(
            String text,
            int size,
            int color,
            boolean bold
    ) {

        reportList.addView(
                createText(text, size, color, bold)
        );
    }

    // =====================================
    // FIRESTORE VALUE HELPER
    // =====================================

    private String getValue(
            DocumentSnapshot document,
            String field
    ) {

        Object value = document.get(field);

        if (value == null) {
            return "-";
        }

        String result = String.valueOf(value);

        return result.trim().isEmpty()
                ? "-"
                : result;
    }

    // =====================================
    // ERROR HELPER
    // =====================================

    private String getErrorMessage(Exception exception) {

        String message = exception.getLocalizedMessage();

        if (message == null || message.trim().isEmpty()) {
            return "An unexpected error occurred.";
        }

        return message;
    }

    // =====================================
    // TEXT VIEW HELPER
    // =====================================

    private TextView createText(
            String text,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = new TextView(this);

        view.setText(text);
        view.setTextSize(size);
        view.setTextColor(color);

        if (bold) {
            view.setTypeface(null, Typeface.BOLD);
        }

        return view;
    }

    // =====================================
    // BUTTON HELPER
    // =====================================

    private Button createButton(
            String text,
            int color
    ) {

        Button button = new Button(this);

        button.setText(text);
        button.setTextSize(13);

        button.setTextColor(
                color == GOLD ? NAVY : Color.WHITE
        );

        button.setTypeface(null, Typeface.BOLD);
        button.setAllCaps(false);

        button.setBackground(
                roundBackground(color, 12)
        );

        return button;
    }

    // =====================================
    // BACKGROUND HELPER
    // =====================================

    private GradientDrawable roundBackground(
            int color,
            int radius
    ) {

        GradientDrawable background =
                new GradientDrawable();

        background.setColor(color);
        background.setCornerRadius(dp(radius));

        return background;
    }

    // =====================================
    // DP CONVERTER
    // =====================================

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics().density
        );
    }
}
