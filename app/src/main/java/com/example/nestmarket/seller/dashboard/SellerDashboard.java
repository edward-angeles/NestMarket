package com.example.nestmarket.seller.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.seller.listings.EditProductActivity;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.adapters.seller.ListingAdapter;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.R;
import com.example.nestmarket.seller.orders.SellerOrdersActivity;
import com.example.nestmarket.seller.profile.SellerProfileActivity;
import com.example.nestmarket.seller.listings.AddProductActivity;
import com.example.nestmarket.data.models.UserProfile;
import com.example.nestmarket.data.repositories.UserRepository;
import com.example.nestmarket.utils.ProfileInitials;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Collections;
import java.util.List;

public class SellerDashboard extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();
    private final UserRepository users = new UserRepository();

    private TextView txtActiveCount;
    private TextView txtEmptyListings;
    private TextView txtGreeting;
    private ListingAdapter listingAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_dashboard);
        applyScreenInsets(findViewById(R.id.sellerDashboard));

        txtActiveCount = findViewById(R.id.txtActiveCount);
        txtEmptyListings = findViewById(R.id.txtEmptyListings);
        txtGreeting = findViewById(R.id.txtGreeting);
        TextView txtPendingCount = findViewById(R.id.txtPendingCount);
        ImageView imgProfile = findViewById(R.id.imgProfile);
        LinearLayout cardPendingOrders = findViewById(R.id.cardPendingOrders);
        RecyclerView rvListings = findViewById(R.id.rvListings);

        txtPendingCount.setText("0");
        rvListings.setLayoutManager(new LinearLayoutManager(this));
        listingAdapter = new ListingAdapter(Collections.emptyList(), listing -> {
            Intent intent = new Intent(this, EditProductActivity.class);
            intent.putExtra(Listing.EXTRA_ID, listing.id);
            startActivity(intent);
        });
        rvListings.setAdapter(listingAdapter);

        imgProfile.setOnClickListener(v ->
                startActivity(new Intent(this, SellerProfileActivity.class)));
        cardPendingOrders.setOnClickListener(v ->
                startActivity(new Intent(this, SellerOrdersActivity.class)));
        findViewById(R.id.btnAddListing).setOnClickListener(v ->
                startActivity(new Intent(this, AddProductActivity.class)));
    }

    private void applyScreenInsets(View root) {
        int left = root.getPaddingLeft();
        int top = root.getPaddingTop();
        int right = root.getPaddingRight();
        int bottom = root.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(
                    left + bars.left,
                    top + bars.top,
                    right + bars.right,
                    bottom + bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(root);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadGreeting();
        loadListings();
    }

    private void loadGreeting() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            return;
        }
        users.load(user.getUid(), new UserRepository.ProfileCallback() {
            @Override
            public void onResult(UserProfile profile) {
                if (isFinishing()) {
                    return;
                }
                String firstName = ProfileInitials.firstName(profile.fullName);
                if (!firstName.isEmpty()) {
                    txtGreeting.setText("Hello, " + firstName);
                }
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                Toast.makeText(
                        SellerDashboard.this,
                        "Could not load your profile greeting.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    private void loadListings() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            showListings(Collections.emptyList());
            return;
        }
        listings.listingsForSeller(user.getUid(), new ListingRepository.ListingsCallback() {
            @Override
            public void onResult(List<Listing> result) {
                if (isFinishing()) {
                    return;
                }
                showListings(result);
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                Toast.makeText(SellerDashboard.this, message(error), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showListings(List<Listing> result) {
        int active = 0;
        for (Listing listing : result) {
            if ("Active".equals(listing.status)) {
                active++;
            }
        }
        txtActiveCount.setText(String.valueOf(active));
        listingAdapter = new ListingAdapter(result, listing -> {
            Intent intent = new Intent(this, EditProductActivity.class);
            intent.putExtra(Listing.EXTRA_ID, listing.id);
            startActivity(intent);
        });
        RecyclerView rvListings = findViewById(R.id.rvListings);
        rvListings.setAdapter(listingAdapter);
        txtEmptyListings.setVisibility(result.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String message(Exception error) {
        return error.getMessage() == null ? "Could not load listings." : error.getMessage();
    }
}
