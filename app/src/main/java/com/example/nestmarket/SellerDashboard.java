package com.example.nestmarket;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

public class SellerDashboard extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_dashboard);

        TextView txtActiveCount = findViewById(R.id.txtActiveCount);
        TextView txtPendingCount = findViewById(R.id.txtPendingCount);
        ImageView imgProfile = findViewById(R.id.imgProfile);
        LinearLayout cardPendingOrders = findViewById(R.id.cardPendingOrders);
        RecyclerView rvListings = findViewById(R.id.rvListings);

        txtActiveCount.setText(String.valueOf(SellerSampleData.activeListingCount()));
        txtPendingCount.setText(String.valueOf(SellerSampleData.pendingOrderCount()));

        rvListings.setLayoutManager(new LinearLayoutManager(this));
        rvListings.setAdapter(new ListingAdapter(SellerSampleData.listings(), listing -> {
            Intent intent = new Intent(this, EditProductActivity.class);
            intent.putExtra("title", listing.title);
            intent.putExtra("price", listing.price);
            intent.putExtra("status", listing.status);
            intent.putExtra("category", listing.category);
            intent.putExtra("condition", listing.condition);
            intent.putExtra("description", listing.description);
            intent.putExtra("pickupArea", listing.pickupArea);
            startActivity(intent);
        }));

        imgProfile.setOnClickListener(v ->
                startActivity(new Intent(this, SellerProfileActivity.class)));
        cardPendingOrders.setOnClickListener(v ->
                startActivity(new Intent(this, SellerOrdersActivity.class)));
    }
}
