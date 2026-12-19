package com.example.nestmarket.seller.listings;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.models.UserProfile;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.data.repositories.UserRepository;
import com.example.nestmarket.R;
import com.example.nestmarket.adapters.seller.SellerListingGridAdapter;
import com.example.nestmarket.utils.ProfileAvatars;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.Collections;
import java.util.List;

public class ViewSellerListingsActivity extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();
    private final UserRepository users = new UserRepository();

    private TextView txtEmptyListings;
    private TextView txtSellerName;
    private TextView txtInitials;
    private ImageView imgProfilePhoto;
    private RecyclerView rvSellerListings;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_view_seller_listings);
        applyScreenInsets(findViewById(R.id.sellerListings));

        txtEmptyListings = findViewById(R.id.txtEmptyListings);
        txtSellerName = findViewById(R.id.txtSellerName);
        txtInitials = findViewById(R.id.txtInitials);
        imgProfilePhoto = findViewById(R.id.imgProfilePhoto);
        rvSellerListings = findViewById(R.id.rvSellerListings);
        rvSellerListings.setLayoutManager(new GridLayoutManager(this, 2));
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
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
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            showListings(Collections.emptyList());
            return;
        }
        loadSellerHeader(user.getUid());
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

    private void loadSellerHeader(String userId) {
        users.load(userId, new UserRepository.ProfileCallback() {
            @Override
            public void onResult(UserProfile profile) {
                if (isFinishing()) {
                    return;
                }
                txtSellerName.setText(profile.fullName);
                ProfileAvatars.bind(txtInitials, imgProfilePhoto, profile.fullName, profile.photoUrl);
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                Toast.makeText(
                        ViewSellerListingsActivity.this,
                        "Could not load seller profile.",
                        Toast.LENGTH_SHORT
                ).show();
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
