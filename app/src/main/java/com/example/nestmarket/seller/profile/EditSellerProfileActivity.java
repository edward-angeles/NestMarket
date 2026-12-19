package com.example.nestmarket.seller.profile;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.UserProfile;
import com.example.nestmarket.data.repositories.UserRepository;
import com.example.nestmarket.utils.PhoneNumbers;
import com.example.nestmarket.utils.ProfileAvatars;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashMap;
import java.util.Map;

public class EditSellerProfileActivity extends AppCompatActivity {

    private final UserRepository users = new UserRepository();

    private ShapeableImageView imgAvatar;
    private TextView txtInitials;
    private EditText etFullName;
    private EditText etEmail;
    private EditText etPhone;
    private MaterialButton btnSave;
    private Uri pendingPhotoUri;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::showAvatar);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_seller_profile);

        imgAvatar = findViewById(R.id.imgAvatar);
        txtInitials = findViewById(R.id.txtInitials);
        etFullName = findViewById(R.id.etFullName);
        etEmail = findViewById(R.id.etEmail);
        etPhone = findViewById(R.id.etPhone);
        btnSave = findViewById(R.id.btnSave);
        etEmail.setEnabled(false);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnChangePhoto).setOnClickListener(v -> pickPhoto.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        btnSave.setOnClickListener(v -> saveProfile());

        loadProfile();
    }

    private void loadProfile() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        users.load(currentUser.getUid(), new UserRepository.ProfileCallback() {
            @Override
            public void onResult(UserProfile profile) {
                if (isFinishing()) {
                    return;
                }
                etFullName.setText(profile.fullName);
                etEmail.setText(profile.email.isEmpty() && currentUser.getEmail() != null
                        ? currentUser.getEmail()
                        : profile.email);
                etPhone.setText(profile.phone);
                ProfileAvatars.bind(txtInitials, imgAvatar, profile.fullName, profile.photoUrl);
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(EditSellerProfileActivity.this,
                        "Could not load profile",
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProfile() {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            Toast.makeText(this, "Please log in first", Toast.LENGTH_SHORT).show();
            return;
        }

        String fullName = etFullName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        if (TextUtils.isEmpty(fullName)) {
            Toast.makeText(this, "Add your name before saving.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!phone.isEmpty() && !PhoneNumbers.isValid(phone)) {
            etPhone.setError("Please enter a valid phone number");
            return;
        }

        Map<String, Object> updates = new HashMap<>();
        updates.put("fullName", fullName);
        updates.put("phone", phone);

        String userId = currentUser.getUid();
        btnSave.setEnabled(false);
        users.update(userId, updates, new UserRepository.WriteCallback() {
            @Override
            public void onSuccess() {
                if (pendingPhotoUri == null) {
                    finishSaved();
                    return;
                }
                users.uploadPhoto(userId, pendingPhotoUri, new UserRepository.PhotoCallback() {
                    @Override
                    public void onSuccess(String photoUrl) {
                        finishSaved();
                    }

                    @Override
                    public void onError(Exception error) {
                        btnSave.setEnabled(true);
                        Toast.makeText(EditSellerProfileActivity.this,
                                "Profile saved, but photo upload failed: " + error.getMessage(),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }

            @Override
            public void onError(Exception error) {
                btnSave.setEnabled(true);
                Toast.makeText(EditSellerProfileActivity.this,
                        "Update failed: " + error.getMessage(),
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void finishSaved() {
        Toast.makeText(this, "Profile saved.", Toast.LENGTH_SHORT).show();
        finish();
    }

    private void showAvatar(Uri uri) {
        if (uri == null) {
            return;
        }
        pendingPhotoUri = uri;
        ProfileAvatars.showLocalPhoto(txtInitials, imgAvatar, uri);
    }
}
