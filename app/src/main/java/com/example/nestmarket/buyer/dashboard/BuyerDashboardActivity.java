package com.example.nestmarket.buyer.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.nestmarket.buyer.favorites.BuyerFavoritesActivity;
import com.example.nestmarket.buyer.cart.BuyerCartActivity;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import com.example.nestmarket.buyer.orders.BuyerPendingOrdersActivity;
import com.example.nestmarket.buyer.orders.BuyerOrderHistoryActivity;

import com.example.nestmarket.buyer.profile.BuyerProfileActivity;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.adapters.ProductAdapter;
import com.example.nestmarket.buyer.products.ProductDetailActivity;
import com.example.nestmarket.R;

import java.util.List;

public class BuyerDashboardActivity extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();

    private ProductAdapter productAdapter;
    private TextView txtEmptyProducts;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_buyer_dashboard);



        // Open the buyer's saved favorites.
        findViewById(R.id.btnSaved).setOnClickListener(v -> {
            Intent intent = new Intent(
                    BuyerDashboardActivity.this,
                    BuyerFavoritesActivity.class
            );
            startActivity(intent);
        });

        findViewById(R.id.btnCart).setOnClickListener(v -> {
            Intent intent = new Intent(
                    BuyerDashboardActivity.this,
                    BuyerCartActivity.class
            );
            startActivity(intent);
        });
        // Open the buyer's pending orders.
        findViewById(R.id.btnPendingOrders).setOnClickListener(v -> {
            Intent intent = new Intent(
                    BuyerDashboardActivity.this,
                    BuyerPendingOrdersActivity.class
            );
            startActivity(intent);
        });

// Open the buyer's order history.
        findViewById(R.id.btnOrderHistory).setOnClickListener(v -> {
            Intent intent = new Intent(
                    BuyerDashboardActivity.this,
                    BuyerOrderHistoryActivity.class
            );
            startActivity(intent);
        });

        // Open the buyer's profile.
        findViewById(R.id.btnProfile).setOnClickListener(v -> {
            Intent intent = new Intent(
                    BuyerDashboardActivity.this,
                    BuyerProfileActivity.class
            );
            startActivity(intent);
        });

        txtEmptyProducts = findViewById(R.id.txtEmptyProducts);
        RecyclerView rvProducts = findViewById(R.id.rvProducts);
        rvProducts.setLayoutManager(new GridLayoutManager(this, 2));
        productAdapter = new ProductAdapter(listing -> {
            Intent intent = new Intent(this, ProductDetailActivity.class);
            intent.putExtra(Listing.EXTRA_ID, listing.id);
            startActivity(intent);
        });
        rvProducts.setAdapter(productAdapter);
    }

    /**
     * Loads the logged-in buyer's name for the dashboard greeting.
     */
    private void loadBuyerGreeting() {

        FirebaseAuth auth = FirebaseAuth.getInstance();

        if (auth.getCurrentUser() == null) {
            return;
        }

        String userId = auth.getCurrentUser().getUid();

        FirebaseFirestore.getInstance()
                .collection("users")
                .document(userId)
                .get()
                .addOnSuccessListener(document -> {

                    if (isFinishing() || isDestroyed()) {
                        return;
                    }

                    if (document.exists()) {
                        String fullName = document.getString("fullName");

                        if (fullName != null && !fullName.trim().isEmpty()) {
                            String firstName = fullName.trim().split("\\s+")[0];

                            TextView greeting = findViewById(R.id.txtGreeting);
                            greeting.setText("Hello, " + firstName);
                        }
                    }
                })
                .addOnFailureListener(error -> {
                    Toast.makeText(
                            BuyerDashboardActivity.this,
                            "Could not load your profile greeting.",
                            Toast.LENGTH_SHORT
                    ).show();
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the buyer's greeting whenever the dashboard becomes active.
        loadBuyerGreeting();
        listings.activeListings(new ListingRepository.ListingsCallback() {
            @Override
            public void onResult(List<Listing> result) {
                if (isFinishing()) {
                    return;
                }
                productAdapter.submit(result);
                txtEmptyProducts.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                String message = error.getMessage() == null
                        ? "Could not load listings."
                        : error.getMessage();
                Toast.makeText(BuyerDashboardActivity.this, message, Toast.LENGTH_LONG).show();
            }
        });
    }
}
