package com.example.nestmarket.seller.listings;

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

import com.example.nestmarket.data.models.PickupLocation;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.adapters.seller.PhotoAdapter;
import com.example.nestmarket.utils.ListingMapHelper;
import com.example.nestmarket.utils.PickupAddressController;
import com.example.nestmarket.R;
import com.google.android.gms.maps.MapView;
import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.List;

public class AddProductActivity extends AppCompatActivity {

    private final List<Uri> listingPhotos = new ArrayList<>();
    private final PhotoAdapter photoAdapter = new PhotoAdapter();
    private final ListingRepository listings = new ListingRepository();
    private final ListingMapHelper maps = new ListingMapHelper();

    private RecyclerView rvPhotos;
    private MaterialButton btnAddPhoto;
    private MaterialButton btnPost;
    private EditText etTitle;
    private EditText etPrice;
    private EditText etDescription;
    private Spinner spCategory;
    private Spinner spCondition;
    private PickupAddressController pickupAddress;

    private final ActivityResultLauncher<PickVisualMediaRequest> pickPhotos =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(8), uris -> {
                if (uris == null || uris.isEmpty()) {
                    return;
                }
                listingPhotos.addAll(uris);
                showPhotos();
            });

    private final ActivityResultLauncher<Intent> pickAddress =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (pickupAddress != null) {
                    pickupAddress.onSearchResult(result);
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_product);

        rvPhotos = findViewById(R.id.rvPhotos);
        btnAddPhoto = findViewById(R.id.btnAddPhoto);
        btnPost = findViewById(R.id.btnPost);
        etTitle = findViewById(R.id.etTitle);
        etPrice = findViewById(R.id.etPrice);
        etDescription = findViewById(R.id.etDescription);
        spCategory = findViewById(R.id.spCategory);
        spCondition = findViewById(R.id.spCondition);

        MapView mapPickupPreview = findViewById(R.id.mapPickupPreview);
        maps.create(mapPickupPreview, savedInstanceState);
        pickupAddress = new PickupAddressController(
                this,
                maps,
                findViewById(R.id.txtPickupAddress),
                mapPickupPreview);
        pickupAddress.restore(savedInstanceState);

        rvPhotos.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvPhotos.setAdapter(photoAdapter);

        setupSpinner(spCategory, R.array.product_categories, "Select");
        setupSpinner(spCondition, R.array.product_conditions, "Select");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnSearchAddress).setOnClickListener(v -> searchAddress());
        btnAddPhoto.setOnClickListener(v -> pickPhotos.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build()));
        btnPost.setOnClickListener(v -> postListing());
    }

    private void searchAddress() {
        if (pickupAddress.canSearch()) {
            pickAddress.launch(pickupAddress.searchIntent());
        }
    }

    private void postListing() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        String title = etTitle.getText().toString().trim();
        String price = etPrice.getText().toString().trim();
        String category = selected(spCategory);
        String condition = selected(spCondition);
        if (user == null) {
            Toast.makeText(this, "Sign in before posting a listing.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, "Add a title before posting.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(price)) {
            Toast.makeText(this, "Add a price before posting.", Toast.LENGTH_SHORT).show();
            return;
        }
        if ("Select".equals(category) || "Select".equals(condition)) {
            Toast.makeText(this, "Choose a category and condition.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!pickupAddress.hasSelection()) {
            Toast.makeText(this, R.string.pickup_address_required, Toast.LENGTH_SHORT).show();
            return;
        }

        PickupLocation pickup = pickupAddress.getSelected();
        btnPost.setEnabled(false);
        btnPost.setText("Posting...");
        listings.create(
                user.getUid(),
                title,
                price,
                category,
                condition,
                etDescription.getText().toString().trim(),
                pickup.address,
                pickup.latitude,
                pickup.longitude,
                pickup.placeId,
                new ArrayList<>(listingPhotos),
                new ListingRepository.WriteCallback() {
                    @Override
                    public void onSuccess(String listingId) {
                        Toast.makeText(AddProductActivity.this, "Listing posted.", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(Exception error) {
                        btnPost.setEnabled(true);
                        btnPost.setText("Post Listing");
                        String message = error.getMessage() == null
                                ? "Could not post this listing."
                                : error.getMessage();
                        Toast.makeText(AddProductActivity.this, message, Toast.LENGTH_LONG).show();
                    }
                }
        );
    }

    private String selected(Spinner spinner) {
        Object item = spinner.getSelectedItem();
        return item == null ? "" : item.toString();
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

    @Override
    protected void onStart() {
        super.onStart();
        maps.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        maps.onResume();
    }

    @Override
    protected void onPause() {
        maps.onPause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        maps.onStop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        maps.onDestroy();
        super.onDestroy();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        maps.onLowMemory();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        maps.onSaveInstanceState(outState);
        pickupAddress.save(outState);
    }
}
