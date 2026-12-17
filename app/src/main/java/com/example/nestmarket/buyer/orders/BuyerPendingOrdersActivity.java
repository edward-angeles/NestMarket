
package com.example.nestmarket.buyer.orders;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Order;
import com.example.nestmarket.data.repositories.OrderRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Displays the logged-in buyer's active orders.
 */
public class BuyerPendingOrdersActivity extends AppCompatActivity {

    private final OrderRepository orderRepository = new OrderRepository();

    private ListView lvOrders;
    private TextView txtEmptyOrders;
    private TextView txtOrdersCount;

    private final List<String> orderDetails = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_buyer_pending_orders);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        lvOrders = findViewById(R.id.lvOrders);
        txtEmptyOrders = findViewById(R.id.txtEmptyOrders);
        txtOrdersCount = findViewById(R.id.txtOrdersCount);

        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                orderDetails
        );

        lvOrders.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPendingOrders();
    }

    /**
     * Retrieves the buyer's orders and displays unfinished orders.
     */
    private void loadPendingOrders() {

        orderRepository.getBuyerOrders(new OrderRepository.OrdersCallback() {

            @Override
            public void onResult(List<Order> orders) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                orderDetails.clear();

                for (Order order : orders) {

                    // Completed and cancelled orders belong in history.
                    if (Order.STATUS_COMPLETED.equals(order.status)
                            || Order.STATUS_CANCELLED.equals(order.status)) {
                        continue;
                    }

                    String details =
                            order.listingTitle
                                    + "\nPrice: " + order.price
                                    + "\nStatus: " + order.status
                                    + "\nPayment: " + order.paymentStatus
                                    + "\nPickup: " + order.pickupArea;

                    orderDetails.add(details);
                }

                adapter.notifyDataSetChanged();

                txtOrdersCount.setText(
                        "Active orders (" + orderDetails.size() + ")"
                );

                txtEmptyOrders.setVisibility(
                        orderDetails.isEmpty() ? View.VISIBLE : View.GONE
                );

                lvOrders.setVisibility(
                        orderDetails.isEmpty() ? View.GONE : View.VISIBLE
                );
            }

            @Override
            public void onError(Exception error) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                orderDetails.clear();
                adapter.notifyDataSetChanged();

                txtOrdersCount.setText("Active orders (0)");
                lvOrders.setVisibility(View.GONE);
                txtEmptyOrders.setVisibility(View.VISIBLE);
                txtEmptyOrders.setText("Unable to load your orders. Please try again.");

                Toast.makeText(
                        BuyerPendingOrdersActivity.this,
                        "Could not load your orders.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }
}
