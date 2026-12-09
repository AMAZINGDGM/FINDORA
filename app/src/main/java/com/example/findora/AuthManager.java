
package com.example.findora;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class AuthManager {

    private final FirebaseAuth firebaseAuth;
    private final FirebaseFirestore firestore;

    public AuthManager() {
        firebaseAuth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
    }

    // ==========================================
    // AUTHENTICATION CALLBACK
    // ==========================================

    public interface AuthCallback {

        void onSuccess(
                String uid,
                String fullName,
                String email,
                String role
        );

        void onFailure(String errorMessage);
    }

    // ==========================================
    // STUDENT REGISTRATION (COMPATIBILITY)
    // ==========================================

    public void register(
            String fullName,
            String email,
            String password,
            AuthCallback callback
    ) {

        register(
                fullName,
                email,
                password,
                "All Updates",
                50,
                true,
                callback
        );
    }

    // ==========================================
    // STUDENT REGISTRATION WITH PREFERENCES
    // ==========================================

    public void register(
            String fullName,
            String email,
            String password,
            String preferredUpdateType,
            int matchAlertSensitivity,
            boolean termsAccepted,
            AuthCallback callback
    ) {

        if (callback == null) {
            return;
        }

        if (fullName == null || fullName.trim().isEmpty()
                || email == null || email.trim().isEmpty()
                || password == null || password.length() < 6) {

            callback.onFailure(
                    "Please enter a valid name, email, and password (minimum 6 characters)."
            );
            return;
        }

        if (!termsAccepted) {
            callback.onFailure(
                    "You must agree to the Terms and Conditions to register."
            );
            return;
        }

        String cleanName = fullName.trim();
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        String cleanPreference = (preferredUpdateType == null || preferredUpdateType.trim().isEmpty())
                ? "All Updates"
                : preferredUpdateType.trim();
        int cleanSensitivity = Math.max(0, Math.min(100, matchAlertSensitivity));

        firebaseAuth.createUserWithEmailAndPassword(
                cleanEmail,
                password
        ).addOnCompleteListener(task -> {

            if (!task.isSuccessful()) {

                callback.onFailure(
                        getErrorMessage(
                                task.getException(),
                                "Registration failed."
                        )
                );

                return;
            }

            FirebaseUser user = firebaseAuth.getCurrentUser();

            if (user == null) {

                firebaseAuth.signOut();

                callback.onFailure(
                        "Unable to retrieve newly created user information."
                );

                return;
            }

            String uid = user.getUid();

            Map<String, Object> userProfile = new HashMap<>();

            userProfile.put("uid", uid);
            userProfile.put("fullName", cleanName);
            userProfile.put("email", cleanEmail);

            // Public registration always creates a Student account.
            userProfile.put("role", "student");

            // User preferences
            userProfile.put("preferredUpdateType", cleanPreference);
            userProfile.put("matchAlertSensitivity", cleanSensitivity);
            userProfile.put("termsAccepted", true);
            userProfile.put("termsAcceptedAt", FieldValue.serverTimestamp());
            userProfile.put("preferencesUpdatedAt", FieldValue.serverTimestamp());

            userProfile.put("createdAt", FieldValue.serverTimestamp());
            userProfile.put("updatedAt", FieldValue.serverTimestamp());

            firestore.collection("users")
                    .document(uid)
                    .set(userProfile)

                    .addOnSuccessListener(unused -> {

                        callback.onSuccess(
                                uid,
                                cleanName,
                                cleanEmail,
                                "student"
                        );

                    })

                    .addOnFailureListener(error -> {

                        // Attempt to remove the incomplete
                        // Firebase Authentication account.

                        user.delete().addOnCompleteListener(deleteTask -> {

                            firebaseAuth.signOut();

                            String message =
                                    "Account profile could not be saved: "
                                            + getErrorMessage(
                                            error,
                                            "Unknown Firestore error."
                                    );

                            if (deleteTask.isSuccessful()) {

                                message +=
                                        " The incomplete account was removed. "
                                                + "Please try registering again.";

                            } else {

                                message +=
                                        " Automatic account cleanup failed. "
                                                + "Please contact the administrator "
                                                + "before registering again with this email.";

                            }

                            callback.onFailure(message);

                        });

                    });

        });
    }

    // ==========================================
    // USER LOGIN
    // ==========================================

    public void login(
            String email,
            String password,
            AuthCallback callback
    ) {

        if (callback == null) {
            return;
        }

        if (email == null || email.trim().isEmpty()
                || password == null || password.isEmpty()) {

            callback.onFailure(
                    "Please enter your email and password."
            );

            return;
        }

        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);

        firebaseAuth.signInWithEmailAndPassword(
                cleanEmail,
                password
        ).addOnCompleteListener(task -> {

            if (!task.isSuccessful()) {

                callback.onFailure(
                        getErrorMessage(
                                task.getException(),
                                "Login failed."
                        )
                );

                return;
            }

            FirebaseUser user = firebaseAuth.getCurrentUser();

            if (user == null) {

                firebaseAuth.signOut();

                callback.onFailure(
                        "Unable to retrieve user information."
                );

                return;
            }

            String uid = user.getUid();

            firestore.collection("users")
                    .document(uid)
                    .get()

                    .addOnSuccessListener(document -> {

                        if (!document.exists()) {

                            firebaseAuth.signOut();

                            callback.onFailure(
                                    "User profile not found in Firestore."
                            );

                            return;
                        }

                        String fullName =
                                document.getString("fullName");

                        String storedEmail =
                                document.getString("email");

                        String role =
                                document.getString("role");

                        // Validate account role.

                        if (role == null
                                || (!role.equalsIgnoreCase("admin")
                                && !role.equalsIgnoreCase("student"))) {

                            firebaseAuth.signOut();

                            callback.onFailure(
                                    "Invalid user role."
                            );

                            return;
                        }

                        if (fullName == null) {
                            fullName = "";
                        }

                        if (storedEmail == null) {
                            storedEmail = user.getEmail();
                        }

                        if (storedEmail == null) {
                            storedEmail = cleanEmail;
                        }

                        callback.onSuccess(
                                uid,
                                fullName,
                                storedEmail,
                                role.toLowerCase(Locale.ROOT)
                        );

                    })

                    .addOnFailureListener(error -> {

                        firebaseAuth.signOut();

                        callback.onFailure(
                                "Unable to load user profile: "
                                        + getErrorMessage(
                                        error,
                                        "Unknown Firestore error."
                                )
                        );

                    });

        });
    }

    // ==========================================
    // LOGOUT
    // ==========================================

    public void logout() {
        firebaseAuth.signOut();
    }

    // ==========================================
    // CHECK LOGIN STATUS
    // ==========================================

    public boolean isLoggedIn() {
        return firebaseAuth.getCurrentUser() != null;
    }

    // ==========================================
    // GET CURRENT USER ID
    // ==========================================

    public String getCurrentUserId() {

        FirebaseUser user = firebaseAuth.getCurrentUser();

        if (user != null) {
            return user.getUid();
        }

        return null;
    }

    // ==========================================
    // ERROR MESSAGE HANDLER
    // ==========================================

    private String getErrorMessage(
            Exception exception,
            String fallback
    ) {

        if (exception != null
                && exception.getLocalizedMessage() != null) {

            return exception.getLocalizedMessage();
        }

        return fallback;
    }

}
