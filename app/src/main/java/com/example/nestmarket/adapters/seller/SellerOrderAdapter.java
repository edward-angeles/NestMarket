package com.example.nestmarket.adapters.seller;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Order;
import com.example.nestmarket.data.models.SellerOrder;
import com.example.nestmarket.seller.orders.SellerOrderMapper;
import com.example.nestmarket.utils.ListingImages;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.List;

public class SellerOrderAdapter extends RecyclerView.Adapter<SellerOrderAdapter.Holder> {

    public interface Listener {
        void onOrderClick(SellerOrder order);

        void onContactBuyer(SellerOrder order);

        void onMarkReady(SellerOrder order);
    }

    private final List<SellerOrder> orders;
    private final Listener listener;

    public SellerOrderAdapter(List<SellerOrder> orders, Listener listener) {
        this.orders = orders;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_seller_order, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        SellerOrder order = orders.get(position);
        holder.txtOrderNumber.setText(order.orderNumber);
        holder.txtStatus.setText(order.status);
        holder.txtStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), statusColor(order.status))));
        holder.txtStatus.setTextColor(ContextCompat.getColor(
                holder.itemView.getContext(),
                Order.STATUS_CANCELLED.equals(order.status)
                        || Order.STATUS_COMPLETED.equals(order.status)
                        ? R.color.status_on_dark
                        : R.color.main_text));
        holder.txtReceived.setText(order.receivedAt);
        holder.txtItemName.setText(order.itemName);
        holder.txtPrice.setText(order.price);
        holder.txtBuyer.setText("Buyer: " + order.buyerName);
        ListingImages.load(holder.imgItem, order.imageUrl);
        holder.divider.setVisibility(position == orders.size() - 1 ? View.GONE : View.VISIBLE);
        holder.itemView.setOnClickListener(v -> listener.onOrderClick(order));
        holder.btnContact.setOnClickListener(v -> listener.onContactBuyer(order));

        if (SellerOrderMapper.canMarkReady(order.status)) {
            holder.btnReady.setVisibility(View.VISIBLE);
            holder.btnReady.setText("Mark ready for pickup");
            holder.btnReady.setOnClickListener(v -> listener.onMarkReady(order));
        } else if (SellerOrderMapper.canComplete(order.status)) {
            holder.btnReady.setVisibility(View.VISIBLE);
            holder.btnReady.setText("Mark completed");
            holder.btnReady.setOnClickListener(v -> listener.onMarkReady(order));
        } else {
            holder.btnReady.setVisibility(View.GONE);
            holder.btnReady.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return orders.size();
    }

    private int statusColor(String status) {
        if (Order.STATUS_PENDING.equals(status) || "New".equals(status)) {
            return R.color.status_active;
        }
        if (Order.STATUS_CONFIRMED.equals(status) || Order.STATUS_READY.equals(status)
                || "In progress".equals(status)) {
            return R.color.accent_green;
        }
        if (Order.STATUS_CANCELLED.equals(status)) {
            return R.color.status_cancelled;
        }
        return R.color.status_sold;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView txtOrderNumber;
        final TextView txtStatus;
        final TextView txtReceived;
        final TextView txtItemName;
        final TextView txtPrice;
        final TextView txtBuyer;
        final ShapeableImageView imgItem;
        final MaterialButton btnContact;
        final MaterialButton btnReady;
        final View divider;

        Holder(@NonNull View itemView) {
            super(itemView);
            txtOrderNumber = itemView.findViewById(R.id.txtOrderNumber);
            txtStatus = itemView.findViewById(R.id.txtStatus);
            txtReceived = itemView.findViewById(R.id.txtReceived);
            txtItemName = itemView.findViewById(R.id.txtItemName);
            txtPrice = itemView.findViewById(R.id.txtPrice);
            txtBuyer = itemView.findViewById(R.id.txtBuyer);
            imgItem = itemView.findViewById(R.id.imgItem);
            btnContact = itemView.findViewById(R.id.btnContact);
            btnReady = itemView.findViewById(R.id.btnReady);
            divider = itemView.findViewById(R.id.divider);
        }
    }
}
