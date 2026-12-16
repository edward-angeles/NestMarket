package com.example.nestmarket.seller.profile;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.R;
import com.google.android.material.imageview.ShapeableImageView;

public class EditSellerProfileActivity extends AppCompatActivity {

    private ShapeableImageView imgAvatar;
    private TextView txtInitials;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhoto =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::showAvatar);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_edit_seller_profile);

        imgAvatar = findViewById(R.id.imgAvatar);
        txtInitials = findViewById(R.id.txtInitials);
        EditText etFullName = findViewById(R.id.etFullName);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnChangePhoto).setOnClickListener(v -> pickPhoto.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnSave).setOnClickListener(v -> {
            if (TextUtils.isEmpty(etFullName.getText().toString().trim())) {
                Toast.makeText(this, "Add your name before saving.", Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, "Profile saved.", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void showAvatar(Uri uri) {
        if (uri == null) {
            return;
        }
        imgAvatar.setImageURI(uri);
        imgAvatar.setVisibility(View.VISIBLE);
        txtInitials.setVisibility(View.GONE);
    }
}
