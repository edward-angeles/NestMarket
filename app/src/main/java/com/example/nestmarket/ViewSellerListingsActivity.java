package com.example.nestmarket;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class ViewSellerListingsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_seller_listings);

        RecyclerView rvSellerListings = findViewById(R.id.rvSellerListings);
        rvSellerListings.setLayoutManager(new GridLayoutManager(this, 2));
        rvSellerListings.setAdapter(new SellerListingGridAdapter(SellerSampleData.listings(), listing ->
                startActivity(new Intent(this, ViewListingDetailsActivity.class))));

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }
}
