package com.example.nestmarket.seller.orders;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Order;
import com.example.nestmarket.data.models.SellerOrder;
import com.example.nestmarket.data.repositories.ListingRepository;
import com.example.nestmarket.data.repositories.OrderRepository;
import com.example.nestmarket.adapters.seller.SellerOrderAdapter;

import java.util.ArrayList;
import java.util.List;

public class SellerOrdersActivity extends AppCompatActivity implements SellerOrderAdapter.Listener {

    public static final String EXTRA_PENDING_ONLY = "pendingOnly";

    private final SellerOrderLoader loader = new SellerOrderLoader();
    private final OrderRepository orders = new OrderRepository();
    private final ListingRepository listings = new ListingRepository();
    private final List<SellerOrder> visibleOrders = new ArrayList<>();

    private SellerOrderAdapter adapter;
    private TextView txtOrdersTitle;
    private TextView txtEmptyOrders;
    private boolean pendingOnly;
    private boolean updating;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_seller_orders);
        applyScreenInsets(findViewById(R.id.sellerOrders));

        pendingOnly = getIntent().getBooleanExtra(EXTRA_PENDING_ONLY, false);
        txtOrdersTitle = findViewById(R.id.txtOrdersTitle);
        txtEmptyOrders = findViewById(R.id.txtEmptyOrders);
        txtOrdersTitle.setText(pendingOnly ? "Pending orders" : "Orders to fulfill");
        txtEmptyOrders.setText(pendingOnly
                ? "You have no pending orders."
                : "You have no orders yet.");

        RecyclerView rvOrders = findViewById(R.id.rvOrders);
        rvOrders.setLayoutManager(new LinearLayoutManager(this));
        adapter = new SellerOrderAdapter(visibleOrders, this);
        rvOrders.setAdapter(adapter);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrders();
    }

    private void loadOrders() {
        loader.loadSellerOrders(pendingOnly, new SellerOrderLoader.ListCallback() {
            @Override
            public void onResult(List<SellerOrder> result) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                visibleOrders.clear();
                visibleOrders.addAll(result);
                adapter.notifyDataSetChanged();
                txtEmptyOrders.setVisibility(visibleOrders.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(Exception error) {
                if (isFinishing() || isDestroyed()) {
                    return;
                }
                visibleOrders.clear();
                adapter.notifyDataSetChanged();
                txtEmptyOrders.setVisibility(View.VISIBLE);
                txtEmptyOrders.setText("Unable to load your orders. Please try again.");
                Toast.makeText(
                        SellerOrdersActivity.this,
                        message(error, "Could not load your orders."),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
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
    public void onOrderClick(SellerOrder order) {
        Intent intent = new Intent(this, OrderDetailsActivity.class);
        order.putInto(intent);
        startActivity(intent);
    }

    @Override
    public void onContactBuyer(SellerOrder order) {
        contactBuyer(order);
    }

    @Override
    public void onMarkReady(SellerOrder order) {
        if (SellerOrderMapper.canMarkReady(order.status)) {
            updateStatus(order, Order.STATUS_READY, "Order marked ready for pickup.");
            return;
        }
        if (SellerOrderMapper.canComplete(order.status)) {
            updateStatus(order, Order.STATUS_COMPLETED, "Order marked completed.");
        }
    }

    private void updateStatus(SellerOrder order, String newStatus, String successMessage) {
        if (updating) {
            return;
        }
        updating = true;
        orders.updateOrderStatus(order.orderId, newStatus, new OrderRepository.ActionCallback() {
            @Override
            public void onSuccess() {
                listings.updateStatus(
                        order.listingId,
                        SellerOrderMapper.listingStatusAfter(newStatus),
                        new ListingRepository.WriteCallback() {
                            @Override
                            public void onSuccess(String listingId) {
                                updating = false;
                                if (isFinishing()) {
                                    return;
                                }
                                Toast.makeText(SellerOrdersActivity.this, successMessage, Toast.LENGTH_SHORT).show();
                                loadOrders();
                            }

                            @Override
                            public void onError(Exception error) {
                                updating = false;
                                if (isFinishing()) {
                                    return;
                                }
                                Toast.makeText(
                                        SellerOrdersActivity.this,
                                        successMessage,
                                        Toast.LENGTH_SHORT
                                ).show();
                                loadOrders();
                            }
                        }
                );
            }

            @Override
            public void onError(Exception error) {
                updating = false;
                if (isFinishing()) {
                    return;
                }
                Toast.makeText(
                        SellerOrdersActivity.this,
                        message(error, "Could not update this order."),
                        Toast.LENGTH_LONG
                ).show();
            }
        });
    }

    private void contactBuyer(SellerOrder order) {
        if (!order.buyerPhone.isEmpty()) {
            startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + order.buyerPhone)));
            return;
        }
        if (!order.buyerEmail.isEmpty()) {
            Intent email = new Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:" + order.buyerEmail));
            startActivity(Intent.createChooser(email, "Contact buyer"));
            return;
        }
        Toast.makeText(this, "No contact details are available for this buyer.", Toast.LENGTH_SHORT).show();
    }

    private String message(Exception error, String fallback) {
        return error.getMessage() == null ? fallback : error.getMessage();
    }
}
