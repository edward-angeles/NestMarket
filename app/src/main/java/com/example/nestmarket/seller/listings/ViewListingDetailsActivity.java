package com.example.nestmarket.seller.listings;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.utils.ListingImages;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.R;
import com.google.android.material.imageview.ShapeableImageView;

public class ViewListingDetailsActivity extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_listing_details);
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
        TextView txtLocation = findViewById(R.id.txtLocation);
        ShapeableImageView imgListing = findViewById(R.id.imgListing);

        txtItemName.setText(listing.title);
        txtPrice.setText(listing.displayPrice());
        txtDescription.setText(listing.description);
        txtCondition.setText(listing.condition);
        txtLocation.setText(listing.pickupArea);
        ListingImages.load(imgListing, listing.firstImageUrl());
        listings.sellerName(listing.sellerId, name -> {
            if (!isFinishing() && name != null && !name.isEmpty()) {
                txtSeller.setText(name);
            }
        });
    }
}
