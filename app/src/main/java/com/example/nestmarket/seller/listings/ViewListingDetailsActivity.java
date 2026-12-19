package com.example.nestmarket.seller.listings;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.utils.ListingImages;
import com.example.nestmarket.utils.ListingMapHelper;
import com.example.nestmarket.utils.ProfileInitials;
import com.google.android.gms.maps.MapView;
import com.google.android.material.imageview.ShapeableImageView;

public class ViewListingDetailsActivity extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();
    private final ListingMapHelper maps = new ListingMapHelper();

    private MapView mapPickup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_listing_details);

        mapPickup = findViewById(R.id.mapPickup);
        maps.create(mapPickup, savedInstanceState);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String listingId = getIntent().getStringExtra(Listing.EXTRA_ID);
        if (listingId == null || listingId.isEmpty()) {
            return;
        }
        listings.get(listingId, new ListingRepository.ListingCallback() {
            @Override
            public void onResult(Listing listing) {
                if (isFinishing()) {
                    return;
                }
                show(listing);
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                String message = error.getMessage() == null
                        ? "Could not load this listing."
                        : error.getMessage();
                Toast.makeText(ViewListingDetailsActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void show(Listing listing) {
        TextView txtItemName = findViewById(R.id.txtItemName);
        TextView txtPrice = findViewById(R.id.txtPrice);
        TextView txtDescription = findViewById(R.id.txtDescription);
        TextView txtCondition = findViewById(R.id.txtCondition);
        TextView txtSeller = findViewById(R.id.txtSeller);
        TextView txtSellerInitial = findViewById(R.id.txtSellerInitial);
        TextView txtLocation = findViewById(R.id.txtLocation);
        ShapeableImageView imgListing = findViewById(R.id.imgListing);

        txtItemName.setText(listing.title);
        txtPrice.setText(listing.displayPrice());
        txtDescription.setText(listing.description);
        txtCondition.setText(listing.condition);
        ListingImages.load(imgListing, listing.firstImageUrl());
        showAddress(listing);
        listings.sellerName(listing.sellerId, name -> {
            if (isFinishing() || name == null || name.isEmpty()) {
                return;
            }
            txtSeller.setText(name);
            txtSellerInitial.setText(ProfileInitials.fromName(name));
        });
    }

    private void showAddress(Listing listing) {
        View pickupSection = findViewById(R.id.pickupLocationSection);
        TextView txtLocation = findViewById(R.id.txtLocation);

        if (listing.pickupArea == null || listing.pickupArea.trim().isEmpty()) {
            pickupSection.setVisibility(View.GONE);
            return;
        }

        pickupSection.setVisibility(View.VISIBLE);
        txtLocation.setText(listing.pickupArea);
        if (listing.hasPickupCoordinates()) {
            mapPickup.setVisibility(View.VISIBLE);
            maps.showPin(mapPickup, listing.pickupLat, listing.pickupLng, listing.pickupArea, true);
        } else {
            mapPickup.setVisibility(View.GONE);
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
    }
}
