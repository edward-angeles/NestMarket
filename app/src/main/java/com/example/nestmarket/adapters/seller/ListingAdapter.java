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
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.utils.ListingImages;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.imageview.ShapeableImageView;

import java.util.List;

public class ListingAdapter extends RecyclerView.Adapter<ListingAdapter.Holder> {

    public interface OnEditListener {
        void onEdit(Listing listing);
    }

    private final List<Listing> listings;
    private final OnEditListener listener;

    public ListingAdapter(List<Listing> listings, OnEditListener listener) {
        this.listings = listings;
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_seller_listing, parent, false);
        return new Holder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        Listing listing = listings.get(position);
        holder.txtName.setText(listing.title);
        holder.txtPrice.setText(listing.displayPrice());
        holder.txtStatus.setText(listing.status);
        ListingImages.load(holder.imgListing, listing.firstImageUrl());
        holder.txtStatus.setBackgroundTintList(ColorStateList.valueOf(
                ContextCompat.getColor(holder.itemView.getContext(), statusColor(listing.status))));
        holder.txtStatus.setTextColor(ContextCompat.getColor(
                holder.itemView.getContext(),
                "Sold".equals(listing.status) || "Active".equals(listing.status)
                        ? R.color.status_on_dark
                        : R.color.main_text));
        holder.divider.setVisibility(position == listings.size() - 1 ? View.GONE : View.VISIBLE);
        holder.btnEdit.setOnClickListener(v -> listener.onEdit(listing));
    }

    @Override
    public int getItemCount() {
        return listings.size();
    }

    private int statusColor(String status) {
        if ("Active".equals(status)) {
            return R.color.status_active;
        }
        if ("Sold".equals(status)) {
            return R.color.status_sold;
        }
        return R.color.status_pending;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ShapeableImageView imgListing;
        final TextView txtName;
        final TextView txtPrice;
        final TextView txtStatus;
        final MaterialButton btnEdit;
        final View divider;

        Holder(@NonNull View itemView) {
            super(itemView);
            imgListing = itemView.findViewById(R.id.imgListing);
            txtName = itemView.findViewById(R.id.txtName);
            txtPrice = itemView.findViewById(R.id.txtPrice);
            txtStatus = itemView.findViewById(R.id.txtStatus);
            btnEdit = itemView.findViewById(R.id.btnEdit);
            divider = itemView.findViewById(R.id.divider);
        }
    }
}
