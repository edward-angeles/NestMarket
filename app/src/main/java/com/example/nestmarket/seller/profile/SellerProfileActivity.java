package com.example.nestmarket.seller.profile;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.authentication.LoginActivity;
import com.example.nestmarket.R;
import com.example.nestmarket.data.models.UserProfile;
import com.example.nestmarket.data.repositories.UserRepository;
import com.example.nestmarket.seller.orders.SellerOrdersActivity;
import com.example.nestmarket.seller.listings.ViewSellerListingsActivity;
import com.example.nestmarket.seller.listings.AddProductActivity;
import com.example.nestmarket.utils.AccountDeletion;
import com.example.nestmarket.utils.ProfileAvatars;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class SellerProfileActivity extends AppCompatActivity {

    private final UserRepository users = new UserRepository();

    private TextView txtName;
    private TextView txtEmail;
    private TextView txtPhone;
    private TextView txtInitials;
    private ImageView imgProfilePhoto;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_profile);

        txtName = findViewById(R.id.txtName);
        txtEmail = findViewById(R.id.txtEmail);
        txtPhone = findViewById(R.id.txtPhone);
        txtInitials = findViewById(R.id.txtInitials);
        imgProfilePhoto = findViewById(R.id.imgProfilePhoto);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.rowListings).setOnClickListener(v ->
                startActivity(new Intent(this, ViewSellerListingsActivity.class)));
        findViewById(R.id.rowOrders).setOnClickListener(v ->
                startActivity(new Intent(this, SellerOrdersActivity.class)));
        findViewById(R.id.btnEditProfile).setOnClickListener(v ->
                startActivity(new Intent(this, EditSellerProfileActivity.class)));
        findViewById(R.id.btnAddListing).setOnClickListener(v ->
                startActivity(new Intent(this, AddProductActivity.class)));
        findViewById(R.id.btnDeleteAccount).setOnClickListener(v ->
                AccountDeletion.confirmAndDelete(this));
        findViewById(R.id.btnLogOut).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfile();
    }

    private void loadProfile() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "No user is currently logged in", Toast.LENGTH_SHORT).show();
            return;
        }

        users.load(currentUser.getUid(), new UserRepository.ProfileCallback() {
            @Override
            public void onResult(UserProfile profile) {
                if (isFinishing()) {
                    return;
                }
                txtName.setText(profile.fullName);
                txtEmail.setText(profile.email.isEmpty() && currentUser.getEmail() != null
                        ? currentUser.getEmail()
                        : profile.email);
                txtPhone.setText(profile.phone);
                ProfileAvatars.bind(txtInitials, imgProfilePhoto, profile.fullName, profile.photoUrl);
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                Toast.makeText(
                        SellerProfileActivity.this,
                        "Unable to load profile: " + error.getMessage(),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }
}
