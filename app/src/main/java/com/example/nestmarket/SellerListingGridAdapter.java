package com.example.nestmarket;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class SellerListingGridAdapter extends RecyclerView.Adapter<SellerListingGridAdapter.Holder> {

    public interface Listener {
        void onListingClick(Listing listing);
    }

    private final List<Listing> listings;
    private final Listener listener;

    public SellerListingGridAdapter(List<Listing> listings, Listener listener) {
        this.listings = listings;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_seller_listing_grid, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Listing listing = listings.get(position);
        holder.txtName.setText("Item name");
        holder.txtPrice.setText("Price");
        holder.txtStatus.setText(listing.status);
        holder.itemView.setOnClickListener(v -> listener.onListingClick(listing));
    }

    @Override
    public int getItemCount() {
        return listings.size();
    }

    static class Holder extends RecyclerView.ViewHolder {
        final TextView txtName;
        final TextView txtPrice;
        final TextView txtStatus;

        Holder(@NonNull View itemView) {
            super(itemView);
            txtName = itemView.findViewById(R.id.txtName);
            txtPrice = itemView.findViewById(R.id.txtPrice);
            txtStatus = itemView.findViewById(R.id.txtStatus);
        }
    }
}
