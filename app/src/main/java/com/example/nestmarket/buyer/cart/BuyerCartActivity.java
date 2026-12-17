
package com.example.nestmarket.buyer.cart;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.repositories.CartRepository;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.utils.ListingImages;

import java.util.List;
import android.content.Intent;
import android.widget.Button;

import com.example.nestmarket.buyer.checkout.CheckoutActivity;
public class BuyerCartActivity extends AppCompatActivity {

    private final CartRepository cart = new CartRepository();
    private final ListingRepository listings = new ListingRepository();

    private LinearLayout layoutCartItems;
    private Button btnContinueCheckout;
    private TextView txtEmptyCart;
    private TextView txtCartSubtotal;
    private TextView txtCartTotal;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_buyer_cart);

        // Return to the previous screen.
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Connect the XML views.
        layoutCartItems = findViewById(R.id.layoutCartItems);
        txtEmptyCart = findViewById(R.id.txtEmptyCart);
        txtCartSubtotal = findViewById(R.id.txtCartSubtotal);
        txtCartTotal = findViewById(R.id.txtCartTotal);

        // Connect the checkout button.
        btnContinueCheckout = findViewById(R.id.btnContinueCheckout);

// Open the checkout screen when the buyer continues.
        btnContinueCheckout.setOnClickListener(v -> {
            Intent intent = new Intent(
                    BuyerCartActivity.this,
                    CheckoutActivity.class
            );
            startActivity(intent);
        });
    }

    /**
     * Retrieves and displays the buyer's cart products.
     */
    private void loadCart() {

        cart.getCart(new CartRepository.CartListCallback() {

            @Override
            public void onResult(List<Listing> cartListings) {

                if (isFinishing()) {
                    return;
                }

                layoutCartItems.removeAllViews();

                if (cartListings.isEmpty()) {
                    txtEmptyCart.setVisibility(View.VISIBLE);
                    btnContinueCheckout.setEnabled(false);
                    updateTotals(0);
                    return;
                }

                txtEmptyCart.setVisibility(View.GONE);
                btnContinueCheckout.setEnabled(true);

                double subtotal = 0;

                for (Listing listing : cartListings) {

                    addCartItem(listing);
                    subtotal += getNumericPrice(listing.displayPrice());
                }

                updateTotals(subtotal);
            }

            @Override
            public void onError(Exception error) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                // Clear stale cart items when loading fails.
                layoutCartItems.removeAllViews();

                // Display an error message instead of outdated cart data.
                txtEmptyCart.setText("Could not load your cart. Please try again.");
                txtEmptyCart.setVisibility(View.VISIBLE);

                // Prevent checkout when cart data is unavailable.
                btnContinueCheckout.setEnabled(false);

                // Reset totals.
                updateTotals(0);

                Toast.makeText(
                        BuyerCartActivity.this,
                        "Could not load your cart.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    /**
     * Inflates one cart item and displays its information.
     */
    private void addCartItem(Listing listing) {

        View itemView = LayoutInflater.from(this).inflate(
                R.layout.item_buyer_cart,
                layoutCartItems,
                false
        );

        TextView txtName = itemView.findViewById(R.id.txtCartProductName);
        TextView txtSeller = itemView.findViewById(R.id.txtCartSeller);
        TextView txtPrice = itemView.findViewById(R.id.txtCartProductPrice);
        TextView txtItemTotal = itemView.findViewById(R.id.txtCartItemTotal);
        TextView btnRemove = itemView.findViewById(R.id.btnRemoveCartItem);

        android.widget.ImageView imgProduct =
                itemView.findViewById(R.id.imgCartProduct);

        txtName.setText(listing.title);
        txtPrice.setText(listing.displayPrice());

        // There are no quantity controls, so item total equals product price.
        txtItemTotal.setText(listing.displayPrice());

        ListingImages.load(imgProduct, listing.firstImageUrl());

        // Retrieve the seller's display name.
        listings.sellerName(listing.sellerId, name -> {

            if (isFinishing()) {
                return;
            }

            String sellerName = name == null || name.isEmpty()
                    ? "Seller"
                    : name;

            String location = listing.pickupArea == null
                    ? ""
                    : listing.pickupArea;

            txtSeller.setText(
                    location.isEmpty()
                            ? sellerName
                            : sellerName + " • " + location
            );
        });

        // Remove this product from the cart.
        btnRemove.setOnClickListener(v -> {
            // Prevent repeated removal requests while Firestore processes the action.
            btnRemove.setEnabled(false);

            cart.removeFromCart(
                    listing.id,
                    new CartRepository.ActionCallback() {

                        @Override
                        public void onSuccess() {
                            Toast.makeText(
                                    BuyerCartActivity.this,
                                    "Removed from cart.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            loadCart();
                        }

                        @Override
                        public void onError(Exception error) {
                            // Re-enable the button if removal fails.
                            btnRemove.setEnabled(true);
                            Toast.makeText(
                                    BuyerCartActivity.this,
                                    "Could not remove product.",
                                    Toast.LENGTH_SHORT
                            ).show();
                        }
                    }
            );
        });

        layoutCartItems.addView(itemView);
    }

    /**
     * Updates the subtotal and estimated total.
     */
    private void updateTotals(double subtotal) {

        String formattedTotal = String.format(
                java.util.Locale.CANADA,
                "$%.2f",
                subtotal
        );

        txtCartSubtotal.setText(formattedTotal);
        txtCartTotal.setText(formattedTotal);
    }

    /**
     * Converts a displayed price such as "$85.00" into a number.
     */
    private double getNumericPrice(String price) {

        if (price == null) {
            return 0;
        }

        try {
            return Double.parseDouble(
                    price.replace("$", "")
                            .replace(",", "")
                            .trim()
            );
        } catch (NumberFormatException error) {
            return 0;
        }
    }

    @Override
    protected void onResume() {
        super.onResume();

        if (layoutCartItems != null) {
            loadCart();
        }
    }
}
