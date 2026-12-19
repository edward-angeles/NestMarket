package com.example.nestmarket.buyer.profile;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.nestmarket.R;
import com.example.nestmarket.authentication.LoginActivity;
import com.example.nestmarket.buyer.cart.BuyerCartActivity;
import com.example.nestmarket.buyer.favorites.BuyerFavoritesActivity;
import com.example.nestmarket.buyer.orders.BuyerPendingOrdersActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public class BuyerProfileActivity extends AppCompatActivity {

    private TextView txtProfileName;
    private TextView txtProfileEmail;
    private TextView txtProfileInitial;
    private ImageView imgProfilePhoto;

    private Button btnEditProfile;
    private Button btnLogout;

    private FirebaseAuth mAuth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buyer_profile);

        mAuth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        txtProfileName = findViewById(R.id.txtProfileName);
        txtProfileEmail = findViewById(R.id.txtProfileEmail);
        txtProfileInitial = findViewById(R.id.txtProfileInitial);
        imgProfilePhoto = findViewById(R.id.imgProfilePhoto);

        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnLogout = findViewById(R.id.btnLogout);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnEditProfile.setOnClickListener(v -> {
            Intent intent = new Intent(
                    BuyerProfileActivity.this,
                    EditBuyerProfileActivity.class
            );
            startActivity(intent);
        });

        findViewById(R.id.btnMyOrders).setOnClickListener(v ->
                startActivity(new Intent(
                        BuyerProfileActivity.this,
                        BuyerPendingOrdersActivity.class
                )));

        findViewById(R.id.btnMyFavorites).setOnClickListener(v ->
                startActivity(new Intent(
                        BuyerProfileActivity.this,
                        BuyerFavoritesActivity.class
                )));

        findViewById(R.id.btnMyCart).setOnClickListener(v ->
                startActivity(new Intent(
                        BuyerProfileActivity.this,
                        BuyerCartActivity.class
                )));

        btnLogout.setOnClickListener(v -> {
            mAuth.signOut();

            Toast.makeText(
                    BuyerProfileActivity.this,
                    "Logged out successfully",
                    Toast.LENGTH_SHORT
            ).show();

            Intent intent = new Intent(
                    BuyerProfileActivity.this,
                    LoginActivity.class
            );

            intent.setFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK |
                            Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBuyerProfile();
    }

    private void loadBuyerProfile() {

        FirebaseUser currentUser = mAuth.getCurrentUser();

        if (currentUser == null) {
            Toast.makeText(
                    this,
                    "No user is currently logged in",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }

        db.collection("users")
                .document(currentUser.getUid())
                .get()
                .addOnSuccessListener(documentSnapshot -> {

                    if (documentSnapshot.exists()) {

                        String name = documentSnapshot.getString("fullName");
                        String email = documentSnapshot.getString("email");
                        String photoUrl = documentSnapshot.getString("profileImageUrl");

                        if (name != null && !name.isEmpty()) {
                            txtProfileName.setText(name);
                            txtProfileInitial.setText(
                                    name.substring(0, 1).toUpperCase()
                            );
                        }

                        if (email != null) {
                            txtProfileEmail.setText(email);
                        } else if (currentUser.getEmail() != null) {
                            txtProfileEmail.setText(currentUser.getEmail());
                        }

                        if (photoUrl != null && !photoUrl.isEmpty()) {
                            Glide.with(this)
                                    .load(photoUrl)
                                    .centerCrop()
                                    .into(imgProfilePhoto);

                            imgProfilePhoto.setVisibility(View.VISIBLE);
                            txtProfileInitial.setVisibility(View.GONE);
                        } else {
                            imgProfilePhoto.setVisibility(View.GONE);
                            txtProfileInitial.setVisibility(View.VISIBLE);
                        }

                    } else {
                        Toast.makeText(
                                this,
                                "Profile information not found",
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                })
                .addOnFailureListener(e ->
                        Toast.makeText(
                                this,
                                "Unable to load profile: " + e.getMessage(),
                                Toast.LENGTH_LONG
                        ).show());
    }
}
