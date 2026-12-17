
package com.example.nestmarket;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.authentication.LoginActivity;
import com.example.nestmarket.authentication.RegistrationActivity;
import com.example.nestmarket.buyer.dashboard.BuyerDashboardActivity;
import com.example.nestmarket.seller.dashboard.SellerDashboard;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

/**
 * Displays the NestMarket splash screen and routes users
 * to the appropriate screen based on their login status.
 */
public class SplashActivity extends AppCompatActivity {

    // Controls the splash screen display duration.
    private static final long SPLASH_DELAY = 1500;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_splash);

        // Wait briefly before checking the user's session.
        new Handler(Looper.getMainLooper()).postDelayed(
                this::checkUserSession,
                SPLASH_DELAY
        );
    }

    /**
     * Checks whether a Firebase user is already logged in.
     */
    private void checkUserSession() {

        FirebaseUser currentUser =
                FirebaseAuth.getInstance().getCurrentUser();

        // New users are directed to Registration.
        if (currentUser == null) {
            openScreen(RegistrationActivity.class);
            return;
        }

        // Retrieve the account type from Firestore.
        FirebaseFirestore.getInstance()
                .collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(document -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (!document.exists()) {
                        openScreen(LoginActivity.class);
                        return;
                    }

                    String userType = document.getString("userType");

                    if ("Buyer".equals(userType)) {
                        openScreen(BuyerDashboardActivity.class);

                    } else if ("Seller".equals(userType)) {
                        openScreen(SellerDashboard.class);

                    } else {
                        openScreen(LoginActivity.class);
                    }
                })
                .addOnFailureListener(error -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    Toast.makeText(
                            SplashActivity.this,
                            "Could not load your account. Please log in.",
                            Toast.LENGTH_SHORT
                    ).show();

                    openScreen(LoginActivity.class);
                });
    }

    /**
     * Opens the selected screen and removes the splash screen
     * from the back stack.
     */
    private void openScreen(Class<?> destination) {

        Intent intent = new Intent(this, destination);

        intent.setFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK |
                        Intent.FLAG_ACTIVITY_CLEAR_TASK
        );

        startActivity(intent);
        finish();
    }
}
