
package com.example.nestmarket.buyer.checkout;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.repositories.CartRepository;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.functions.HttpsCallableResult;

import com.stripe.android.PaymentConfiguration;
import com.stripe.android.paymentsheet.PaymentSheet;
import com.stripe.android.paymentsheet.PaymentSheetResult;

import java.util.Map;
/**
 * Displays the buyer's checkout summary.
 * Retrieves cart listings from Firestore and calculates the order total.
 */
public class CheckoutActivity extends AppCompatActivity {

    // Repository used to retrieve the buyer's cart.
    private final CartRepository cart = new CartRepository();

    // Stripe PaymentSheet used to display and confirm the payment.
    private PaymentSheet paymentSheet;

    // Firebase Functions instance for communicating with the payment backend.
    private final FirebaseFunctions functions =
            FirebaseFunctions.getInstance("northamerica-northeast1");


    // Layout and TextViews connected to the checkout XML.
    private LinearLayout layoutCheckoutItems;
    private TextView txtPickupInformation;
    private TextView txtCheckoutSubtotal;
    private TextView txtCheckoutTotal;
    private Button btnContinuePayment;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Initialize Stripe using the publishable test key.
        PaymentConfiguration.init(
                getApplicationContext(),
                getString(R.string.stripe_publishable_key)
        );

// Initialize the Stripe PaymentSheet callback.
        paymentSheet = new PaymentSheet(
                this,
                this::onPaymentSheetResult
        );

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_checkout);

        // Handle system bar spacing.
        ViewCompat.setOnApplyWindowInsetsListener(
                findViewById(R.id.main),
                (v, insets) -> {
                    Insets systemBars = insets.getInsets(
                            WindowInsetsCompat.Type.systemBars()
                    );

                    v.setPadding(
                            systemBars.left,
                            systemBars.top,
                            systemBars.right,
                            systemBars.bottom
                    );

                    return insets;
                }
        );

        // Connect the XML views.
        layoutCheckoutItems = findViewById(R.id.layoutCheckoutItems);
        txtPickupInformation = findViewById(R.id.txtPickupInformation);
        txtCheckoutSubtotal = findViewById(R.id.txtCheckoutSubtotal);
        txtCheckoutTotal = findViewById(R.id.txtCheckoutTotal);
        btnContinuePayment = findViewById(R.id.btnContinuePayment);

        // Load the buyer's cart.
        loadCheckoutItems();


        // Start the Stripe checkout process.
        btnContinuePayment.setOnClickListener(v -> startPayment());
    }

    /**
     * Retrieves the buyer's cart and displays the checkout information.
     */
    private void loadCheckoutItems() {

        cart.getCart(new CartRepository.CartListCallback() {

            @Override
            public void onResult(List<Listing> cartListings) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                // Clear previous items before displaying the cart.
                layoutCheckoutItems.removeAllViews();

                if (cartListings.isEmpty()) {

                    addEmptyCartMessage();

                    txtPickupInformation.setText(
                            "No pickup information available."
                    );

                    updateTotals(0);
                    btnContinuePayment.setEnabled(false);

                    return;
                }

                btnContinuePayment.setEnabled(true);

                double subtotal = 0;

                // Store unique pickup locations.
                Set<String> pickupLocations = new LinkedHashSet<>();

                for (Listing listing : cartListings) {

                    addCheckoutItem(listing);

                    subtotal += getNumericPrice(
                            listing.displayPrice()
                    );

                    if (listing.pickupArea != null
                            && !listing.pickupArea.trim().isEmpty()) {

                        pickupLocations.add(listing.pickupArea);
                    }
                }

                // Display all pickup locations.
                if (pickupLocations.isEmpty()) {

                    txtPickupInformation.setText(
                            "Pickup information is not available."
                    );

                } else {

                    StringBuilder pickupText = new StringBuilder();

                    for (String location : pickupLocations) {

                        if (pickupText.length() > 0) {
                            pickupText.append("\n");
                        }

                        pickupText.append("• ").append(location);
                    }

                    txtPickupInformation.setText(pickupText.toString());
                }

                // Update the order price breakdown.
                updateTotals(subtotal);
            }

            @Override
            public void onError(Exception error) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                Toast.makeText(
                        CheckoutActivity.this,
                        "Could not load checkout information.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }

    /**
     * Creates and displays a row for one checkout product.
     */
    private void addCheckoutItem(Listing listing) {

        LinearLayout itemLayout = new LinearLayout(this);

        itemLayout.setOrientation(LinearLayout.VERTICAL);
        itemLayout.setPadding(16, 16, 16, 16);
        itemLayout.setBackgroundColor(0xFFFFFFFF);

        LinearLayout.LayoutParams itemParams =
                new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                );

        itemParams.setMargins(0, 0, 0, 12);

        itemLayout.setLayoutParams(itemParams);

        // Product name.
        TextView txtName = new TextView(this);

        txtName.setText(listing.title);
        txtName.setTextSize(16);
        txtName.setTextColor(0xFF26352C);
        txtName.setTypeface(null, android.graphics.Typeface.BOLD);

        // Product price.
        TextView txtPrice = new TextView(this);

        txtPrice.setText(listing.displayPrice());
        txtPrice.setTextSize(14);
        txtPrice.setTextColor(0xFF666666);

        // Add product information to the item layout.
        itemLayout.addView(txtName);
        itemLayout.addView(txtPrice);

        layoutCheckoutItems.addView(itemLayout);
    }

    /**
     * Displays a message when the buyer's cart is empty.
     */
    private void addEmptyCartMessage() {

        TextView txtEmpty = new TextView(this);

        txtEmpty.setText("Your cart is empty.");
        txtEmpty.setTextSize(16);
        txtEmpty.setTextColor(0xFF666666);
        txtEmpty.setPadding(12, 20, 12, 20);

        layoutCheckoutItems.addView(txtEmpty);
    }

    /**
     * Updates the subtotal and estimated total.
     */
    private void updateTotals(double subtotal) {

        String formattedTotal = String.format(
                Locale.CANADA,
                "$%.2f",
                subtotal
        );

        txtCheckoutSubtotal.setText(formattedTotal);
        txtCheckoutTotal.setText(formattedTotal);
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

    // Requests a PaymentIntent from the Firebase Cloud Function.
    private void startPayment() {

        btnContinuePayment.setEnabled(false);

        functions
                .getHttpsCallable("createPaymentIntent")
                .call()
                .addOnSuccessListener(result -> {

                    // Retrieve the response returned by the Cloud Function.
                    Map<String, Object> response =
                            (Map<String, Object>) result.getData();

                    String clientSecret =
                            (String) response.get("clientSecret");

                    if (clientSecret == null || clientSecret.isEmpty()) {

                        btnContinuePayment.setEnabled(true);

                        Toast.makeText(
                                this,
                                "Unable to initialize payment.",
                                Toast.LENGTH_LONG
                        ).show();

                        return;
                    }

                    // Open Stripe's payment interface.
                    PaymentSheet.Configuration configuration =
                            new PaymentSheet.Configuration.Builder("NestMarket")
                                    .build();

                    paymentSheet.presentWithPaymentIntent(
                            clientSecret,
                            configuration
                    );
                })
                .addOnFailureListener(error -> {

                    btnContinuePayment.setEnabled(true);

                    Toast.makeText(
                            this,
                            "Could not initialize payment: "
                                    + error.getLocalizedMessage(),
                            Toast.LENGTH_LONG
                    ).show();
                });
    }

    // Handles the result returned by Stripe PaymentSheet.
    private void onPaymentSheetResult(PaymentSheetResult result) {

        if (result instanceof PaymentSheetResult.Completed) {

            Toast.makeText(
                    this,
                    "Payment completed. Confirming your order...",
                    Toast.LENGTH_LONG
            ).show();

        } else if (result instanceof PaymentSheetResult.Canceled) {

            Toast.makeText(
                    this,
                    "Payment canceled.",
                    Toast.LENGTH_SHORT
            ).show();

        } else if (result instanceof PaymentSheetResult.Failed) {

            Toast.makeText(
                    this,
                    "Payment failed. Please try again.",
                    Toast.LENGTH_LONG
            ).show();
        }
    }
}
