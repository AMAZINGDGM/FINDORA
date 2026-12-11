
package com.example.findora;

import android.app.DatePickerDialog;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Calendar;
import java.util.Locale;

public class ReportActivity extends AppCompatActivity {

    public static final String EXTRA_REPORT_TYPE = "reportType";

    private EditText itemNameInput;
    private EditText categoryInput;
    private EditText descriptionInput;
    private EditText locationInput;
    private EditText incidentDateInput;

    private Spinner itemConditionSpinner;

    private Button submitReportButton;
    private Button cancelReportButton;

    private TextView reportTitle;

    private ReportManager reportManager;
    private FirebaseFirestore firestore;

    private String reportType;

    private final String[] conditionOptions = {
            "Unknown",
            "Poor",
            "Fair",
            "Good",
            "Very Good",
            "Excellent"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_report);

        reportManager = new ReportManager();
        firestore = FirebaseFirestore.getInstance();

        reportType = getIntent().getStringExtra(EXTRA_REPORT_TYPE);

        if (reportType == null) {
            finish();
            return;
        }

        reportType = reportType.trim().toUpperCase(Locale.US);

        if (!reportType.equals("LOST")
                && !reportType.equals("FOUND")) {

            Toast.makeText(
                    this,
                    "Invalid report type.",
                    Toast.LENGTH_SHORT
            ).show();

            finish();
            return;
        }

        initializeViews();
        setupConditionSpinner();
        setupScreen();
        setupClickListeners();
    }

    // =====================================
    // INITIALIZE VIEWS
    // =====================================

    private void initializeViews() {

        reportTitle = findViewById(R.id.reportTitle);

        itemNameInput = findViewById(R.id.itemNameInput);
        categoryInput = findViewById(R.id.categoryInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        locationInput = findViewById(R.id.locationInput);
        incidentDateInput = findViewById(R.id.incidentDateInput);

        itemConditionSpinner = findViewById(
                R.id.itemConditionSpinner
        );

        submitReportButton = findViewById(
                R.id.submitReportButton
        );

        cancelReportButton = findViewById(
                R.id.cancelReportButton
        );
    }

    // =====================================
    // SETUP ITEM CONDITION SPINNER
    // =====================================

    private void setupConditionSpinner() {

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                conditionOptions
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        itemConditionSpinner.setAdapter(adapter);

        // Default condition: Unknown (0)
        itemConditionSpinner.setSelection(0);
    }

    // =====================================
    // SETUP SCREEN
    // =====================================

    private void setupScreen() {

        if (reportType.equals("LOST")) {

            reportTitle.setText("Report Lost Item");

        } else {

            reportTitle.setText("Report Found Item");
        }
    }

    // =====================================
    // BUTTON LISTENERS
    // =====================================

    private void setupClickListeners() {

        incidentDateInput.setOnClickListener(
                v -> showDatePickerDialog()
        );

        submitReportButton.setOnClickListener(
                v -> submitReport()
        );

        cancelReportButton.setOnClickListener(
                v -> finish()
        );
    }

    // =====================================
    // DATE PICKER DIALOG
    // =====================================

    private void showDatePickerDialog() {

        Calendar calendar = Calendar.getInstance();

        String currentDate = incidentDateInput.getText().toString().trim();
        if (currentDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
            try {
                String[] parts = currentDate.split("-");
                int year = Integer.parseInt(parts[0]);
                int month = Integer.parseInt(parts[1]) - 1;
                int day = Integer.parseInt(parts[2]);
                calendar.set(year, month, day);
            } catch (Exception ignored) {
            }
        }

        int year = calendar.get(Calendar.YEAR);
        int month = calendar.get(Calendar.MONTH);
        int day = calendar.get(Calendar.DAY_OF_MONTH);

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                (view, selectedYear, selectedMonth, selectedDay) -> {
                    String formattedDate = String.format(
                            Locale.US,
                            "%04d-%02d-%02d",
                            selectedYear,
                            selectedMonth + 1,
                            selectedDay
                    );
                    incidentDateInput.setText(formattedDate);
                    incidentDateInput.setError(null);
                },
                year,
                month,
                day
        );

        datePickerDialog.show();
    }

    // =====================================
    // SUBMIT REPORT
    // =====================================

    private void submitReport() {

        String itemName = itemNameInput.getText()
                .toString().trim();

        String category = categoryInput.getText()
                .toString().trim();

        String description = descriptionInput.getText()
                .toString().trim();

        String location = locationInput.getText()
                .toString().trim();

        String incidentDate = incidentDateInput.getText()
                .toString().trim();

        // Get selected item condition.
        // Spinner positions correspond to values 0-5.

        int itemCondition =
                itemConditionSpinner.getSelectedItemPosition();

        // Validate item name

        if (itemName.isEmpty()) {

            itemNameInput.setError("Item name is required");
            itemNameInput.requestFocus();
            return;
        }

        // Validate category

        if (category.isEmpty()) {

            categoryInput.setError("Category is required");
            categoryInput.requestFocus();
            return;
        }

        // Validate description

        if (description.isEmpty()) {

            descriptionInput.setError("Description is required");
            descriptionInput.requestFocus();
            return;
        }

        // Validate location

        if (location.isEmpty()) {

            locationInput.setError("Location is required");
            locationInput.requestFocus();
            return;
        }

        // Validate date

        if (incidentDate.isEmpty()) {

            incidentDateInput.setError("Date is required");
            incidentDateInput.requestFocus();
            return;
        }

        if (!incidentDate.matches("\\d{4}-\\d{2}-\\d{2}")) {

            incidentDateInput.setError(
                    "Use YYYY-MM-DD format"
            );

            incidentDateInput.requestFocus();
            return;
        }

        // Check authenticated user

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    this,
                    "Please login first.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // Prevent multiple submissions

        setSubmitting(true);

        // Retrieve reporter profile

        firestore.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    String reporterName = null;

                    if (document.exists()) {

                        reporterName = document.getString(
                                "fullName"
                        );
                    }

                    if (reporterName == null
                            || reporterName.trim().isEmpty()) {

                        reporterName = getFallbackReporterName(user);
                    }

                    saveReport(
                            itemName,
                            category,
                            description,
                            location,
                            incidentDate,
                            itemCondition,
                            reporterName
                    );
                })
                .addOnFailureListener(exception -> {

                    String reporterName =
                            getFallbackReporterName(user);

                    saveReport(
                            itemName,
                            category,
                            description,
                            location,
                            incidentDate,
                            itemCondition,
                            reporterName
                    );
                });
    }

    // =====================================
    // FALLBACK REPORTER NAME
    // =====================================

    private String getFallbackReporterName(FirebaseUser user) {

        if (user.getDisplayName() != null
                && !user.getDisplayName().trim().isEmpty()) {

            return user.getDisplayName().trim();
        }

        if (user.getEmail() != null
                && !user.getEmail().trim().isEmpty()) {

            return user.getEmail();
        }

        return "Student";
    }

    // =====================================
    // SAVE REPORT TO FIRESTORE
    // =====================================

    private void saveReport(
            String itemName,
            String category,
            String description,
            String location,
            String incidentDate,
            int itemCondition,
            String reporterName
    ) {

        reportManager.submitReport(
                reportType,
                itemName,
                category,
                description,
                location,
                incidentDate,
                reporterName,
                itemCondition,
                new ReportManager.ReportCallback() {

                    @Override
                    public void onSuccess(String documentId) {

                        runOnUiThread(() -> {

                            setSubmitting(false);

                            Toast.makeText(
                                    ReportActivity.this,
                                    "Report submitted successfully!",
                                    Toast.LENGTH_LONG
                            ).show();

                            finish();
                        });
                    }

                    @Override
                    public void onFailure(String errorMessage) {

                        runOnUiThread(() -> {

                            setSubmitting(false);

                            Toast.makeText(
                                    ReportActivity.this,
                                    "Submission failed: " + errorMessage,
                                    Toast.LENGTH_LONG
                            ).show();
                        });
                    }
                }
        );
    }

    // =====================================
    // SUBMIT BUTTON STATE
    // =====================================

    private void setSubmitting(boolean submitting) {

        submitReportButton.setEnabled(!submitting);

        submitReportButton.setText(
                submitting
                        ? "Submitting..."
                        : "Submit Report"
        );

        cancelReportButton.setEnabled(!submitting);
    }
}
