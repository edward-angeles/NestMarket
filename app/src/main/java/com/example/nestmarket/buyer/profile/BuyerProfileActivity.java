package com.example.nestmarket.buyer.profile;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.authentication.LoginActivity;
import com.example.nestmarket.R;
import com.example.nestmarket.buyer.cart.BuyerCartActivity;
import com.example.nestmarket.buyer.favorites.BuyerFavoritesActivity;
import com.example.nestmarket.buyer.orders.BuyerPendingOrdersActivity;
import com.example.nestmarket.data.models.UserProfile;
import com.example.nestmarket.data.repositories.UserRepository;
import com.example.nestmarket.utils.AccountDeletion;
import com.example.nestmarket.utils.ProfileAvatars;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class BuyerProfileActivity extends AppCompatActivity {

    private final UserRepository users = new UserRepository();

    private TextView txtProfileName;
    private TextView txtProfileEmail;
    private TextView txtProfilePhone;
    private TextView txtProfileInitial;
    private ImageView imgProfilePhoto;

    private Button btnEditProfile;
    private Button btnLogout;

    private FirebaseAuth mAuth;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_buyer_profile);

        mAuth = FirebaseAuth.getInstance();

        txtProfileName = findViewById(R.id.txtProfileName);
        txtProfileEmail = findViewById(R.id.txtProfileEmail);
        txtProfilePhone = findViewById(R.id.txtProfilePhone);
        txtProfileInitial = findViewById(R.id.txtProfileInitial);
        imgProfilePhoto = findViewById(R.id.imgProfilePhoto);

        btnEditProfile = findViewById(R.id.btnEditProfile);
        btnLogout = findViewById(R.id.btnLogout);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnDeleteAccount).setOnClickListener(v ->
                AccountDeletion.confirmAndDelete(this));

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

        users.load(currentUser.getUid(), new UserRepository.ProfileCallback() {
            @Override
            public void onResult(UserProfile profile) {
                if (isFinishing()) {
                    return;
                }
                txtProfileName.setText(profile.fullName);
                ProfileAvatars.bind(
                        txtProfileInitial,
                        imgProfilePhoto,
                        profile.fullName,
                        profile.photoUrl
                );
                if (!profile.email.isEmpty()) {
                    txtProfileEmail.setText(profile.email);
                } else if (currentUser.getEmail() != null) {
                    txtProfileEmail.setText(currentUser.getEmail());
                }
                txtProfilePhone.setText(profile.phone);
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                Toast.makeText(
                        BuyerProfileActivity.this,
                        "Unable to load profile: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}
