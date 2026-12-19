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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.models.PickupLocation;
import com.example.nestmarket.utils.ListingImages;
import com.example.nestmarket.utils.ListingMapHelper;
import com.example.nestmarket.utils.PickupAddressController;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.adapters.seller.PhotoAdapter;
import com.example.nestmarket.R;
import com.google.android.gms.maps.MapView;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.ArrayList;
import java.util.List;

public class EditProductActivity extends AppCompatActivity {

    private final List<Uri> listingPhotos = new ArrayList<>();
    private final List<String> existingImageUrls = new ArrayList<>();
    private final PhotoAdapter extraPhotos = new PhotoAdapter();
    private final ListingRepository listings = new ListingRepository();
    private final ListingMapHelper maps = new ListingMapHelper();

    private ShapeableImageView imgProduct;
    private RecyclerView rvPhotos;
    private MaterialButton btnSave;
    private MaterialButton btnDelete;
    private EditText etTitle;
    private EditText etPrice;
    private EditText etDescription;
    private Spinner spCondition;
    private Spinner spCategory;
    private Spinner spStatus;
    private PickupAddressController pickupAddress;
    private String listingId;
    private String sellerId;
    private Listing currentListing;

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
        setContentView(R.layout.activity_edit_product);

        imgProduct = findViewById(R.id.imgProduct);
        rvPhotos = findViewById(R.id.rvPhotos);
        btnSave = findViewById(R.id.btnSave);
        btnDelete = findViewById(R.id.btnDelete);
        etTitle = findViewById(R.id.etTitle);
        etPrice = findViewById(R.id.etPrice);
        etDescription = findViewById(R.id.etDescription);
        spCondition = findViewById(R.id.spCondition);
        spCategory = findViewById(R.id.spCategory);
        spStatus = findViewById(R.id.spStatus);

        MapView mapPickupPreview = findViewById(R.id.mapPickupPreview);
        maps.create(mapPickupPreview, savedInstanceState);
        pickupAddress = new PickupAddressController(
                this,
                maps,
                findViewById(R.id.txtPickupAddress),
                mapPickupPreview);
        pickupAddress.restore(savedInstanceState);

        rvPhotos.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        rvPhotos.setAdapter(extraPhotos);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCancel).setOnClickListener(v -> finish());
        findViewById(R.id.btnAddPhoto).setOnClickListener(v -> pickPhotos.launch(imageRequest()));
        findViewById(R.id.btnSearchAddress).setOnClickListener(v -> searchAddress());
        btnSave.setOnClickListener(v -> saveListing());
        btnDelete.setOnClickListener(v -> confirmDelete());

        listingId = getIntent().getStringExtra(Listing.EXTRA_ID);
        if (TextUtils.isEmpty(listingId)) {
            fillFromIntent(getIntent());
            return;
        }
        listings.get(listingId, new ListingRepository.ListingCallback() {
            @Override
            public void onResult(Listing listing) {
                if (!isFinishing()) {
                    fill(listing);
                }
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                Toast.makeText(EditProductActivity.this, message(error), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void searchAddress() {
        if (pickupAddress.canSearch()) {
            pickAddress.launch(pickupAddress.searchIntent());
        }
    }

    private void fill(Listing listing) {
        currentListing = listing;
        sellerId = listing.sellerId;
        btnDelete.setVisibility(ListingFilters.canDelete(listing) ? View.VISIBLE : View.GONE);
        existingImageUrls.clear();
        existingImageUrls.addAll(listing.imageUrls);
        etTitle.setText(listing.title);
        etPrice.setText(numericPrice(listing.price));
        etDescription.setText(listing.description);
        if (!pickupAddress.hasSelection()) {
            pickupAddress.restore(listing);
        }
        setupSpinner(spCategory, R.array.product_categories, listing.category);
        setupSpinner(spCondition, R.array.product_conditions, listing.condition);
        String status = "Active".equals(listing.status) ? "Available" : listing.status;
        setupSpinner(spStatus, R.array.product_statuses, status);
        if (listingPhotos.isEmpty()) {
            ListingImages.load(imgProduct, listing.firstImageUrl());
        }
    }

    private void fillFromIntent(Intent intent) {
        etTitle.setText(textExtra(intent, "title", ""));
        etPrice.setText(numericPrice(textExtra(intent, "price", "")));
        etDescription.setText(textExtra(intent, "description", ""));
        setupSpinner(spCategory, R.array.product_categories, textExtra(intent, "category", "Seating"));
        setupSpinner(spCondition, R.array.product_conditions, textExtra(intent, "condition", "Like new"));
        String status = textExtra(intent, "status", "Available");
        if ("Active".equals(status)) {
            status = "Available";
        }
        setupSpinner(spStatus, R.array.product_statuses, status);
    }

    private void confirmDelete() {
        if (!ListingFilters.canDelete(currentListing)) {
            Toast.makeText(this, "Only active listings can be deleted.", Toast.LENGTH_SHORT).show();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("Delete listing")
                .setMessage("This listing will be removed from NestMarket. This cannot be undone.")
                .setPositiveButton("Delete", (dialog, which) -> deleteListing())
                .setNegativeButton("Keep listing", null)
                .show();
    }

    private void deleteListing() {
        if (TextUtils.isEmpty(listingId) || TextUtils.isEmpty(sellerId)) {
            Toast.makeText(this, "This listing is not saved yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        btnDelete.setEnabled(false);
        btnDelete.setText("Deleting...");
        listings.delete(listingId, sellerId, new ListingRepository.WriteCallback() {
            @Override
            public void onSuccess(String id) {
                Toast.makeText(EditProductActivity.this, "Listing deleted.", Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(Exception error) {
                btnDelete.setEnabled(true);
                btnDelete.setText("Delete listing");
                Toast.makeText(EditProductActivity.this, message(error), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void saveListing() {
        String title = etTitle.getText().toString().trim();
        if (TextUtils.isEmpty(title)) {
            Toast.makeText(this, "Add a title before saving.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(listingId) || TextUtils.isEmpty(sellerId)) {
            Toast.makeText(this, "This listing is not saved yet.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!pickupAddress.hasSelection()) {
            Toast.makeText(this, R.string.pickup_address_required, Toast.LENGTH_SHORT).show();
            return;
        }
        PickupLocation pickup = pickupAddress.getSelected();
        btnSave.setEnabled(false);
        btnSave.setText("Saving...");
        listings.update(
                listingId,
                sellerId,
                title,
                etPrice.getText().toString().trim(),
                selected(spStatus),
                selected(spCategory),
                selected(spCondition),
                etDescription.getText().toString().trim(),
                pickup.address,
                pickup.latitude,
                pickup.longitude,
                pickup.placeId,
                new ArrayList<>(existingImageUrls),
                new ArrayList<>(listingPhotos),
                new ListingRepository.WriteCallback() {
                    @Override
                    public void onSuccess(String id) {
                        Toast.makeText(EditProductActivity.this, "Changes saved.", Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(Exception error) {
                        btnSave.setEnabled(true);
                        btnSave.setText("Save changes");
                        Toast.makeText(EditProductActivity.this, message(error), Toast.LENGTH_LONG).show();
                    }
                }
        );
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

    private String selected(Spinner spinner) {
        Object item = spinner.getSelectedItem();
        return item == null ? "" : item.toString();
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

    private String message(Exception error) {
        return error.getMessage() == null ? "Could not save this listing." : error.getMessage();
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
