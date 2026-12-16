package com.example.nestmarket;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

public class ProductDetailActivity extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_detail);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        String listingId = getIntent().getStringExtra(Listing.EXTRA_ID);
        if (listingId == null || listingId.isEmpty()) {
            return;
        }
        listings.get(listingId, new ListingRepository.ListingCallback() {
            @Override
            public void onResult(Listing listing) {
                if (!isFinishing()) {
                    show(listing);
                }
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                String message = error.getMessage() == null
                        ? "Could not load this listing."
                        : error.getMessage();
                Toast.makeText(ProductDetailActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void show(Listing listing) {
        TextView txtProductName = findViewById(R.id.txtProductName);
        TextView txtProductPrice = findViewById(R.id.txtProductPrice);
        TextView txtProductCondition = findViewById(R.id.txtProductCondition);
        TextView txtProductLocation = findViewById(R.id.txtProductLocation);
        TextView txtProductDescription = findViewById(R.id.txtProductDescription);
        TextView txtSellerName = findViewById(R.id.txtSellerName);
        TextView txtSellerInitial = findViewById(R.id.txtSellerInitial);
        ImageView imgProduct = findViewById(R.id.imgProduct);

        txtProductName.setText(listing.title);
        txtProductPrice.setText(listing.displayPrice());
        txtProductCondition.setText(listing.condition);
        txtProductLocation.setText(listing.pickupArea);
        txtProductDescription.setText(listing.description);
        ListingImages.load(imgProduct, listing.firstImageUrl());

        listings.sellerName(listing.sellerId, name -> {
            if (isFinishing() || name == null || name.isEmpty()) {
                return;
            }
            txtSellerName.setText(name);
            txtSellerInitial.setText(name.substring(0, 1).toUpperCase());
        });
    }
}
