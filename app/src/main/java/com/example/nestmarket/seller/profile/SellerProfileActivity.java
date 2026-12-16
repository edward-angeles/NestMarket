package com.example.nestmarket.seller.profile;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.authentication.LoginActivity;
import com.example.nestmarket.R;
import com.example.nestmarket.seller.orders.SellerOrdersActivity;
import com.example.nestmarket.seller.listings.ViewSellerListingsActivity;
import com.example.nestmarket.seller.listings.AddProductActivity;

public class SellerProfileActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_profile);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.rowListings).setOnClickListener(v ->
                startActivity(new Intent(this, ViewSellerListingsActivity.class)));
        findViewById(R.id.rowOrders).setOnClickListener(v ->
                startActivity(new Intent(this, SellerOrdersActivity.class)));
        findViewById(R.id.btnEditProfile).setOnClickListener(v ->
                startActivity(new Intent(this, EditSellerProfileActivity.class)));
        findViewById(R.id.btnAddListing).setOnClickListener(v ->
                startActivity(new Intent(this, AddProductActivity.class)));
        findViewById(R.id.btnLogOut).setOnClickListener(v -> {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });
    }
}
