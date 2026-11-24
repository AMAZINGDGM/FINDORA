
package com.example.findora;

import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class ReportActivity extends AppCompatActivity {

    public static final String EXTRA_REPORT_TYPE = "reportType";

    private EditText itemNameInput;
    private EditText descriptionInput;
    private EditText locationInput;
    private EditText incidentDateInput;

    private Spinner categorySpinner;

    private SeekBar itemConditionSeekBar;
    private TextView itemConditionValue;

    private CheckBox confirmDetailsCheckBox;

    private Button submitReportButton;
    private Button cancelReportButton;

    private TextView reportTitle;

    private ReportManager reportManager;
    private FirebaseFirestore firestore;

    private String reportType;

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
        setupScreen();
        setupClickListeners();
    }

    // =====================================
    // INITIALIZE VIEWS
    // =====================================

    private void initializeViews() {

        reportTitle = findViewById(R.id.reportTitle);

        itemNameInput = findViewById(R.id.itemNameInput);
        descriptionInput = findViewById(R.id.descriptionInput);
        locationInput = findViewById(R.id.locationInput);
        incidentDateInput = findViewById(R.id.incidentDateInput);

        categorySpinner = findViewById(R.id.categorySpinner);

        itemConditionSeekBar =
                findViewById(R.id.itemConditionSeekBar);

        itemConditionValue =
                findViewById(R.id.itemConditionValue);

        confirmDetailsCheckBox =
                findViewById(R.id.confirmDetailsCheckBox);

        submitReportButton =
                findViewById(R.id.submitReportButton);

        cancelReportButton =
                findViewById(R.id.cancelReportButton);

        setupCategorySpinner();
    }

    // =====================================
    // CATEGORY SPINNER
    // =====================================

    private void setupCategorySpinner() {

        String[] categories = {
                "Select category",
                "Electronics",
                "Accessories",
                "Documents",
                "Clothing",
                "Personal Items",
                "Others"
        };

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        categorySpinner.setAdapter(adapter);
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
    // CLICK LISTENERS
    // =====================================

    private void setupClickListeners() {

        submitReportButton.setOnClickListener(
                v -> submitReport()
        );

        cancelReportButton.setOnClickListener(
                v -> finish()
        );

        itemConditionSeekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {

                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar,
                            int progress,
                            boolean fromUser
                    ) {

                        updateConditionText(progress);
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {
                    }
                }
        );

        updateConditionText(
                itemConditionSeekBar.getProgress()
        );
    }

    // =====================================
    // ITEM CONDITION
    // =====================================

    private void updateConditionText(int progress) {

        int condition = progress + 1;

        String label = getConditionLabel(condition);

        itemConditionValue.setText(
                label + " (" + condition + "/5)"
        );
    }

    private String getConditionLabel(int condition) {

        switch (condition) {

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
                return "Good";
        }
    }

    // =====================================
    // SUBMIT REPORT
    // =====================================

    private void submitReport() {

        String itemName = itemNameInput.getText()
                .toString().trim();

        String description = descriptionInput.getText()
                .toString().trim();

        String location = locationInput.getText()
                .toString().trim();

        String incidentDate = incidentDateInput.getText()
                .toString().trim();

        // VALIDATE ITEM NAME

        if (itemName.isEmpty()) {

            itemNameInput.setError(
                    "Item name is required"
            );

            itemNameInput.requestFocus();
            return;
        }

        // VALIDATE CATEGORY

        if (categorySpinner.getSelectedItemPosition() == 0) {

            Toast.makeText(
                    this,
                    "Please select an item category.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String category = categorySpinner.getSelectedItem()
                .toString();

        // VALIDATE DESCRIPTION

        if (description.isEmpty()) {

            descriptionInput.setError(
                    "Description is required"
            );

            descriptionInput.requestFocus();
            return;
        }

        // VALIDATE LOCATION

        if (location.isEmpty()) {

            locationInput.setError(
                    "Location is required"
            );

            locationInput.requestFocus();
            return;
        }

        // VALIDATE DATE

        if (incidentDate.isEmpty()) {

            incidentDateInput.setError(
                    "Date is required"
            );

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

        // VALIDATE CHECKBOX

        if (!confirmDetailsCheckBox.isChecked()) {

            Toast.makeText(
                    this,
                    "Please confirm the report information.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // GET ITEM CONDITION

        int itemCondition =
                itemConditionSeekBar.getProgress() + 1;

        // CHECK AUTHENTICATION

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

        // PREVENT MULTIPLE SUBMISSIONS

        setSubmitting(true);

        // GET REPORTER PROFILE

        firestore.collection("users")
                .document(user.getUid())
                .get()

                .addOnSuccessListener(document -> {

                    String reporterName = null;

                    if (document.exists()) {

                        reporterName =
                                document.getString("fullName");
                    }

                    if (reporterName == null
                            || reporterName.trim().isEmpty()) {

                        reporterName =
                                getFallbackReporterName(user);
                    }

                    saveReport(
                            itemName,
                            category,
                            description,
                            location,
                            incidentDate,
                            reporterName,
                            itemCondition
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
                            reporterName,
                            itemCondition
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

        if (user.getEmail() != null) {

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
            String reporterName,
            int itemCondition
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
