package com.example.nestmarket.seller.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import android.content.res.ColorStateList;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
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
import com.example.nestmarket.seller.listings.ListingFilters;
import com.example.nestmarket.seller.orders.SellerOrderMapper;
import com.example.nestmarket.seller.orders.SellerOrdersActivity;
import com.example.nestmarket.seller.profile.SellerProfileActivity;
import com.example.nestmarket.seller.listings.AddProductActivity;
import com.google.android.material.button.MaterialButton;
import com.example.nestmarket.data.models.Order;
import com.example.nestmarket.data.models.UserProfile;
import com.example.nestmarket.data.repositories.OrderRepository;
import com.example.nestmarket.data.repositories.UserRepository;
import com.example.nestmarket.utils.ProfileInitials;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class SellerDashboard extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();
    private final UserRepository users = new UserRepository();
    private final OrderRepository orders = new OrderRepository();

    private TextView txtActiveCount;
    private TextView txtPendingCount;
    private TextView txtEmptyListings;
    private TextView txtGreeting;
    private ListingAdapter listingAdapter;
    private MaterialButton btnFilterAll;
    private MaterialButton btnFilterPending;
    private MaterialButton btnFilterActive;
    private MaterialButton btnFilterSold;
    private final List<Listing> allListings = new ArrayList<>();
    private String listingFilter = ListingFilters.ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_dashboard);
        applyScreenInsets(findViewById(R.id.sellerDashboard));

        txtActiveCount = findViewById(R.id.txtActiveCount);
        txtPendingCount = findViewById(R.id.txtPendingCount);
        txtEmptyListings = findViewById(R.id.txtEmptyListings);
        txtGreeting = findViewById(R.id.txtGreeting);
        btnFilterAll = findViewById(R.id.btnFilterAll);
        btnFilterPending = findViewById(R.id.btnFilterPending);
        btnFilterActive = findViewById(R.id.btnFilterActive);
        btnFilterSold = findViewById(R.id.btnFilterSold);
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
        cardPendingOrders.setOnClickListener(v -> {
            Intent intent = new Intent(this, SellerOrdersActivity.class);
            intent.putExtra(SellerOrdersActivity.EXTRA_PENDING_ONLY, true);
            startActivity(intent);
        });
        findViewById(R.id.btnAddListing).setOnClickListener(v ->
                startActivity(new Intent(this, AddProductActivity.class)));
        btnFilterAll.setOnClickListener(v -> selectFilter(ListingFilters.ALL));
        btnFilterPending.setOnClickListener(v -> selectFilter(ListingFilters.PENDING));
        btnFilterActive.setOnClickListener(v -> selectFilter(ListingFilters.ACTIVE));
        btnFilterSold.setOnClickListener(v -> selectFilter(ListingFilters.SOLD));
        updateFilterButtons();
    }

    private void selectFilter(String filter) {
        listingFilter = filter;
        updateFilterButtons();
        renderListings();
    }

    private void updateFilterButtons() {
        styleFilter(btnFilterAll, ListingFilters.ALL.equals(listingFilter));
        styleFilter(btnFilterPending, ListingFilters.PENDING.equals(listingFilter));
        styleFilter(btnFilterActive, ListingFilters.ACTIVE.equals(listingFilter));
        styleFilter(btnFilterSold, ListingFilters.SOLD.equals(listingFilter));
    }

    private void styleFilter(MaterialButton button, boolean selected) {
        button.setAlpha(1f);
        button.setTypeface(null, selected ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        if (selected) {
            button.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(this, R.color.primary_green)));
            button.setTextColor(ContextCompat.getColor(this, R.color.card_white));
            button.setStrokeWidth(0);
            return;
        }
        button.setBackgroundTintList(ContextCompat.getColorStateList(this, R.color.btn_clear_to_green));
        button.setTextColor(ContextCompat.getColorStateList(this, R.color.btn_text_on_clear));
        button.setStrokeWidth((int) (getResources().getDisplayMetrics().density));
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
        loadPendingOrders();
    }

    private void loadPendingOrders() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            txtPendingCount.setText("0");
            return;
        }
        orders.getSellerOrders(new OrderRepository.OrdersCallback() {
            @Override
            public void onResult(List<Order> result) {
                if (isFinishing()) {
                    return;
                }
                txtPendingCount.setText(String.valueOf(SellerOrderMapper.pendingCount(result)));
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }
                Toast.makeText(
                        SellerDashboard.this,
                        error.getMessage() == null ? "Could not load pending orders." : error.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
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
                repairSoldListings(result);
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

    private void repairSoldListings(List<Listing> result) {
        orders.getSellerOrders(new OrderRepository.OrdersCallback() {
            @Override
            public void onResult(List<Order> sellerOrders) {
                if (isFinishing()) {
                    return;
                }
                List<String> soldListingIds = new ArrayList<>();
                for (Order order : sellerOrders) {
                    if (Order.STATUS_COMPLETED.equals(order.status)
                            && order.listingId != null
                            && !order.listingId.isEmpty()
                            && !soldListingIds.contains(order.listingId)) {
                        soldListingIds.add(order.listingId);
                    }
                }
                List<Listing> updated = new ArrayList<>();
                boolean changed = false;
                for (Listing listing : result) {
                    if (soldListingIds.contains(listing.id) && !"Sold".equals(listing.status)) {
                        listings.updateStatus(listing.id, "Sold", new ListingRepository.WriteCallback() {
                            @Override
                            public void onSuccess(String listingId) {
                            }

                            @Override
                            public void onError(Exception error) {
                            }
                        });
                        updated.add(copyWithStatus(listing, "Sold"));
                        changed = true;
                    } else {
                        updated.add(listing);
                    }
                }
                showListings(changed ? updated : result);
            }

            @Override
            public void onError(Exception error) {
                if (!isFinishing()) {
                    showListings(result);
                }
            }
        });
    }

    private Listing copyWithStatus(Listing listing, String status) {
        return new Listing(
                listing.id,
                listing.sellerId,
                listing.title,
                listing.price,
                status,
                listing.category,
                listing.condition,
                listing.description,
                listing.pickupArea,
                listing.pickupLat,
                listing.pickupLng,
                listing.pickupPlaceId,
                listing.imageUrls,
                listing.createdAtMillis,
                listing.reservationBuyerId,
                listing.reservationExpiresAtMillis
        );
    }

    private void showListings(List<Listing> result) {
        allListings.clear();
        allListings.addAll(result);
        renderListings();
    }

    private void renderListings() {
        int active = 0;
        for (Listing listing : allListings) {
            if ("Active".equals(listing.status)) {
                active++;
            }
        }
        txtActiveCount.setText(String.valueOf(active));
        List<Listing> visible = ListingFilters.apply(allListings, listingFilter);
        listingAdapter = new ListingAdapter(visible, listing -> {
            Intent intent = new Intent(this, EditProductActivity.class);
            intent.putExtra(Listing.EXTRA_ID, listing.id);
            startActivity(intent);
        });
        RecyclerView rvListings = findViewById(R.id.rvListings);
        rvListings.setAdapter(listingAdapter);
        txtEmptyListings.setText(emptyMessage());
        txtEmptyListings.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private String emptyMessage() {
        if (ListingFilters.PENDING.equals(listingFilter)) {
            return "You have no pending listings.";
        }
        if (ListingFilters.ACTIVE.equals(listingFilter)) {
            return "You have no active listings.";
        }
        if (ListingFilters.SOLD.equals(listingFilter)) {
            return "You have no sold listings.";
        }
        return "You have no listings yet.";
    }

    private String message(Exception error) {
        return error.getMessage() == null ? "Could not load listings." : error.getMessage();
    }
}
