package com.example.nestmarket.seller.listings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.R;
import com.example.nestmarket.adapters.seller.SellerListingGridAdapter;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Collections;
import java.util.List;

public class ViewSellerListingsActivity extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();

    private TextView txtEmptyListings;
    private RecyclerView rvSellerListings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_seller_listings);

        txtEmptyListings = findViewById(R.id.txtEmptyListings);
        rvSellerListings = findViewById(R.id.rvSellerListings);
        rvSellerListings.setLayoutManager(new GridLayoutManager(this, 2));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            showListings(Collections.emptyList());
            return;
        }
        listings.listingsForSeller(user.getUid(), new ListingRepository.ListingsCallback() {
            @Override
            public void onResult(List<Listing> result) {
                if (!isFinishing()) {
                    showListings(result);
                }
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                String message = error.getMessage() == null
                        ? "Could not load listings."
                        : error.getMessage();
                Toast.makeText(ViewSellerListingsActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showListings(List<Listing> result) {
        rvSellerListings.setAdapter(new SellerListingGridAdapter(result, listing -> {
            Intent intent = new Intent(this, ViewListingDetailsActivity.class);
            intent.putExtra(Listing.EXTRA_ID, listing.id);
            startActivity(intent);
        }));
        txtEmptyListings.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
