package com.example.nestmarket;

import android.content.Intent;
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

import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class EditProductActivity extends AppCompatActivity {

    private final List<Uri> listingPhotos = new ArrayList<>();
    private final PhotoAdapter extraPhotos = new PhotoAdapter();

    private ShapeableImageView imgProduct;
    private RecyclerView rvPhotos;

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
        setContentView(R.layout.activity_edit_product);

        imgProduct = findViewById(R.id.imgProduct);
        rvPhotos = findViewById(R.id.rvPhotos);
        EditText etTitle = findViewById(R.id.etTitle);
        EditText etPrice = findViewById(R.id.etPrice);
        EditText etDescription = findViewById(R.id.etDescription);
        EditText etPickup = findViewById(R.id.etPickup);
        Spinner spCondition = findViewById(R.id.spCondition);
        Spinner spCategory = findViewById(R.id.spCategory);
        Spinner spStatus = findViewById(R.id.spStatus);

        Intent intent = getIntent();
        etTitle.setText(textExtra(intent, "title", etTitle.getText().toString()));
        etPrice.setText(numericPrice(textExtra(intent, "price", etPrice.getText().toString())));
        etDescription.setText(textExtra(intent, "description", etDescription.getText().toString()));
        etPickup.setText(textExtra(intent, "pickupArea", etPickup.getText().toString()));

        setupSpinner(spCategory, R.array.product_categories, textExtra(intent, "category", "Seating"));
        setupSpinner(spCondition, R.array.product_conditions, textExtra(intent, "condition", "Like new"));
        String status = textExtra(intent, "status", "Available");
        if ("Active".equals(status)) {
            status = "Available";
        }
        setupSpinner(spStatus, R.array.product_statuses, status);

        rvPhotos.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvPhotos.setAdapter(extraPhotos);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnAddPhoto).setOnClickListener(v -> pickPhotos.launch(imageRequest()));
        findViewById(R.id.btnSave).setOnClickListener(v -> {
            if (TextUtils.isEmpty(etTitle.getText().toString().trim())) {
                Toast.makeText(this, "Add a title before saving.", Toast.LENGTH_SHORT).show();
                return;
            }
            Toast.makeText(this, "Changes saved.", Toast.LENGTH_SHORT).show();
            finish();
        });
    }

    private void showPhotos() {
        if (listingPhotos.isEmpty()) {
            imgProduct.setImageDrawable(null);
            rvPhotos.setVisibility(View.GONE);
            return;
        }
        imgProduct.setImageURI(listingPhotos.get(0));
        if (listingPhotos.size() == 1) {
            rvPhotos.setVisibility(View.GONE);
            return;
        }
        rvPhotos.setVisibility(View.VISIBLE);
        extraPhotos.submit(new ArrayList<>(listingPhotos.subList(1, listingPhotos.size())));
    }

    private PickVisualMediaRequest imageRequest() {
        return new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build();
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

    private String textExtra(Intent intent, String key, String fallback) {
        String value = intent.getStringExtra(key);
        return TextUtils.isEmpty(value) ? fallback : value;
    }

    private String numericPrice(String price) {
        if (price == null) {
            return "";
        }
        String cleaned = price.replace("$", "").replace(",", "").trim();
        if (cleaned.matches("[0-9]+(\\.[0-9]+)?")) {
            return cleaned;
        }
        return price;
    }
}
