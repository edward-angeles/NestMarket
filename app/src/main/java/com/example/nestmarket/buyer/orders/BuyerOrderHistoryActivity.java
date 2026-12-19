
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
 * Displays the logged-in buyer's completed and cancelled orders.
 */
public class BuyerOrderHistoryActivity extends AppCompatActivity {

    private final OrderRepository orderRepository = new OrderRepository();

    private ListView lvOrderHistory;
    private TextView txtHistoryCount;
    private TextView txtEmptyHistory;

    private final List<String> orderDetails = new ArrayList<>();
    private ArrayAdapter<String> adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_buyer_order_history);

        // Return to the previous screen.
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        lvOrderHistory = findViewById(R.id.lvOrderHistory);
        txtHistoryCount = findViewById(R.id.txtHistoryCount);
        txtEmptyHistory = findViewById(R.id.txtEmptyHistory);

        // Connect the order list to its adapter.
        adapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_list_item_1,
                orderDetails
        );

        lvOrderHistory.setAdapter(adapter);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadOrderHistory();
    }

    /**
     * Retrieves the buyer's orders and displays completed
     * or cancelled purchases.
     */
    private void loadOrderHistory() {

        orderRepository.getBuyerOrders(new OrderRepository.OrdersCallback() {

            @Override
            public void onResult(List<Order> orders) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                orderDetails.clear();

                for (Order order : orders) {

                    // Only completed and cancelled orders belong in history.
                    if (!Order.STATUS_COMPLETED.equals(order.status)
                            && !Order.STATUS_CANCELLED.equals(order.status)) {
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

                txtHistoryCount.setText(
                        "Past orders (" + orderDetails.size() + ")"
                );

                boolean isEmpty = orderDetails.isEmpty();

                txtEmptyHistory.setVisibility(
                        isEmpty ? View.VISIBLE : View.GONE
                );

                lvOrderHistory.setVisibility(
                        isEmpty ? View.GONE : View.VISIBLE
                );
            }

            @Override
            public void onError(Exception error) {

                if (isFinishing() || isDestroyed()) {
                    return;
                }

                orderDetails.clear();
                adapter.notifyDataSetChanged();

                txtHistoryCount.setText("Past orders (0)");
                lvOrderHistory.setVisibility(View.GONE);
                txtEmptyHistory.setVisibility(View.VISIBLE);
                txtEmptyHistory.setText(
                        "Unable to load your order history. Please try again."
                );

                Toast.makeText(
                        BuyerOrderHistoryActivity.this,
                        "Could not load order history.",
                        Toast.LENGTH_SHORT
                ).show();
            }
        });
    }
}
