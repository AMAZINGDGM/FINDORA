
package com.example.findora;

import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.ViewCompat;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.WriteBatch;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.integration.android.IntentIntegrator;
import com.google.zxing.integration.android.IntentResult;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    // =====================================
    // FIREBASE
    // =====================================

    private AuthManager authManager;
    private FirebaseFirestore firestore;

    // =====================================
    // AUTHENTICATION VIEWS
    // =====================================

    private LinearLayout loginContainer;
    private LinearLayout registerContainer;

    private EditText loginEmail;
    private EditText loginPassword;

    private EditText registerFullName;
    private EditText registerEmail;
    private EditText registerPassword;
    private Spinner registerUpdateTypeSpinner;
    private SeekBar registerMatchSensitivity;
    private CheckBox registerTermsCheckbox;

    private Button loginButton;
    private Button registerButton;

    private TextView authStatus;

    // =====================================
    // APP COLORS
    // =====================================

    private final int NAVY = Color.rgb(20, 32, 57);
    private final int GOLD = Color.rgb(198, 164, 90);
    private final int BACKGROUND = Color.rgb(244, 245, 248);
    private final int GRAY = Color.rgb(110, 110, 110);
    private final int GREEN = Color.rgb(35, 135, 85);
    private final int RED = Color.rgb(190, 55, 55);

    // =====================================
    // DASHBOARD
    // =====================================

    private LinearLayout dashboardContent;

    private String currentUid = "";
    private String currentName = "";
    private String currentEmail = "";
    private String currentRole = "student";
    private String currentPage = "home";

    // =====================================
    // QR CONFIGURATION
    // =====================================

    private static final String QR_PREFIX = "FINDORA_PICKUP:";

    // =====================================
    // ACTIVITY LIFECYCLE
    // =====================================

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        authManager = new AuthManager();
        firestore = FirebaseFirestore.getInstance();

        showAuthScreen();
    }

    // =========================================================
    // AUTHENTICATION
    // =========================================================

    private void showAuthScreen() {

        setContentView(R.layout.activity_main);

        initializeViews();
        setupClickListeners();
    }

    private void initializeViews() {

        loginContainer = findViewById(R.id.loginContainer);
        registerContainer = findViewById(R.id.registerContainer);

        loginEmail = findViewById(R.id.loginEmail);
        loginPassword = findViewById(R.id.loginPassword);

        registerFullName = findViewById(R.id.registerFullName);
        registerEmail = findViewById(R.id.registerEmail);
        registerPassword = findViewById(R.id.registerPassword);

        registerUpdateTypeSpinner = findViewById(R.id.registerUpdateTypeSpinner);
        registerMatchSensitivity = findViewById(R.id.registerMatchSensitivity);
        registerTermsCheckbox = findViewById(R.id.registerTermsCheckbox);

        loginButton = findViewById(R.id.loginButton);
        registerButton = findViewById(R.id.registerButton);

        authStatus = findViewById(R.id.authStatus);
    }

    private void setupClickListeners() {

        findViewById(R.id.openRegisterButton)
                .setOnClickListener(v -> showRegisterForm());

        findViewById(R.id.showLoginButton)
                .setOnClickListener(v -> showLoginForm());

        loginButton.setOnClickListener(v -> performLogin());

        registerButton.setOnClickListener(v -> performRegistration());
    }

    private void showRegisterForm() {

        loginContainer.setVisibility(View.GONE);
        registerContainer.setVisibility(View.VISIBLE);

        authStatus.setText("");
    }

    private void showLoginForm() {

        registerContainer.setVisibility(View.GONE);
        loginContainer.setVisibility(View.VISIBLE);

        authStatus.setText("");
    }

    // =====================================
    // LOGIN
    // =====================================

    private void performLogin() {

        String email = loginEmail.getText()
                .toString().trim();

        String password = loginPassword.getText()
                .toString();

        if (email.isEmpty()) {

            loginEmail.setError("Email is required");
            loginEmail.requestFocus();
            return;
        }

        if (password.isEmpty()) {

            loginPassword.setError("Password is required");
            loginPassword.requestFocus();
            return;
        }

        loginButton.setEnabled(false);
        loginButton.setText("Signing in...");

        authManager.login(
                email,
                password,
                new AuthManager.AuthCallback() {

                    @Override
                    public void onSuccess(
                            String uid,
                            String fullName,
                            String email,
                            String role
                    ) {

                        runOnUiThread(() -> {

                            loginButton.setEnabled(true);
                            loginButton.setText("Login");

                            String userRole = role == null
                                    ? "student"
                                    : role.trim();

                            String userName = fullName == null
                                    || fullName.trim().isEmpty()
                                    ? "Student"
                                    : fullName.trim();

                            Toast.makeText(
                                    MainActivity.this,
                                    "Login successful!",
                                    Toast.LENGTH_SHORT
                            ).show();

                            showDashboard(
                                    uid,
                                    userName,
                                    email,
                                    userRole
                            );
                        });
                    }

                    @Override
                    public void onFailure(String errorMessage) {

                        runOnUiThread(() -> {

                            loginButton.setEnabled(true);
                            loginButton.setText("Login");

                            authStatus.setText(
                                    "Login failed: " + errorMessage
                            );

                            Toast.makeText(
                                    MainActivity.this,
                                    errorMessage,
                                    Toast.LENGTH_LONG
                            ).show();
                        });
                    }
                }
        );
    }

    // =====================================
    // REGISTRATION
    // =====================================

    private void performRegistration() {

        String fullName = registerFullName.getText()
                .toString().trim();

        String email = registerEmail.getText()
                .toString().trim();

        String password = registerPassword.getText()
                .toString();

        String preferredUpdateType = "All Updates";
        if (registerUpdateTypeSpinner != null
                && registerUpdateTypeSpinner.getSelectedItem() != null) {
            preferredUpdateType = registerUpdateTypeSpinner
                    .getSelectedItem().toString().trim();
        }

        int matchSensitivity = 50;
        if (registerMatchSensitivity != null) {
            matchSensitivity = registerMatchSensitivity.getProgress();
        }

        boolean termsAccepted = registerTermsCheckbox != null
                && registerTermsCheckbox.isChecked();

        if (fullName.isEmpty()) {

            registerFullName.setError("Full name is required");
            registerFullName.requestFocus();
            return;
        }

        if (email.isEmpty()) {

            registerEmail.setError("Email is required");
            registerEmail.requestFocus();
            return;
        }

        if (password.length() < 6) {

            registerPassword.setError(
                    "Password must contain at least 6 characters"
            );

            registerPassword.requestFocus();
            return;
        }

        if (!termsAccepted) {

            Toast.makeText(
                    MainActivity.this,
                    "You must agree to the Terms and Conditions to register.",
                    Toast.LENGTH_LONG
            ).show();

            authStatus.setText(
                    "Registration failed: Terms and Conditions must be accepted."
            );

            return;
        }

        registerButton.setEnabled(false);
        registerButton.setText("Creating account...");

        authManager.register(
                fullName,
                email,
                password,
                preferredUpdateType,
                matchSensitivity,
                termsAccepted,
                new AuthManager.AuthCallback() {

                    @Override
                    public void onSuccess(
                            String uid,
                            String fullName,
                            String email,
                            String role
                    ) {

                        authManager.logout();

                        runOnUiThread(() -> {

                            registerButton.setEnabled(true);
                            registerButton.setText("Create Account");

                            loginEmail.setText(email);
                            loginPassword.setText("");

                            registerFullName.setText("");
                            registerEmail.setText("");
                            registerPassword.setText("");

                            showLoginForm();

                            authStatus.setText(
                                    "Account created successfully! Please login."
                            );

                            Toast.makeText(
                                    MainActivity.this,
                                    "Registration successful!",
                                    Toast.LENGTH_SHORT
                            ).show();
                        });
                    }

                    @Override
                    public void onFailure(String errorMessage) {

                        runOnUiThread(() -> {

                            registerButton.setEnabled(true);
                            registerButton.setText("Create Account");

                            authStatus.setText(
                                    "Registration failed: " + errorMessage
                            );

                            Toast.makeText(
                                    MainActivity.this,
                                    errorMessage,
                                    Toast.LENGTH_LONG
                            ).show();
                        });
                    }
                }
        );
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    private void showDashboard(
            String uid,
            String fullName,
            String email,
            String role
    ) {

        currentUid = uid == null ? "" : uid;

        currentName = fullName == null
                ? "Student"
                : fullName;

        currentEmail = email == null
                ? ""
                : email;

        currentRole = role == null
                ? "student"
                : role.trim();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BACKGROUND);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setFillViewport(true);

        dashboardContent = new LinearLayout(this);
        dashboardContent.setOrientation(LinearLayout.VERTICAL);

        dashboardContent.setPadding(
                dp(20),
                dp(24),
                dp(20),
                dp(96)
        );

        scrollView.addView(dashboardContent);

        root.addView(
                scrollView,
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        0,
                        1
                )
        );

        root.addView(
                createBottomNavigation(),
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                )
        );

        setContentView(root);

        showDashboardPage("home");
    }

    private boolean isAdmin() {

        return "admin".equalsIgnoreCase(currentRole);
    }

    private void showDashboardPage(String page) {

        if (dashboardContent == null) {
            return;
        }

        currentPage = page;

        dashboardContent.removeAllViews();

        switch (page) {

            case "home":
                showHomePage();
                break;

            case "browse":
                showBrowsePage();
                break;

            case "reports":
                showMyReportsPage();
                break;

            case "profile":
                showProfilePage();
                break;

            case "myClaims":
                showMyClaimsPage();
                break;

            case "adminClaims":
                showAdminClaimsPage();
                break;

            case "adminQR":
                showAdminQRPage();
                break;

            default:
                showHomePage();
                break;
        }
    }

    // =========================================================
    // HOME PAGE
    // =========================================================

    private void showHomePage() {

        addText("FINDORA", 27, NAVY, true);

        addText(
                "Campus Lost & Found Platform",
                13,
                GRAY,
                false
        );

        addSpace(30);

        addText(
                "Welcome, " + currentName + "!",
                23,
                NAVY,
                true
        );

        addText(
                "Find what you lost. Help others find their belongings.",
                14,
                GRAY,
                false
        );

        addSpace(25);

        if (isAdmin()) {

            addText("Admin Dashboard", 19, NAVY, true);

            addActionCard(
                    "Review Reports",
                    "Review and verify submitted lost and found reports.",
                    this::openAdminReview
            );

            addActionCard(
                    "Manage Claims",
                    "Review student requests to claim found items.",
                    () -> showDashboardPage("adminClaims")
            );

            addActionCard(
                    "QR Pickup Verification",
                    "Scan student QR codes and verify item collection.",
                    () -> showDashboardPage("adminQR")
            );

        } else {

            addText(
                    "What would you like to do?",
                    19,
                    NAVY,
                    true
            );

            addActionCard(
                    "Report Lost Item",
                    "Report an item that you have lost on campus.",
                    () -> openReportForm("LOST")
            );

            addActionCard(
                    "Report Found Item",
                    "Help someone recover an item you found.",
                    () -> openReportForm("FOUND")
            );

            addActionCard(
                    "Browse Items",
                    "Explore published lost and found items.",
                    () -> showDashboardPage("browse")
            );

            addActionCard(
                    "My Claims",
                    "Track your ownership claims and view pickup QR codes.",
                    () -> showDashboardPage("myClaims")
            );
        }

        addSpace(15);

        addText("Collection Point", 17, NAVY, true);

        addText(
                "Security Post Collection Box",
                14,
                GRAY,
                false
        );
    }

    // =========================================================
    // BROWSE ITEMS (WITH SEARCH & CATEGORY/TYPE FILTER)
    // =========================================================

    private final List<DocumentSnapshot> cachedPublishedReports = new ArrayList<>();

    private void showBrowsePage() {

        addText("Browse Items", 25, NAVY, true);

        addText(
                "Explore, search, and filter published lost and found items on campus.",
                14,
                GRAY,
                false
        );

        addSpace(14);

        // Kotak Search
        EditText searchInput = new EditText(this);
        searchInput.setHint("Search by item name, keyword, or location...");
        searchInput.setTextSize(14);
        searchInput.setTextColor(NAVY);
        searchInput.setHintTextColor(GRAY);
        searchInput.setSingleLine(true);
        searchInput.setPadding(dp(14), dp(12), dp(14), dp(12));
        searchInput.setBackground(roundBackground(Color.WHITE, 12));
        LinearLayout.LayoutParams searchParams =
                new LinearLayout.LayoutParams(-1, -2);
        searchParams.bottomMargin = dp(10);
        dashboardContent.addView(searchInput, searchParams);

        // Baris Filter: Tipe (LOST/FOUND) + Kategori
        LinearLayout filterRow = new LinearLayout(this);
        filterRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams filterRowParams =
                new LinearLayout.LayoutParams(-1, -2);
        filterRowParams.bottomMargin = dp(12);

        Spinner typeFilterSpinner = new Spinner(this);
        typeFilterSpinner.setBackground(roundBackground(Color.WHITE, 12));
        typeFilterSpinner.setPadding(dp(8), dp(6), dp(8), dp(6));
        String[] typeOptions = {"All Types", "LOST", "FOUND"};
        ArrayAdapter<String> typeAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                typeOptions
        );
        typeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        typeFilterSpinner.setAdapter(typeAdapter);

        Spinner categoryFilterSpinner = new Spinner(this);
        categoryFilterSpinner.setBackground(roundBackground(Color.WHITE, 12));
        categoryFilterSpinner.setPadding(dp(8), dp(6), dp(8), dp(6));
        List<String> categoryOptions = new ArrayList<>();
        categoryOptions.add("All Categories");
        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categoryOptions
        );
        categoryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        categoryFilterSpinner.setAdapter(categoryAdapter);

        LinearLayout.LayoutParams leftFilterParams =
                new LinearLayout.LayoutParams(0, dp(46), 1);
        leftFilterParams.rightMargin = dp(6);

        LinearLayout.LayoutParams rightFilterParams =
                new LinearLayout.LayoutParams(0, dp(46), 1);
        rightFilterParams.leftMargin = dp(6);

        filterRow.addView(typeFilterSpinner, leftFilterParams);
        filterRow.addView(categoryFilterSpinner, rightFilterParams);
        dashboardContent.addView(filterRow, filterRowParams);

        TextView statusText = addText(
                "Loading items...",
                13,
                GRAY,
                false
        );

        Button refreshButton = createButton(
                "Refresh Items",
                NAVY
        );

        addDashboardButton(refreshButton);

        LinearLayout itemList = new LinearLayout(this);
        itemList.setOrientation(LinearLayout.VERTICAL);

        dashboardContent.addView(itemList);

        Runnable applyFilters = () -> filterAndRenderBrowseList(
                itemList,
                statusText,
                searchInput.getText().toString(),
                typeFilterSpinner.getSelectedItem() != null
                        ? typeFilterSpinner.getSelectedItem().toString()
                        : "All Types",
                categoryFilterSpinner.getSelectedItem() != null
                        ? categoryFilterSpinner.getSelectedItem().toString()
                        : "All Categories"
        );

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters.run();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        AdapterView.OnItemSelectedListener spinnerListener =
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                        applyFilters.run();
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {}
                };

        typeFilterSpinner.setOnItemSelectedListener(spinnerListener);
        categoryFilterSpinner.setOnItemSelectedListener(spinnerListener);

        refreshButton.setOnClickListener(
                v -> loadPublishedItems(
                        itemList,
                        statusText,
                        categoryOptions,
                        categoryAdapter,
                        applyFilters
                )
        );

        loadPublishedItems(
                itemList,
                statusText,
                categoryOptions,
                categoryAdapter,
                applyFilters
        );
    }

    private void loadPublishedItems(
            LinearLayout itemList,
            TextView statusText,
            List<String> categoryOptions,
            ArrayAdapter<String> categoryAdapter,
            Runnable onLoadedFilter
    ) {

        itemList.removeAllViews();
        statusText.setText("Loading published items...");

        firestore.collection("reports")
                .whereEqualTo("status", "PUBLISHED")
                .get()
                .addOnSuccessListener(snapshot -> {

                    cachedPublishedReports.clear();
                    cachedPublishedReports.addAll(snapshot.getDocuments());

                    Set<String> uniqueCategories = new LinkedHashSet<>();
                    uniqueCategories.add("All Categories");
                    for (DocumentSnapshot doc : cachedPublishedReports) {
                        String cat = getRawString(doc, "category");
                        if (!cat.isEmpty()) {
                            uniqueCategories.add(cat);
                        }
                    }

                    categoryOptions.clear();
                    categoryOptions.addAll(uniqueCategories);
                    categoryAdapter.notifyDataSetChanged();

                    onLoadedFilter.run();
                })
                .addOnFailureListener(exception -> {

                    statusText.setText("Failed to load items.");

                    addTextTo(
                            itemList,
                            exception.getLocalizedMessage(),
                            13,
                            RED,
                            false
                    );
                });
    }

    private void filterAndRenderBrowseList(
            LinearLayout itemList,
            TextView statusText,
            String rawQuery,
            String selectedType,
            String selectedCategory
    ) {

        itemList.removeAllViews();

        if (cachedPublishedReports.isEmpty()) {
            statusText.setText("No Published Items Yet");
            addTextTo(
                    itemList,
                    "Items will appear here after an administrator reviews and publishes a report.",
                    14,
                    GRAY,
                    false
            );
            return;
        }

        String query = rawQuery == null ? "" : rawQuery.trim().toLowerCase(Locale.ROOT);
        int matchCount = 0;

        for (DocumentSnapshot document : cachedPublishedReports) {

            String type = getRawString(document, "reportType");
            String category = getRawString(document, "category");
            String itemName = getRawString(document, "itemName").toLowerCase(Locale.ROOT);
            String description = getRawString(document, "description").toLowerCase(Locale.ROOT);
            String location = getRawString(document, "location").toLowerCase(Locale.ROOT);

            boolean matchesType = "All Types".equalsIgnoreCase(selectedType)
                    || type.equalsIgnoreCase(selectedType);

            boolean matchesCategory = "All Categories".equalsIgnoreCase(selectedCategory)
                    || category.equalsIgnoreCase(selectedCategory);

            boolean matchesQuery = query.isEmpty()
                    || itemName.contains(query)
                    || description.contains(query)
                    || location.contains(query)
                    || category.toLowerCase(Locale.ROOT).contains(query);

            if (matchesType && matchesCategory && matchesQuery) {
                matchCount++;
                addReportCard(itemList, document, false);
            }
        }

        if (matchCount == 0) {
            statusText.setText("No matching items found.");
            addTextTo(
                    itemList,
                    "Try clearing your search keyword or switching the category/type filter.",
                    14,
                    GRAY,
                    false
            );
        } else {
            statusText.setText(matchCount + " published item(s) found");
        }
    }

    // =========================================================
    // MY REPORTS
    // =========================================================

    private void showMyReportsPage() {

        addText("My Reports", 25, NAVY, true);

        addText(
                "Track the status of your submitted reports.",
                14,
                GRAY,
                false
        );

        addSpace(15);

        TextView statusText = addText(
                "Loading your reports...",
                13,
                GRAY,
                false
        );

        Button refreshButton = createButton(
                "Refresh My Reports",
                NAVY
        );

        addDashboardButton(refreshButton);

        LinearLayout reportList = new LinearLayout(this);
        reportList.setOrientation(LinearLayout.VERTICAL);

        dashboardContent.addView(reportList);

        refreshButton.setOnClickListener(
                v -> loadMyReports(reportList, statusText)
        );

        loadMyReports(reportList, statusText);
    }

    private void loadMyReports(
            LinearLayout reportList,
            TextView statusText
    ) {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        reportList.removeAllViews();

        if (user == null) {

            statusText.setText("Please login first.");
            return;
        }

        statusText.setText("Loading your reports...");

        firestore.collection("reports")
                .whereEqualTo("reporterUid", user.getUid())
                .get()

                .addOnSuccessListener(snapshot -> {

                    reportList.removeAllViews();

                    if (snapshot.isEmpty()) {

                        statusText.setText("No Reports Yet");

                        addTextTo(
                                reportList,
                                "Your submitted reports will appear here.",
                                14,
                                GRAY,
                                false
                        );

                        return;
                    }

                    statusText.setText(
                            "Your Submissions (" + snapshot.size() + ")"
                    );

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        addReportCard(
                                reportList,
                                document,
                                true
                        );
                    }
                })

                .addOnFailureListener(exception -> {

                    statusText.setText("Failed to load your reports.");

                    addTextTo(
                            reportList,
                            exception.getLocalizedMessage(),
                            13,
                            RED,
                            false
                    );
                });
    }

    // =========================================================
    // STUDENT: MY CLAIMS
    // =========================================================

    private void showMyClaimsPage() {

        addText("My Claims", 25, NAVY, true);

        addText(
                "Track your item ownership claims and pickup verification.",
                14,
                GRAY,
                false
        );

        addSpace(15);

        TextView statusText = addText(
                "Loading your claims...",
                13,
                GRAY,
                false
        );

        Button refreshButton = createButton(
                "Refresh My Claims",
                NAVY
        );

        addDashboardButton(refreshButton);

        LinearLayout claimList = new LinearLayout(this);
        claimList.setOrientation(LinearLayout.VERTICAL);

        dashboardContent.addView(claimList);

        refreshButton.setOnClickListener(
                v -> loadMyClaims(claimList, statusText)
        );

        loadMyClaims(claimList, statusText);
    }

    private void loadMyClaims(
            LinearLayout claimList,
            TextView statusText
    ) {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        claimList.removeAllViews();

        if (user == null) {

            statusText.setText("Please login first.");
            return;
        }

        statusText.setText("Loading your claims...");

        firestore.collection("claims")
                .whereEqualTo("claimantId", user.getUid())
                .get()

                .addOnSuccessListener(snapshot -> {

                    claimList.removeAllViews();

                    if (snapshot.isEmpty()) {

                        statusText.setText("No Claims Yet");

                        addTextTo(
                                claimList,
                                "Your submitted ownership claims will appear here.",
                                14,
                                GRAY,
                                false
                        );

                        return;
                    }

                    statusText.setText(
                            "Your Claims (" + snapshot.size() + ")"
                    );

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        addClaimCard(
                                claimList,
                                document,
                                false
                        );
                    }
                })

                .addOnFailureListener(exception -> {

                    statusText.setText("Failed to load your claims.");

                    addTextTo(
                            claimList,
                            exception.getLocalizedMessage(),
                            13,
                            RED,
                            false
                    );
                });
    }

    // =========================================================
    // ADMIN: MANAGE CLAIMS
    // =========================================================

    private void showAdminClaimsPage() {

        if (!isAdmin()) {

            Toast.makeText(
                    this,
                    "Admin access only.",
                    Toast.LENGTH_SHORT
            ).show();

            showDashboardPage("home");
            return;
        }

        addText("Manage Claims", 25, NAVY, true);

        addText(
                "Review student requests and repair approved pickup QR sessions.",
                14,
                GRAY,
                false
        );

        addSpace(15);

        addText("Pending Claims", 19, NAVY, true);

        TextView pendingStatus = addText(
                "Loading pending claims...",
                13,
                GRAY,
                false
        );

        Button refreshPendingButton = createButton(
                "Refresh Pending Claims",
                NAVY
        );

        addDashboardButton(refreshPendingButton);

        LinearLayout pendingList = new LinearLayout(this);
        pendingList.setOrientation(LinearLayout.VERTICAL);

        dashboardContent.addView(pendingList);

        refreshPendingButton.setOnClickListener(
                v -> loadPendingClaims(pendingList, pendingStatus)
        );

        loadPendingClaims(pendingList, pendingStatus);

        addSpace(18);

        addText(
                "Approved Claims / QR Recovery",
                19,
                NAVY,
                true
        );

        addText(
                "Use this section when an approved claim does not have a pickup QR code.",
                13,
                GRAY,
                false
        );

        TextView approvedStatus = addText(
                "Loading approved claims...",
                13,
                GRAY,
                false
        );

        Button refreshApprovedButton = createButton(
                "Refresh Approved Claims",
                GOLD
        );

        refreshApprovedButton.setTextColor(NAVY);

        addDashboardButton(refreshApprovedButton);

        LinearLayout approvedList = new LinearLayout(this);
        approvedList.setOrientation(LinearLayout.VERTICAL);

        dashboardContent.addView(approvedList);

        refreshApprovedButton.setOnClickListener(
                v -> loadApprovedClaimsForRecovery(
                        approvedList,
                        approvedStatus
                )
        );

        loadApprovedClaimsForRecovery(
                approvedList,
                approvedStatus
        );
    }

    private void loadPendingClaims(
            LinearLayout claimList,
            TextView statusText
    ) {

        if (!isAdmin()) {

            statusText.setText("Admin access only.");
            return;
        }

        claimList.removeAllViews();

        statusText.setText("Loading pending claims...");

        firestore.collection("claims")
                .whereEqualTo("status", "PENDING_REVIEW")
                .get()

                .addOnSuccessListener(snapshot -> {

                    claimList.removeAllViews();

                    if (snapshot.isEmpty()) {

                        statusText.setText("No pending claims.");

                        addTextTo(
                                claimList,
                                "There are no ownership claims awaiting review.",
                                14,
                                GRAY,
                                false
                        );

                        return;
                    }

                    statusText.setText(
                            snapshot.size() + " claim(s) awaiting review"
                    );

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        addClaimCard(
                                claimList,
                                document,
                                true
                        );
                    }
                })

                .addOnFailureListener(exception -> {

                    statusText.setText("Failed to load claims.");

                    addTextTo(
                            claimList,
                            exception.getLocalizedMessage(),
                            13,
                            RED,
                            false
                    );
                });
    }

    // =========================================================
    // ADMIN: APPROVED CLAIMS / QR RECOVERY
    // =========================================================

    private void loadApprovedClaimsForRecovery(
            LinearLayout claimList,
            TextView statusText
    ) {

        if (!isAdmin()) {

            statusText.setText("Admin access only.");
            return;
        }

        claimList.removeAllViews();

        statusText.setText("Loading approved claims...");

        firestore.collection("claims")
                .whereEqualTo("status", "APPROVED")
                .get()

                .addOnSuccessListener(snapshot -> {

                    claimList.removeAllViews();

                    if (snapshot.isEmpty()) {

                        statusText.setText("No approved claims yet.");

                        addTextTo(
                                claimList,
                                "Approved claims will appear here.",
                                14,
                                GRAY,
                                false
                        );

                        return;
                    }

                    statusText.setText(
                            snapshot.size() + " approved claim(s)"
                    );

                    for (DocumentSnapshot document : snapshot.getDocuments()) {

                        addApprovedClaimRecoveryCard(
                                claimList,
                                document
                        );
                    }
                })

                .addOnFailureListener(exception -> {

                    statusText.setText("Failed to load approved claims.");

                    addTextTo(
                            claimList,
                            exception.getLocalizedMessage(),
                            13,
                            RED,
                            false
                    );
                });
    }

    private void addApprovedClaimRecoveryCard(
            LinearLayout container,
            DocumentSnapshot claimDocument
    ) {

        LinearLayout card = createCard();

        addTextTo(
                card,
                getField(claimDocument, "itemName"),
                18,
                NAVY,
                true
        );

        addDetailLine(card, "Claim Status", "APPROVED");

        addDetailLine(
                card,
                "Claimant",
                getField(claimDocument, "claimantName")
        );

        addDetailLine(
                card,
                "Claimant Email",
                getField(claimDocument, "claimantEmail")
        );

        addDetailLine(
                card,
                "Report ID",
                getField(claimDocument, "reportId")
        );

        String linkedSessionId = getRawString(
                claimDocument,
                "pickupSessionId"
        );

        addDetailLine(
                card,
                "Pickup Session",
                linkedSessionId.isEmpty()
                        ? "Not linked yet"
                        : linkedSessionId
        );

        Button repairButton = createButton(
                "Check / Repair Pickup QR",
                GOLD
        );

        repairButton.setTextColor(NAVY);

        LinearLayout.LayoutParams buttonParams =
                new LinearLayout.LayoutParams(-1, dp(48));

        buttonParams.topMargin = dp(14);

        card.addView(repairButton, buttonParams);

        repairButton.setOnClickListener(v -> {

            repairButton.setEnabled(false);
            repairButton.setText("Checking...");

            ensurePickupSessionForApprovedClaim(
                    claimDocument,
                    repairButton
            );
        });

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.bottomMargin = dp(15);

        container.addView(card, cardParams);
    }

    private void ensurePickupSessionForApprovedClaim(
            DocumentSnapshot claimDocument,
            Button repairButton
    ) {

        if (!isAdmin()) {

            repairButton.setEnabled(true);
            repairButton.setText("Check / Repair Pickup QR");

            Toast.makeText(
                    this,
                    "Admin access only.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String claimStatus = getRawString(
                claimDocument,
                "status"
        );

        String claimantId = getRawString(
                claimDocument,
                "claimantId"
        );

        if (!"APPROVED".equalsIgnoreCase(claimStatus)
                || claimantId.isEmpty()) {

            repairButton.setEnabled(true);
            repairButton.setText("Check / Repair Pickup QR");

            Toast.makeText(
                    this,
                    "This claim is not approved or claimant information is missing.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        firestore.collection("pickup_sessions")
                .whereEqualTo("claimId", claimDocument.getId())
                .get()

                .addOnSuccessListener(snapshot -> {

                    DocumentSnapshot existingSession = null;

                    for (DocumentSnapshot candidate : snapshot.getDocuments()) {

                        if ("ACTIVE".equalsIgnoreCase(
                                getRawString(candidate, "status")
                        )) {

                            existingSession = candidate;
                            break;
                        }

                        if (existingSession == null) {

                            existingSession = candidate;
                        }
                    }

                    if (existingSession != null) {

                        linkExistingPickupSession(
                                claimDocument,
                                existingSession,
                                repairButton
                        );

                        return;
                    }

                    createRecoveryPickupSession(
                            claimDocument,
                            claimantId,
                            repairButton
                    );
                })

                .addOnFailureListener(exception -> {

                    repairButton.setEnabled(true);
                    repairButton.setText("Check / Repair Pickup QR");

                    Toast.makeText(
                            this,
                            "Unable to check existing pickup sessions: "
                                    + exception.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void linkExistingPickupSession(
            DocumentSnapshot claimDocument,
            DocumentSnapshot sessionDocument,
            Button repairButton
    ) {

        String sessionOwnerId = getRawString(
                sessionDocument,
                "ownerId"
        );

        String claimantId = getRawString(
                claimDocument,
                "claimantId"
        );

        if (!claimantId.equals(sessionOwnerId)) {

            repairButton.setEnabled(true);
            repairButton.setText("Check / Repair Pickup QR");

            Toast.makeText(
                    this,
                    "An existing pickup session has a different owner. Please inspect the Firestore data.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        String currentLinkedId = getRawString(
                claimDocument,
                "pickupSessionId"
        );

        if (sessionDocument.getId().equals(currentLinkedId)) {

            repairButton.setEnabled(true);
            repairButton.setText("Check / Repair Pickup QR");

            Toast.makeText(
                    this,
                    "Pickup QR already exists and is linked to this claim.",
                    Toast.LENGTH_LONG
            ).show();

            showDashboardPage("adminClaims");

            return;
        }

        Map<String, Object> updates = new HashMap<>();

        updates.put(
                "pickupSessionId",
                sessionDocument.getId()
        );

        updates.put(
                "updatedAt",
                FieldValue.serverTimestamp()
        );

        firestore.collection("claims")
                .document(claimDocument.getId())
                .update(updates)

                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Existing pickup QR successfully linked to the claim.",
                            Toast.LENGTH_LONG
                    ).show();

                    showDashboardPage("adminClaims");
                })

                .addOnFailureListener(exception -> {

                    repairButton.setEnabled(true);
                    repairButton.setText("Check / Repair Pickup QR");

                    Toast.makeText(
                            this,
                            "Failed to link existing pickup QR: "
                                    + exception.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void createRecoveryPickupSession(
            DocumentSnapshot claimDocument,
            String claimantId,
            Button repairButton
    ) {

        String sessionId = firestore.collection("pickup_sessions")
                .document()
                .getId();

        Map<String, Object> claimUpdates = new HashMap<>();

        claimUpdates.put(
                "pickupSessionId",
                sessionId
        );

        claimUpdates.put(
                "updatedAt",
                FieldValue.serverTimestamp()
        );

        Map<String, Object> pickupSession = new HashMap<>();

        pickupSession.put("status", "ACTIVE");
        pickupSession.put("ownerId", claimantId);
        pickupSession.put("claimId", claimDocument.getId());

        pickupSession.put(
                "reportId",
                getRawString(claimDocument, "reportId")
        );

        pickupSession.put(
                "itemName",
                getRawString(claimDocument, "itemName")
        );

        pickupSession.put("createdBy", currentUid);

        pickupSession.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        WriteBatch batch = firestore.batch();

        batch.update(
                firestore.collection("claims")
                        .document(claimDocument.getId()),
                claimUpdates
        );

        batch.set(
                firestore.collection("pickup_sessions")
                        .document(sessionId),
                pickupSession
        );

        batch.commit()

                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Pickup QR successfully generated and linked!",
                            Toast.LENGTH_LONG
                    ).show();

                    showDashboardPage("adminClaims");
                })

                .addOnFailureListener(exception -> {

                    repairButton.setEnabled(true);
                    repairButton.setText("Check / Repair Pickup QR");

                    Toast.makeText(
                            this,
                            "Failed to create pickup QR: "
                                    + exception.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // =========================================================
    // CLAIM CARD
    // =========================================================

    private void addClaimCard(
            LinearLayout container,
            DocumentSnapshot document,
            boolean adminReview
    ) {

        LinearLayout card = createCard();

        addTextTo(
                card,
                getField(document, "itemName"),
                18,
                NAVY,
                true
        );

        String claimStatus = getField(
                document,
                "status"
        );

        addDetailLine(
                card,
                "Claim Status",
                formatStatus(claimStatus)
        );

        addDetailLine(
                card,
                "Claimant",
                getField(document, "claimantName")
        );

        addDetailLine(
                card,
                "Claimant Email",
                getField(document, "claimantEmail")
        );

        addDetailLine(
                card,
                "Submitted",
                getField(document, "createdAt")
        );

        addDetailLine(
                card,
                "Report ID",
                getField(document, "reportId")
        );

        if (adminReview
                && "PENDING_REVIEW".equalsIgnoreCase(claimStatus)) {

            LinearLayout actionRow = new LinearLayout(this);

            actionRow.setOrientation(LinearLayout.HORIZONTAL);

            LinearLayout.LayoutParams rowParams =
                    new LinearLayout.LayoutParams(-1, -2);

            rowParams.topMargin = dp(15);

            Button approveButton = createButton(
                    "Approve",
                    GREEN
            );

            Button rejectButton = createButton(
                    "Reject",
                    RED
            );

            LinearLayout.LayoutParams approveParams =
                    new LinearLayout.LayoutParams(0, dp(48), 1);

            approveParams.rightMargin = dp(6);

            LinearLayout.LayoutParams rejectParams =
                    new LinearLayout.LayoutParams(0, dp(48), 1);

            rejectParams.leftMargin = dp(6);

            actionRow.addView(
                    approveButton,
                    approveParams
            );

            actionRow.addView(
                    rejectButton,
                    rejectParams
            );

            card.addView(actionRow, rowParams);

            approveButton.setOnClickListener(
                    v -> reviewClaim(document, "APPROVED")
            );

            rejectButton.setOnClickListener(
                    v -> reviewClaim(document, "REJECTED")
            );
        }

        LinearLayout.LayoutParams cardParams =
                new LinearLayout.LayoutParams(-1, -2);

        cardParams.bottomMargin = dp(15);

        container.addView(card, cardParams);

        if (!adminReview
                && "APPROVED".equalsIgnoreCase(claimStatus)) {

            addSpaceTo(card, 14);

            addTextTo(
                    card,
                    "PICKUP VERIFICATION",
                    15,
                    NAVY,
                    true
            );

            TextView pickupStatus = createTextView(
                    "Loading pickup session...",
                    13,
                    GRAY,
                    false
            );

            LinearLayout.LayoutParams statusParams =
                    new LinearLayout.LayoutParams(-1, -2);

            statusParams.topMargin = dp(8);

            card.addView(pickupStatus, statusParams);

            loadPickupSessionForClaim(
                    document,
                    card,
                    pickupStatus
            );
        }
    }

    // =========================================================
    // STUDENT: LOAD PICKUP SESSION
    // =========================================================

    private void loadPickupSessionForClaim(
            DocumentSnapshot claimDocument,
            LinearLayout claimCard,
            TextView statusText
    ) {

        String pickupSessionId = getRawString(
                claimDocument,
                "pickupSessionId"
        );

        if (pickupSessionId.isEmpty()) {

            findPickupSessionByClaim(
                    claimDocument,
                    claimCard,
                    statusText
            );

            return;
        }

        firestore.collection("pickup_sessions")
                .document(pickupSessionId)
                .get()

                .addOnSuccessListener(session -> {

                    if (session.exists()) {

                        String linkedClaimId = getRawString(
                                session,
                                "claimId"
                        );

                        if (linkedClaimId.isEmpty()
                                || claimDocument.getId().equals(linkedClaimId)) {

                            renderPickupSession(
                                    session,
                                    claimCard,
                                    statusText
                            );

                        } else {

                            findPickupSessionByClaim(
                                    claimDocument,
                                    claimCard,
                                    statusText
                            );
                        }

                    } else {

                        findPickupSessionByClaim(
                                claimDocument,
                                claimCard,
                                statusText
                        );
                    }
                })

                .addOnFailureListener(exception -> {

                    statusText.setText(
                            "Unable to load pickup session: "
                                    + exception.getLocalizedMessage()
                    );

                    statusText.setTextColor(RED);
                });
    }

    private void findPickupSessionByClaim(
            DocumentSnapshot claimDocument,
            LinearLayout claimCard,
            TextView statusText
    ) {

        if (currentUid == null
                || currentUid.trim().isEmpty()) {

            statusText.setText(
                    "Please login again to view your pickup QR."
            );

            statusText.setTextColor(RED);

            return;
        }

        statusText.setText(
                "Searching for an existing pickup QR..."
        );

        statusText.setTextColor(GRAY);

        firestore.collection("pickup_sessions")
                .whereEqualTo("ownerId", currentUid)
                .get()

                .addOnSuccessListener(snapshot -> {

                    for (DocumentSnapshot session : snapshot.getDocuments()) {

                        String linkedClaimId = getRawString(
                                session,
                                "claimId"
                        );

                        if (claimDocument.getId().equals(linkedClaimId)) {

                            renderPickupSession(
                                    session,
                                    claimCard,
                                    statusText
                            );

                            return;
                        }
                    }

                    statusText.setText(
                            "No pickup QR is linked to this approved claim yet. Please ask the administrator to repair the pickup QR."
                    );

                    statusText.setTextColor(RED);
                })

                .addOnFailureListener(exception -> {

                    statusText.setText(
                            "Unable to search for pickup QR: "
                                    + exception.getLocalizedMessage()
                    );

                    statusText.setTextColor(RED);
                });
    }

    private void renderPickupSession(
            DocumentSnapshot session,
            LinearLayout claimCard,
            TextView statusText
    ) {

        String sessionOwnerId = getRawString(
                session,
                "ownerId"
        );

        if (sessionOwnerId.isEmpty()) {

            sessionOwnerId = getRawString(
                    session,
                    "claimantId"
            );
        }

        if (!isAdmin()
                && !sessionOwnerId.isEmpty()
                && !sessionOwnerId.equals(currentUid)) {

            statusText.setText(
                    "This pickup QR does not belong to your account."
            );

            statusText.setTextColor(RED);

            return;
        }

        String status = getRawString(
                session,
                "status"
        );

        if ("USED".equalsIgnoreCase(status)) {

            statusText.setText(
                    "Collection completed. This pickup QR has already been used."
            );

            statusText.setTextColor(GREEN);

            return;
        }

        if (!"ACTIVE".equalsIgnoreCase(status)) {

            statusText.setText(
                    "This pickup session is not active."
            );

            statusText.setTextColor(RED);

            return;
        }

        String payload = QR_PREFIX + session.getId();

        statusText.setText(
                "Show this QR code to the administrator at the Security Post Collection Box."
        );

        statusText.setTextColor(GRAY);

        try {

            Bitmap qrBitmap = generateQrBitmap(
                    payload,
                    600
            );

            ImageView qrImage = new ImageView(this);

            qrImage.setImageBitmap(qrBitmap);

            qrImage.setScaleType(
                    ImageView.ScaleType.FIT_CENTER
            );

            qrImage.setAdjustViewBounds(true);

            qrImage.setPadding(
                    dp(8),
                    dp(8),
                    dp(8),
                    dp(8)
            );

            qrImage.setBackground(
                    roundBackground(Color.WHITE, 12)
            );

            LinearLayout.LayoutParams imageParams =
                    new LinearLayout.LayoutParams(
                            dp(230),
                            dp(230)
                    );

            imageParams.gravity = Gravity.CENTER;
            imageParams.topMargin = dp(12);
            imageParams.bottomMargin = dp(8);

            claimCard.addView(
                    qrImage,
                    imageParams
            );

            TextView sessionLabel = createTextView(
                    "Pickup Session: " + session.getId(),
                    10,
                    GRAY,
                    false
            );

            sessionLabel.setGravity(Gravity.CENTER);

            claimCard.addView(sessionLabel);

        } catch (WriterException exception) {

            statusText.setText(
                    "Unable to generate QR code."
            );

            statusText.setTextColor(RED);
        }
    }

    // =========================================================
    // QR GENERATOR
    // =========================================================

    private Bitmap generateQrBitmap(
            String content,
            int size
    ) throws WriterException {

        QRCodeWriter writer = new QRCodeWriter();

        BitMatrix matrix = writer.encode(
                content,
                BarcodeFormat.QR_CODE,
                size,
                size
        );

        Bitmap bitmap = Bitmap.createBitmap(
                size,
                size,
                Bitmap.Config.ARGB_8888
        );

        for (int x = 0; x < size; x++) {

            for (int y = 0; y < size; y++) {

                bitmap.setPixel(
                        x,
                        y,
                        matrix.get(x, y)
                                ? Color.BLACK
                                : Color.WHITE
                );
            }
        }

        return bitmap;
    }

    // =========================================================
    // STUDENT: SUBMIT CLAIM
    // =========================================================

    private void confirmAndSubmitClaim(
            DocumentSnapshot report
    ) {

        FirebaseUser user = FirebaseAuth.getInstance()
                .getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    this,
                    "Please login before submitting a claim.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String reportType = getField(
                report,
                "reportType"
        );

        String reportStatus = getField(
                report,
                "status"
        );

        String ownerUid = getReportOwnerUid(report);

        if (!"FOUND".equalsIgnoreCase(reportType)
                || !"PUBLISHED".equalsIgnoreCase(reportStatus)) {

            Toast.makeText(
                    this,
                    "Only published found items can be claimed.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        if (ownerUid.equals(user.getUid())) {

            Toast.makeText(
                    this,
                    "You cannot claim an item you reported as found.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        new AlertDialog.Builder(this)

                .setTitle("Claim This Item?")

                .setMessage(
                        "Do you want to submit an ownership claim for "
                                + getField(report, "itemName") + "?"
                )

                .setNegativeButton(
                        "Cancel",
                        (dialog, which) -> dialog.dismiss()
                )

                .setPositiveButton(
                        "Submit Claim",
                        (dialog, which) -> submitClaim(report)
                )

                .show();
    }

    private void submitClaim(
            DocumentSnapshot report
    ) {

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

        String claimantUid = user.getUid();

        String reportId = report.getId();

        firestore.collection("claims")
                .whereEqualTo("claimantId", claimantUid)
                .get()

                .addOnSuccessListener(snapshot -> {

                    for (DocumentSnapshot existingClaim : snapshot.getDocuments()) {

                        String existingReportId = getField(
                                existingClaim,
                                "reportId"
                        );

                        String existingStatus = getField(
                                existingClaim,
                                "status"
                        );

                        if (reportId.equals(existingReportId)
                                && !"REJECTED".equalsIgnoreCase(existingStatus)) {

                            Toast.makeText(
                                    this,
                                    "You have already submitted a claim for this item.",
                                    Toast.LENGTH_LONG
                            ).show();

                            return;
                        }
                    }

                    String ownerUid = getReportOwnerUid(report);

                    if (ownerUid.isEmpty()
                            || ownerUid.equals(claimantUid)) {

                        Toast.makeText(
                                this,
                                "Invalid item ownership information.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    Map<String, Object> claim = new HashMap<>();

                    claim.put("reportId", reportId);

                    claim.put(
                            "itemName",
                            getField(report, "itemName")
                    );

                    claim.put("reportType", "FOUND");

                    claim.put("claimantId", claimantUid);

                    claim.put("claimantName", currentName);

                    claim.put(
                            "claimantEmail",
                            user.getEmail() == null
                                    ? ""
                                    : user.getEmail()
                    );

                    claim.put("reportOwnerId", ownerUid);

                    claim.put("status", "PENDING_REVIEW");

                    claim.put(
                            "createdAt",
                            FieldValue.serverTimestamp()
                    );

                    claim.put(
                            "updatedAt",
                            FieldValue.serverTimestamp()
                    );

                    firestore.collection("claims")
                            .add(claim)

                            .addOnSuccessListener(documentReference -> {

                                Toast.makeText(
                                        this,
                                        "Claim submitted successfully!",
                                        Toast.LENGTH_LONG
                                ).show();

                                showDashboardPage("myClaims");
                            })

                            .addOnFailureListener(exception -> {

                                Toast.makeText(
                                        this,
                                        "Failed to submit claim: "
                                                + exception.getLocalizedMessage(),
                                        Toast.LENGTH_LONG
                                ).show();
                            });
                })

                .addOnFailureListener(exception -> {

                    Toast.makeText(
                            this,
                            "Unable to check previous claims: "
                                    + exception.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private String getReportOwnerUid(
            DocumentSnapshot report
    ) {

        String ownerUid = report.getString("createdBy");

        if (ownerUid == null
                || ownerUid.trim().isEmpty()) {

            ownerUid = report.getString("reporterUid");
        }

        return ownerUid == null
                ? ""
                : ownerUid.trim();
    }

    // =========================================================
    // ADMIN: APPROVE / REJECT CLAIM
    // =========================================================

    private void reviewClaim(
            DocumentSnapshot claimDocument,
            String newStatus
    ) {

        if (!isAdmin()) {

            Toast.makeText(
                    this,
                    "Admin access only.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        String action = "APPROVED".equals(newStatus)
                ? "approve"
                : "reject";

        new AlertDialog.Builder(this)

                .setTitle("Confirm " + action + "?")

                .setMessage(
                        "Are you sure you want to "
                                + action
                                + " the claim for "
                                + getField(claimDocument, "itemName")
                                + "?"
                )

                .setNegativeButton(
                        "Cancel",
                        (dialog, which) -> dialog.dismiss()
                )

                .setPositiveButton(
                        "Confirm",
                        (dialog, which) -> {

                            Map<String, Object> updates =
                                    new HashMap<>();

                            updates.put("status", newStatus);

                            updates.put("reviewedBy", currentUid);

                            updates.put(
                                    "reviewedAt",
                                    FieldValue.serverTimestamp()
                            );

                            updates.put(
                                    "updatedAt",
                                    FieldValue.serverTimestamp()
                            );

                            if ("APPROVED".equals(newStatus)) {

                                createApprovedClaimAndPickupSession(
                                        claimDocument,
                                        updates
                                );

                            } else {

                                updateRejectedClaim(
                                        claimDocument,
                                        updates
                                );
                            }
                        }
                )

                .show();
    }

    private void createApprovedClaimAndPickupSession(
            DocumentSnapshot claimDocument,
            Map<String, Object> claimUpdates
    ) {

        String claimantId = getRawString(
                claimDocument,
                "claimantId"
        );

        if (claimantId.isEmpty()) {

            Toast.makeText(
                    this,
                    "Claimant information is missing.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        String sessionId = firestore.collection("pickup_sessions")
                .document()
                .getId();

        claimUpdates.put(
                "pickupSessionId",
                sessionId
        );

        Map<String, Object> pickupSession = new HashMap<>();

        pickupSession.put("status", "ACTIVE");

        pickupSession.put("ownerId", claimantId);

        pickupSession.put(
                "claimId",
                claimDocument.getId()
        );

        pickupSession.put(
                "reportId",
                getRawString(claimDocument, "reportId")
        );

        pickupSession.put(
                "itemName",
                getRawString(claimDocument, "itemName")
        );

        pickupSession.put("createdBy", currentUid);

        pickupSession.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        WriteBatch batch = firestore.batch();

        batch.update(
                firestore.collection("claims")
                        .document(claimDocument.getId()),
                claimUpdates
        );

        batch.set(
                firestore.collection("pickup_sessions")
                        .document(sessionId),
                pickupSession
        );

        batch.commit()

                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Claim approved and pickup QR generated successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    showDashboardPage("adminClaims");
                })

                .addOnFailureListener(exception -> {

                    Toast.makeText(
                            this,
                            "Failed to approve claim and create QR: "
                                    + exception.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    private void updateRejectedClaim(
            DocumentSnapshot claimDocument,
            Map<String, Object> updates
    ) {

        firestore.collection("claims")
                .document(claimDocument.getId())
                .update(updates)

                .addOnSuccessListener(unused -> {

                    Toast.makeText(
                            this,
                            "Claim rejected successfully!",
                            Toast.LENGTH_LONG
                    ).show();

                    showDashboardPage("adminClaims");
                })

                .addOnFailureListener(exception -> {

                    Toast.makeText(
                            this,
                            "Failed to reject claim: "
                                    + exception.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // =========================================================
    // ADMIN: QR PICKUP VERIFICATION
    // =========================================================

    private void showAdminQRPage() {

        if (!isAdmin()) {

            Toast.makeText(
                    this,
                    "Admin access only.",
                    Toast.LENGTH_SHORT
            ).show();

            showDashboardPage("home");

            return;
        }

        addText(
                "QR Pickup Verification",
                25,
                NAVY,
                true
        );

        addText(
                "Scan the student's pickup QR code when the item is collected at the Security Post Collection Box.",
                14,
                GRAY,
                false
        );

        addSpace(15);

        Button scanButton = createButton(
                "Scan Student QR Code",
                NAVY
        );

        addDashboardButton(scanButton);

        scanButton.setOnClickListener(
                v -> startQrScanner()
        );

        addSpace(10);

        addText(
                "Handover History",
                19,
                NAVY,
                true
        );

        TextView historyStatus = addText(
                "Loading handover records...",
                13,
                GRAY,
                false
        );

        Button refreshButton = createButton(
                "Refresh Handover History",
                GOLD
        );

        refreshButton.setTextColor(NAVY);

        addDashboardButton(refreshButton);

        LinearLayout historyList = new LinearLayout(this);

        historyList.setOrientation(LinearLayout.VERTICAL);

        dashboardContent.addView(historyList);

        refreshButton.setOnClickListener(
                v -> loadHandoverRecords(
                        historyList,
                        historyStatus
                )
        );

        loadHandoverRecords(
                historyList,
                historyStatus
        );
    }

    private void startQrScanner() {

        if (!isAdmin()) {

            Toast.makeText(
                    this,
                    "Admin access only.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        IntentIntegrator integrator =
                new IntentIntegrator(this);

        integrator.setDesiredBarcodeFormats(
                IntentIntegrator.QR_CODE
        );

        integrator.setPrompt(
                "Scan FINDORA student pickup QR code"
        );

        integrator.setBeepEnabled(true);

        integrator.setOrientationLocked(false);

        integrator.initiateScan();
    }

    @Override
    protected void onActivityResult(
            int requestCode,
            int resultCode,
            Intent data
    ) {

        super.onActivityResult(
                requestCode,
                resultCode,
                data
        );

        IntentResult result =
                IntentIntegrator.parseActivityResult(
                        requestCode,
                        resultCode,
                        data
                );

        if (result != null) {

            String contents = result.getContents();

            if (contents == null) {

                Toast.makeText(
                        this,
                        "QR scanning cancelled.",
                        Toast.LENGTH_SHORT
                ).show();

            } else {

                verifyScannedPickup(contents.trim());
            }
        }
    }

    private void verifyScannedPickup(
            String qrContent
    ) {

        if (!isAdmin()) {

            Toast.makeText(
                    this,
                    "Admin access only.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (qrContent == null
                || !qrContent.startsWith(QR_PREFIX)) {

            Toast.makeText(
                    this,
                    "Invalid FINDORA pickup QR code.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        String sessionId = qrContent
                .substring(QR_PREFIX.length())
                .trim();

        if (sessionId.isEmpty()) {

            Toast.makeText(
                    this,
                    "Invalid pickup session ID.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        firestore.collection("pickup_sessions")
                .document(sessionId)
                .get()

                .addOnSuccessListener(session -> {

                    if (!session.exists()) {

                        Toast.makeText(
                                this,
                                "Pickup session does not exist.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    String sessionStatus = getRawString(
                            session,
                            "status"
                    );

                    if (!"ACTIVE".equalsIgnoreCase(sessionStatus)) {

                        Toast.makeText(
                                this,
                                "This QR code has already been used or is inactive.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    completePickupHandover(session);
                })

                .addOnFailureListener(exception -> {

                    Toast.makeText(
                            this,
                            "Unable to verify QR: "
                                    + exception.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // =====================================
    // COMPLETE PICKUP HANDOVER
    // =====================================

    private void completePickupHandover(
            DocumentSnapshot session
    ) {

        String sessionId = session.getId();

        String ownerId = getRawString(
                session,
                "ownerId"
        );

        String claimId = getRawString(
                session,
                "claimId"
        );

        String reportId = getRawString(
                session,
                "reportId"
        );

        String itemName = getRawString(
                session,
                "itemName"
        );

        if (ownerId.isEmpty()
                || claimId.isEmpty()
                || reportId.isEmpty()) {

            Toast.makeText(
                    this,
                    "Pickup session data is incomplete.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        // UPDATE PICKUP SESSION

        Map<String, Object> sessionUpdates =
                new HashMap<>();

        sessionUpdates.put("status", "USED");

        sessionUpdates.put(
                "usedAt",
                FieldValue.serverTimestamp()
        );

        sessionUpdates.put(
                "verifiedBy",
                currentUid
        );

        // UPDATE REPORT STATUS

        Map<String, Object> reportUpdates =
                new HashMap<>();

        reportUpdates.put("status", "COLLECTED");

        reportUpdates.put(
                "collectedAt",
                FieldValue.serverTimestamp()
        );

        reportUpdates.put(
                "updatedAt",
                FieldValue.serverTimestamp()
        );

        // CREATE HANDOVER RECORD

        Map<String, Object> handoverRecord =
                new HashMap<>();

        handoverRecord.put("adminId", currentUid);

        handoverRecord.put(
                "collectionPoint",
                "SECURITY_POST"
        );

        handoverRecord.put(
                "sessionId",
                sessionId
        );

        handoverRecord.put(
                "ownerId",
                ownerId
        );

        handoverRecord.put(
                "claimId",
                claimId
        );

        handoverRecord.put(
                "reportId",
                reportId
        );

        handoverRecord.put(
                "itemName",
                itemName
        );

        handoverRecord.put(
                "createdAt",
                FieldValue.serverTimestamp()
        );

        // EXECUTE ATOMIC BATCH

        WriteBatch batch = firestore.batch();

        batch.update(
                firestore.collection("pickup_sessions")
                        .document(sessionId),
                sessionUpdates
        );

        batch.update(
                firestore.collection("reports")
                        .document(reportId),
                reportUpdates
        );

        batch.set(
                firestore.collection("handover_records")
                        .document(),
                handoverRecord
        );

        batch.commit()

                .addOnSuccessListener(unused -> {

                    new AlertDialog.Builder(this)

                            .setTitle("Pickup Verified")

                            .setMessage(
                                    "Item: " + itemName
                                            + "\n\nThe item handover has been recorded successfully."
                            )

                            .setPositiveButton(
                                    "OK",
                                    (dialog, which) -> {

                                        dialog.dismiss();

                                        showDashboardPage("adminQR");
                                    }
                            )

                            .show();
                })

                .addOnFailureListener(exception -> {

                    Toast.makeText(
                            this,
                            "Pickup verification failed: "
                                    + exception.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // =========================================================
    // HANDOVER HISTORY
    // =========================================================

    private void loadHandoverRecords(
            LinearLayout historyList,
            TextView statusText
    ) {

        if (!isAdmin()) {

            statusText.setText("Admin access only.");
            return;
        }

        historyList.removeAllViews();

        statusText.setText("Loading handover records...");

        firestore.collection("handover_records")
                .get()

                .addOnSuccessListener(snapshot -> {

                    historyList.removeAllViews();

                    if (snapshot.isEmpty()) {

                        statusText.setText("No handover records yet.");

                        addTextTo(
                                historyList,
                                "Completed item collections will appear here.",
                                14,
                                GRAY,
                                false
                        );

                        return;
                    }

                    statusText.setText(
                            snapshot.size() + " completed handover(s)"
                    );

                    for (DocumentSnapshot record : snapshot.getDocuments()) {

                        LinearLayout card = createCard();

                        addTextTo(
                                card,
                                getField(record, "itemName"),
                                17,
                                NAVY,
                                true
                        );

                        addDetailLine(
                                card,
                                "Collection Point",
                                getField(record, "collectionPoint")
                        );

                        addDetailLine(
                                card,
                                "Owner ID",
                                getField(record, "ownerId")
                        );

                        addDetailLine(
                                card,
                                "Verified By",
                                getField(record, "adminId")
                        );

                        addDetailLine(
                                card,
                                "Completed At",
                                getField(record, "createdAt")
                        );

                        LinearLayout.LayoutParams params =
                                new LinearLayout.LayoutParams(-1, -2);

                        params.bottomMargin = dp(15);

                        historyList.addView(card, params);
                    }
                })

                .addOnFailureListener(exception -> {

                    statusText.setText(
                            "Failed to load handover records."
                    );

                    addTextTo(
                            historyList,
                            exception.getLocalizedMessage(),
                            13,
                            RED,
                            false
                    );
                });
    }

    // =========================================================
    // REPORT CARD + ITEM DETAILS + SMART MATCHING
    // =========================================================

    private void addReportCard(
            LinearLayout container,
            DocumentSnapshot document,
            boolean showStatus
    ) {

        LinearLayout card = createCard();

        TextView title = createTextView(
                getField(document, "itemName"),
                18,
                NAVY,
                true
        );

        card.addView(title);

        addDetailLine(
                card,
                "Report Type",
                getField(document, "reportType")
        );

        addDetailLine(
                card,
                "Category",
                getField(document, "category")
        );

        addDetailLine(
                card,
                "Item Condition",
                getItemConditionDisplay(document)
        );

        addDetailLine(
                card,
                "Location",
                getField(document, "location")
        );

        addDetailLine(
                card,
                "Date",
                getField(document, "incidentDate")
        );

        if (showStatus) {

            addDetailLine(
                    card,
                    "Status",
                    formatStatus(
                            getField(document, "status")
                    )
            );
        }

        // Baris tombol Item Details + Find Matches
        LinearLayout actionRow = new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams rowParams =
                new LinearLayout.LayoutParams(-1, -2);
        rowParams.topMargin = dp(14);

        Button detailsButton = createButton("Item Details", NAVY);
        LinearLayout.LayoutParams detailsParams =
                new LinearLayout.LayoutParams(0, dp(44), 1);
        detailsParams.rightMargin = dp(6);

        Button matchButton = createButton("Find Matches", GOLD);
        matchButton.setTextColor(NAVY);
        LinearLayout.LayoutParams matchParams =
                new LinearLayout.LayoutParams(0, dp(44), 1);
        matchParams.leftMargin = dp(6);

        actionRow.addView(detailsButton, detailsParams);
        actionRow.addView(matchButton, matchParams);
        card.addView(actionRow, rowParams);

        detailsButton.setOnClickListener(v -> showItemDetailsDialog(document));
        matchButton.setOnClickListener(v -> findAndShowSmartMatches(document));

        // Tombol Claim untuk barang FOUND yang sudah PUBLISHED
        if (!showStatus
                && !isAdmin()
                && "FOUND".equalsIgnoreCase(
                getField(document, "reportType")
        )) {

            String ownerUid = getReportOwnerUid(document);

            if (!ownerUid.equals(currentUid)) {

                Button claimButton = createButton(
                        "Claim This Item",
                        GREEN
                );

                LinearLayout.LayoutParams claimParams =
                        new LinearLayout.LayoutParams(-1, dp(46));

                claimParams.topMargin = dp(10);

                card.addView(claimButton, claimParams);

                claimButton.setOnClickListener(
                        v -> confirmAndSubmitClaim(document)
                );

            } else {

                addDetailLine(
                        card,
                        "Notice",
                        "You submitted this found report."
                );
            }
        }

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.bottomMargin = dp(15);

        container.addView(card, params);
    }

    private void showItemDetailsDialog(DocumentSnapshot document) {

        ScrollView scroll = new ScrollView(this);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20), dp(16), dp(20), dp(12));

        addTextTo(content, getField(document, "itemName"), 20, NAVY, true);
        addDetailLine(content, "Report Type", getField(document, "reportType"));
        addDetailLine(content, "Category", getField(document, "category"));
        addDetailLine(content, "Condition", getItemConditionDisplay(document));
        addDetailLine(content, "Campus Location", getField(document, "location"));
        addDetailLine(content, "Incident Date", getField(document, "incidentDate"));
        addDetailLine(content, "Description", getField(document, "description"));
        addDetailLine(content, "Reported By", getField(document, "reporterName"));
        addDetailLine(content, "Status", formatStatus(getField(document, "status")));

        if ("FOUND".equalsIgnoreCase(getField(document, "reportType"))) {
            addDetailLine(
                    content,
                    "Collection Point",
                    "Security Post Collection Box (Verification Required)"
            );
        }

        scroll.addView(content);

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Item Details")
                .setView(scroll)
                .setNeutralButton("Find Matches", (dialog, which) ->
                        findAndShowSmartMatches(document))
                .setNegativeButton("Close", (dialog, which) -> dialog.dismiss());

        String reportType = getField(document, "reportType");
        String reportStatus = getField(document, "status");
        String ownerUid = getReportOwnerUid(document);

        if (!isAdmin()
                && "FOUND".equalsIgnoreCase(reportType)
                && "PUBLISHED".equalsIgnoreCase(reportStatus)
                && !ownerUid.equals(currentUid)) {
            builder.setPositiveButton("Claim Item", (dialog, which) ->
                    confirmAndSubmitClaim(document));
        }

        builder.show();
    }

    private void findAndShowSmartMatches(DocumentSnapshot targetReport) {

        Toast.makeText(
                this,
                "Scanning published reports for smart matches...",
                Toast.LENGTH_SHORT
        ).show();

        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            runSmartMatchingQuery(targetReport, 40);
            return;
        }

        firestore.collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(userDoc -> {
                    int sensitivity = 40;
                    if (userDoc.exists()) {
                        Long savedSens = userDoc.getLong("matchAlertSensitivity");
                        if (savedSens != null) {
                            sensitivity = savedSens.intValue();
                        }
                    }
                    runSmartMatchingQuery(targetReport, sensitivity);
                })
                .addOnFailureListener(e -> runSmartMatchingQuery(targetReport, 40));
    }

    private void runSmartMatchingQuery(
            DocumentSnapshot targetReport,
            int sensitivityThreshold
    ) {

        firestore.collection("reports")
                .whereEqualTo("status", "PUBLISHED")
                .get()
                .addOnSuccessListener(snapshot -> {

                    List<ItemMatcher.MatchResult> matches = ItemMatcher.findMatches(
                            targetReport,
                            snapshot.getDocuments(),
                            sensitivityThreshold
                    );

                    showSmartMatchesDialog(targetReport, matches, sensitivityThreshold);
                })
                .addOnFailureListener(exception -> Toast.makeText(
                        this,
                        "Unable to run smart matching: " + exception.getLocalizedMessage(),
                        Toast.LENGTH_LONG
                ).show());
    }

    private void showSmartMatchesDialog(
            DocumentSnapshot targetReport,
            List<ItemMatcher.MatchResult> matches,
            int thresholdUsed
    ) {

        ScrollView scroll = new ScrollView(this);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(dp(18), dp(14), dp(18), dp(10));

        addTextTo(
                container,
                "Target: " + getField(targetReport, "itemName")
                        + " (" + getField(targetReport, "reportType") + ")",
                15,
                NAVY,
                true
        );

        addTextTo(
                container,
                "Sensitivity Threshold: " + thresholdUsed + "%",
                12,
                GRAY,
                false
        );

        addSpaceTo(container, 12);

        if (matches.isEmpty()) {
            addTextTo(
                    container,
                    "No matching items met your " + thresholdUsed
                            + "% similarity threshold yet. Check back later as new reports are published.",
                    14,
                    GRAY,
                    false
            );
        } else {
            for (ItemMatcher.MatchResult match : matches) {
                LinearLayout matchCard = createCard();

                addTextTo(
                        matchCard,
                        getField(match.report, "itemName") + "  [" + match.scorePercent + "% Match]",
                        16,
                        GREEN,
                        true
                );

                addDetailLine(matchCard, "Type", getField(match.report, "reportType"));
                addDetailLine(matchCard, "Category", getField(match.report, "category"));
                addDetailLine(matchCard, "Location", getField(match.report, "location"));
                addDetailLine(matchCard, "Date", getField(match.report, "incidentDate"));

                if (!match.matchedReasons.isEmpty()) {
                    StringBuilder reasonText = new StringBuilder();
                    for (int i = 0; i < match.matchedReasons.size(); i++) {
                        if (i > 0) reasonText.append(", ");
                        reasonText.append(match.matchedReasons.get(i));
                    }
                    addDetailLine(matchCard, "Match Factors", reasonText.toString());
                }

                Button viewMatchBtn = createButton("Inspect & Claim", NAVY);
                LinearLayout.LayoutParams btnParams =
                        new LinearLayout.LayoutParams(-1, dp(42));
                btnParams.topMargin = dp(10);
                matchCard.addView(viewMatchBtn, btnParams);

                viewMatchBtn.setOnClickListener(v -> showItemDetailsDialog(match.report));

                LinearLayout.LayoutParams cardParams =
                        new LinearLayout.LayoutParams(-1, -2);
                cardParams.bottomMargin = dp(12);
                container.addView(matchCard, cardParams);
            }
        }

        scroll.addView(container);

        new AlertDialog.Builder(this)
                .setTitle("Smart Matching Results (" + matches.size() + ")")
                .setView(scroll)
                .setPositiveButton("Close", (dialog, which) -> dialog.dismiss())
                .show();
    }

    // =========================================================
    // ITEM CONDITION DISPLAY
    // =========================================================

    private String getItemConditionDisplay(
            DocumentSnapshot document
    ) {

        String label = getRawString(
                document,
                "itemConditionLabel"
        );

        // Use the saved label when available.

        if (!label.isEmpty()) {
            return label;
        }

        // Fallback to the numeric condition value.

        Object value = document.get("itemCondition");

        if (value instanceof Number) {

            int condition = ((Number) value).intValue();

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

        // Compatibility with older reports.

        return "Not specified";
    }

    // =========================================================
    // REPORT STATUS FORMAT
    // =========================================================

    private String formatStatus(String status) {

        if (status == null || status.equals("-")) {
            return "UNKNOWN";
        }

        if (status.equalsIgnoreCase("pending")
                || status.equalsIgnoreCase("pending_review")) {

            return "PENDING REVIEW";
        }

        return status.replace("_", " ").toUpperCase();
    }

    // =========================================================
    // PROFILE
    // =========================================================

    private void showProfilePage() {

        addText("My Profile", 25, NAVY, true);

        addText(
                "Manage your FINDORA account information.",
                14,
                GRAY,
                false
        );

        addSpace(25);

        LinearLayout profileCard = createCard();

        addDetailLine(
                profileCard,
                "Full Name",
                currentName
        );

        addDetailLine(
                profileCard,
                "Email Address",
                currentEmail
        );

        addDetailLine(
                profileCard,
                "Account Role",
                currentRole.toUpperCase()
        );

        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser != null) {
            firestore.collection("users")
                    .document(currentUser.getUid())
                    .get()
                    .addOnSuccessListener(document -> {
                        if (document.exists()) {
                            String pref = document.getString("preferredUpdateType");
                            Long sens = document.getLong("matchAlertSensitivity");
                            if (pref != null && !pref.trim().isEmpty()) {
                                addDetailLine(
                                        profileCard,
                                        "Update Preference",
                                        pref.trim()
                                );
                            }
                            if (sens != null) {
                                addDetailLine(
                                        profileCard,
                                        "Match Sensitivity",
                                        sens + "%"
                                );
                            }
                        }
                    });
        }

        dashboardContent.addView(profileCard);

        addSpace(25);

        Button logoutButton = createButton(
                "Logout",
                RED
        );

        addDashboardButton(logoutButton);

        logoutButton.setOnClickListener(
                v -> logout()
        );
    }

    // =========================================================
    // NAVIGATION TO OTHER ACTIVITIES
    // =========================================================

    private void openReportForm(String reportType) {

        Intent intent = new Intent(
                MainActivity.this,
                ReportActivity.class
        );

        intent.putExtra(
                ReportActivity.EXTRA_REPORT_TYPE,
                reportType
        );

        startActivity(intent);
    }

    private void openAdminReview() {

        if (!isAdmin()) {

            Toast.makeText(
                    this,
                    "Admin access only.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent intent = new Intent(
                MainActivity.this,
                AdminReviewActivity.class
        );

        startActivity(intent);
    }

    // =========================================================
    // BOTTOM NAVIGATION
    // =========================================================

    private LinearLayout createBottomNavigation() {

        LinearLayout nav = new LinearLayout(this);

        nav.setOrientation(LinearLayout.HORIZONTAL);

        nav.setGravity(Gravity.CENTER);

        nav.setBackgroundColor(Color.WHITE);

        nav.setElevation(dp(8));

        nav.setPadding(0, dp(10), 0, dp(16));

        ViewCompat.setOnApplyWindowInsetsListener(nav, (v, insets) -> {
            int bottomInset = insets.getSystemWindowInsetBottom();
            int targetBottomPadding = Math.max(dp(16), bottomInset + dp(8));
            v.setPadding(0, dp(10), 0, targetBottomPadding);
            return insets;
        });

        if (isAdmin()) {

            addNavItem(nav, "Home", "home");

            addNavItem(nav, "Reports", "adminReports");

            addNavItem(nav, "Claims", "adminClaims");

            addNavItem(nav, "Pickup", "adminQR");

            addNavItem(nav, "Profile", "profile");

        } else {

            addNavItem(nav, "Home", "home");

            addNavItem(nav, "Browse", "browse");

            addNavItem(nav, "My Reports", "reports");

            addNavItem(nav, "Claims", "myClaims");

            addNavItem(nav, "Profile", "profile");
        }

        return nav;
    }

    private void addNavItem(
            LinearLayout nav,
            String label,
            String page
    ) {

        TextView item = new TextView(this);

        item.setText(label);

        item.setTextSize(11);

        item.setGravity(Gravity.CENTER);

        item.setTypeface(null, Typeface.BOLD);

        item.setTextColor(
                page.equals(currentPage)
                        ? GOLD
                        : NAVY
        );

        item.setPadding(
                dp(4),
                dp(12),
                dp(4),
                dp(12)
        );

        item.setMinHeight(dp(48));

        TypedValue outValue = new TypedValue();
        getTheme().resolveAttribute(android.R.attr.selectableItemBackground, outValue, true);
        item.setBackgroundResource(outValue.resourceId);

        nav.addView(
                item,
                new LinearLayout.LayoutParams(
                        0,
                        LinearLayout.LayoutParams.WRAP_CONTENT,
                        1
                )
        );

        item.setOnClickListener(v -> {

            if ("adminReports".equals(page)) {

                openAdminReview();

            } else {

                showDashboardPage(page);
            }
        });
    }

    // =========================================================
    // ACTION CARDS
    // =========================================================

    private void addActionCard(
            String title,
            String description,
            Runnable action
    ) {

        LinearLayout card = createCard();

        TextView heading = createTextView(
                title,
                17,
                NAVY,
                true
        );

        TextView detail = createTextView(
                description,
                13,
                GRAY,
                false
        );

        detail.setPadding(
                0,
                dp(7),
                0,
                0
        );

        card.addView(heading);

        card.addView(detail);

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.bottomMargin = dp(15);

        dashboardContent.addView(card, params);

        if (action != null) {

            card.setClickable(true);

            card.setFocusable(true);

            card.setOnClickListener(
                    v -> action.run()
            );
        }
    }

    // =========================================================
    // UI HELPERS
    // =========================================================

    private LinearLayout createCard() {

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

        return card;
    }

    private TextView createTextView(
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

            view.setTypeface(
                    null,
                    Typeface.BOLD
            );
        }

        return view;
    }

    private TextView addText(
            String text,
            int size,
            int color,
            boolean bold
    ) {

        TextView view = createTextView(
                text,
                size,
                color,
                bold
        );

        dashboardContent.addView(view);

        return view;
    }

    private void addTextTo(
            LinearLayout container,
            String text,
            int size,
            int color,
            boolean bold
    ) {

        container.addView(
                createTextView(
                        text,
                        size,
                        color,
                        bold
                )
        );
    }

    private void addDetailLine(
            LinearLayout container,
            String label,
            String value
    ) {

        TextView detail = createTextView(
                label + ": " + value,
                13,
                GRAY,
                false
        );

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(-1, -2);

        params.topMargin = dp(8);

        container.addView(detail, params);
    }

    private void addSpace(int height) {

        View space = new View(this);

        dashboardContent.addView(
                space,
                new LinearLayout.LayoutParams(
                        1,
                        dp(height)
                )
        );
    }

    private void addSpaceTo(
            LinearLayout container,
            int height
    ) {

        View space = new View(this);

        container.addView(
                space,
                new LinearLayout.LayoutParams(
                        1,
                        dp(height)
                )
        );
    }

    private void addDashboardButton(Button button) {

        LinearLayout.LayoutParams params =
                new LinearLayout.LayoutParams(
                        -1,
                        dp(52)
                );

        params.topMargin = dp(12);

        params.bottomMargin = dp(15);

        dashboardContent.addView(
                button,
                params
        );
    }

    private Button createButton(
            String text,
            int color
    ) {

        Button button = new Button(this);

        button.setText(text);

        button.setTextColor(
                color == GOLD
                        ? NAVY
                        : Color.WHITE
        );

        button.setTextSize(14);

        button.setTypeface(
                null,
                Typeface.BOLD
        );

        button.setAllCaps(false);

        button.setBackground(
                roundBackground(color, 14)
        );

        return button;
    }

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

    // =========================================================
    // FIRESTORE FIELD HELPERS
    // =========================================================

    private String getField(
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

    private String getRawString(
            DocumentSnapshot document,
            String field
    ) {

        Object value = document.get(field);

        if (value == null) {
            return "";
        }

        return String.valueOf(value).trim();
    }

    private int dp(int value) {

        return (int) (
                value * getResources()
                        .getDisplayMetrics()
                        .density
        );
    }

    // =========================================================
    // LOGOUT
    // =========================================================

    private void logout() {

        authManager.logout();

        currentUid = "";
        currentName = "";
        currentEmail = "";
        currentRole = "student";
        currentPage = "home";

        dashboardContent = null;

        Toast.makeText(
                this,
                "Logged out successfully!",
                Toast.LENGTH_SHORT
        ).show();

        showAuthScreen();
    }
}
