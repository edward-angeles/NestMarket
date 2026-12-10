package com.example.nestmarket;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class AddProductActivity extends AppCompatActivity {

    // Photos chosen for this listing. These Uris are what get uploaded to Firebase Storage.
    private final List<Uri> listingPhotos = new ArrayList<>();
    private final PhotoAdapter photoAdapter = new PhotoAdapter();

    private RecyclerView rvPhotos;
    private MaterialButton btnAddPhoto;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotos =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(8), uris -> {
                if (uris == null || uris.isEmpty()) {
                    return;
                }
                listingPhotos.addAll(uris);
                showPhotos();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_product);

        rvPhotos = findViewById(R.id.rvPhotos);
        btnAddPhoto = findViewById(R.id.btnAddPhoto);
        EditText etTitle = findViewById(R.id.etTitle);

        rvPhotos.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvPhotos.setAdapter(photoAdapter);

        setupSpinner(findViewById(R.id.spCategory), R.array.product_categories, "Select");
        setupSpinner(findViewById(R.id.spCondition), R.array.product_conditions, "Select");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        btnAddPhoto.setOnClickListener(v -> pickPhotos.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        findViewById(R.id.btnPost).setOnClickListener(v -> {
            if (TextUtils.isEmpty(etTitle.getText().toString().trim())) {
                Toast.makeText(this, "Add a title before posting.", Toast.LENGTH_SHORT).show();
                return;
            }
            String photoNote = listingPhotos.isEmpty()
                    ? "Listing ready. Add photos to save them in Firebase."
                    : listingPhotos.size() + " photo(s) ready to save in Firebase.";
            Toast.makeText(this, photoNote, Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void showPhotos() {
        if (listingPhotos.isEmpty()) {
            rvPhotos.setVisibility(View.GONE);
            btnAddPhoto.setText("+ Add Product Photo");
            return;
        }
        rvPhotos.setVisibility(View.VISIBLE);
        photoAdapter.submit(new ArrayList<>(listingPhotos));
        btnAddPhoto.setText("+ Photo");
    }

    private void setupSpinner(Spinner spinner, int arrayRes, String selected) {
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(
                this, arrayRes, R.layout.item_spinner);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(adapter);
        int index = adapter.getPosition(selected);
        if (index >= 0) {
            spinner.setSelection(index);
        }
    }
}
