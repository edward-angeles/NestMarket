
package com.example.nestmarket.buyer.products;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import com.example.nestmarket.data.repositories.CartRepository;
import com.google.android.gms.maps.MapView;
import com.google.firebase.auth.FirebaseAuth;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.repositories.FavoritesRepository;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.utils.ListingImages;
import com.example.nestmarket.utils.ListingMapHelper;

public class ProductDetailActivity extends AppCompatActivity {

    private final ListingRepository listings = new ListingRepository();
    private final FavoritesRepository favorites = new FavoritesRepository();
    private final CartRepository cart = new CartRepository();
    private final ListingMapHelper maps = new ListingMapHelper();

    private Listing currentListing;
    private boolean isFavorite = false;

    private ImageView btnFavorite;
    private MapView mapPickup;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_product_detail);

        btnFavorite = findViewById(R.id.btnFavorite);
        mapPickup = findViewById(R.id.mapPickup);
        maps.create(mapPickup, savedInstanceState);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnAddToCart).setOnClickListener(v -> addToCart());
        findViewById(R.id.btnCopyAddress).setOnClickListener(v -> copyAddress());

        String listingId = getIntent().getStringExtra(Listing.EXTRA_ID);

        if (listingId == null || listingId.isEmpty()) {
            Toast.makeText(this, "Listing not found.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadListing(listingId);

        btnFavorite.setOnClickListener(v -> toggleFavorite());

    }

    /**
     * Loads the selected listing from Firestore.
     */
    private void loadListing(String listingId) {

        listings.get(listingId, new ListingRepository.ListingCallback() {
            @Override
            public void onResult(Listing listing) {
                if (isFinishing()) {
                    return;
                }

                currentListing = listing;

// Display the listing and update its purchase availability.
                show(listing);
                updateCartButtonState();
                checkFavoriteStatus();
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing()) {
                    return;
                }

                Toast.makeText(
                        ProductDetailActivity.this,
                        "Could not load this listing.",
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    /**
     * Displays listing information.
     */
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
        showPickupLocation(listing);

        ListingImages.load(imgProduct, listing.firstImageUrl());

        listings.sellerName(listing.sellerId, name -> {

            if (isFinishing() || name == null || name.isEmpty()) {
                return;
            }

            txtSellerName.setText(name);
            txtSellerInitial.setText(
                    name.substring(0, 1).toUpperCase()
            );
        });
    }

    private void showPickupLocation(Listing listing) {
        View pickupSection = findViewById(R.id.pickupLocationSection);
        TextView txtPickupAddress = findViewById(R.id.txtPickupAddress);

        if (listing.pickupArea == null || listing.pickupArea.trim().isEmpty()) {
            pickupSection.setVisibility(View.GONE);
            return;
        }

        pickupSection.setVisibility(View.VISIBLE);
        txtPickupAddress.setText(listing.pickupArea);

        if (listing.hasPickupCoordinates()) {
            mapPickup.setVisibility(View.VISIBLE);
            maps.showPin(mapPickup, listing.pickupLat, listing.pickupLng,
                    listing.pickupArea, true);
        } else {
            mapPickup.setVisibility(View.GONE);
        }
    }

    private void copyAddress() {
        if (currentListing == null || TextUtils.isEmpty(currentListing.pickupArea)) {
            Toast.makeText(this, "No address to copy.", Toast.LENGTH_SHORT).show();
            return;
        }
        ClipboardManager clipboard = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(ClipData.newPlainText("Pickup address", currentListing.pickupArea));
        Toast.makeText(this, R.string.address_copied, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onStart() {
        super.onStart();
        maps.onStart();
    }

    @Override
    protected void onResume() {
        super.onResume();
        maps.onResume();
    }

    @Override
    protected void onPause() {
        maps.onPause();
        super.onPause();
    }

    @Override
    protected void onStop() {
        maps.onStop();
        super.onStop();
    }

    @Override
    protected void onDestroy() {
        maps.onDestroy();
        super.onDestroy();
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        maps.onLowMemory();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        maps.onSaveInstanceState(outState);
    }



    /**
     * Enables or disables Add to Cart based on the latest listing status
     * and whether another buyer currently has a reservation.
     */
    private void updateCartButtonState() {

        android.view.View btnAddToCart = findViewById(R.id.btnAddToCart);

        if (currentListing == null) {
            btnAddToCart.setEnabled(false);
            return;
        }

        String buyerId = FirebaseAuth.getInstance().getCurrentUser() == null
                ? null
                : FirebaseAuth.getInstance().getCurrentUser().getUid();

        boolean isActive = "Active".equals(currentListing.status);

        boolean reservedByAnotherBuyer =
                currentListing.hasActiveReservation()
                        && !currentListing.reservationBuyerId.equals(buyerId);

        // Buyers can only add active, unreserved listings to their cart.
        btnAddToCart.setEnabled(isActive && !reservedByAnotherBuyer);
    }


    /**
     * Checks whether this listing is already saved.
     */
    private void checkFavoriteStatus() {

        if (currentListing == null || currentListing.id == null) {
            return;
        }

        favorites.isFavorite(currentListing.id, new FavoritesRepository.FavoriteCallback() {
            @Override
            public void onResult(boolean favorite) {
                if (isFinishing()) {
                    return;
                }

                isFavorite = favorite;
                updateFavoriteIcon();
            }

            @Override
            public void onError(Exception error) {
                Toast.makeText(
                        ProductDetailActivity.this,
                        error.getMessage(),
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    /**
     * Adds or removes the current listing from favorites.
     */
    private void toggleFavorite() {

        if (currentListing == null) {
            return;
        }

        if (isFavorite) {

            favorites.removeFavorite(
                    currentListing.id,
                    new FavoritesRepository.ActionCallback() {
                        @Override
                        public void onSuccess() {
                            isFavorite = false;
                            updateFavoriteIcon();

                            Toast.makeText(
                                    ProductDetailActivity.this,
                                    "Removed from favorites.",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                        @Override
                        public void onError(Exception error) {
                            showFavoriteError(error);
                        }
                    }
            );

        } else {

            favorites.addFavorite(
                    currentListing,
                    new FavoritesRepository.ActionCallback() {
                        @Override
                        public void onSuccess() {
                            isFavorite = true;
                            updateFavoriteIcon();

                            Toast.makeText(
                                    ProductDetailActivity.this,
                                    "Added to favorites!",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }

                        @Override
                        public void onError(Exception error) {
                            showFavoriteError(error);
                        }
                    }
            );
        }
    }

    /**
     * Updates the heart icon depending on favorite status.
     */
    private void updateFavoriteIcon() {

        btnFavorite.setImageResource(
                isFavorite
                        ? R.drawable.ic_favorite_filled
                        : R.drawable.ic_favorite
        );
    }

    private void showFavoriteError(Exception error) {

        String message = error.getMessage() == null
                ? "Could not update favorites."
                : error.getMessage();

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_SHORT
        ).show();
    }

    /**
     * Adds the currently displayed listing to the buyer's cart.
     */
    private void addToCart() {

        if (currentListing == null) {
            Toast.makeText(
                    this,
                    "Please wait for the product to load.",
                    Toast.LENGTH_SHORT
            ).show();
            return;
        }
        // Prevent duplicate cart requests while Firestore is processing.
        android.view.View btnAddToCart = findViewById(R.id.btnAddToCart);
        btnAddToCart.setEnabled(false);

        cart.addToCart(
                currentListing,
                new CartRepository.ActionCallback() {

                    @Override
                    public void onSuccess() {
                        // Recheck listing availability after the request completes.
                        updateCartButtonState();
                        Toast.makeText(
                                ProductDetailActivity.this,
                                "Added to cart!",
                                Toast.LENGTH_SHORT
                        ).show();
                    }

                    @Override
                    public void onError(Exception error) {
                        // Recheck listing availability after the request fails.
                        updateCartButtonState();
                        String message = error.getMessage() == null
                                ? "Could not add product to cart."
                                : error.getMessage();

                        Toast.makeText(
                                ProductDetailActivity.this,
                                message,
                                Toast.LENGTH_SHORT
                        ).show();
                    }
                }
        );
    }

}
