package com.example.nestmarket.utils;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResult;

import com.example.nestmarket.R;
import com.example.nestmarket.data.models.Listing;
import com.example.nestmarket.data.models.PickupLocation;
import com.google.android.gms.maps.MapView;
import com.google.android.libraries.places.widget.PlaceAutocomplete;

public final class PickupAddressController {

    private final Activity activity;
    private final ListingMapHelper maps;
    private final TextView txtPickupAddress;
    private final MapView mapPickupPreview;

    private PickupLocation selected;

    public PickupAddressController(Activity activity, ListingMapHelper maps,
                                   TextView txtPickupAddress, MapView mapPickupPreview) {
        this.activity = activity;
        this.maps = maps;
        this.txtPickupAddress = txtPickupAddress;
        this.mapPickupPreview = mapPickupPreview;
    }

    public Intent searchIntent() {
        return CanadaAddressSearch.autocompleteIntent(activity);
    }

    public boolean canSearch() {
        if (!CanadaAddressSearch.hasApiKey()) {
            Toast.makeText(activity,
                    "Add a Maps API key in local.properties before searching addresses.",
                    Toast.LENGTH_LONG).show();
            return false;
        }
        return true;
    }

    public void onSearchResult(ActivityResult result) {
        if (result.getResultCode() == Activity.RESULT_CANCELED) {
            return;
        }
        if (CanadaAddressSearch.isError(result.getResultCode())) {
            String message = "Could not search addresses.";
            if (result.getData() != null) {
                try {
                    message = PlaceAutocomplete.getResultStatusFromIntent(result.getData())
                            .getStatusMessage();
                } catch (Exception ignored) {
                    // Keep the fallback message when Places does not return a status.
                }
            }
            Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
            return;
        }
        if (!CanadaAddressSearch.isSuccess(result.getResultCode())) {
            return;
        }

        CanadaAddressSearch.resolveSelection(activity, result.getData(),
                new CanadaAddressSearch.PlaceCallback() {
                    @Override
                    public void onPlace(PickupLocation location) {
                        if (!activity.isFinishing()) {
                            show(location);
                        }
                    }

                    @Override
                    public void onError(String message) {
                        if (!activity.isFinishing()) {
                            Toast.makeText(activity, message, Toast.LENGTH_LONG).show();
                        }
                    }
                });
    }

    public void restore(Listing listing) {
        if (listing == null) {
            return;
        }
        if (listing.hasPickupCoordinates()) {
            show(new PickupLocation(
                    listing.pickupArea,
                    listing.pickupLat,
                    listing.pickupLng,
                    listing.pickupPlaceId));
            return;
        }
        if (listing.pickupArea != null && !listing.pickupArea.trim().isEmpty()) {
            txtPickupAddress.setText(activity.getString(
                    R.string.pickup_previous_address, listing.pickupArea));
        }
    }

    public void restore(Bundle savedInstanceState) {
        if (savedInstanceState == null || !savedInstanceState.containsKey("pickupLat")) {
            return;
        }
        show(new PickupLocation(
                savedInstanceState.getString("pickupAddress", ""),
                savedInstanceState.getDouble("pickupLat"),
                savedInstanceState.getDouble("pickupLng"),
                savedInstanceState.getString("pickupPlaceId", "")));
    }

    public void save(Bundle outState) {
        if (selected == null) {
            return;
        }
        outState.putString("pickupAddress", selected.address);
        outState.putDouble("pickupLat", selected.latitude);
        outState.putDouble("pickupLng", selected.longitude);
        outState.putString("pickupPlaceId", selected.placeId);
    }

    public boolean hasSelection() {
        return selected != null && selected.isComplete();
    }

    public PickupLocation getSelected() {
        return selected;
    }

    private void show(PickupLocation location) {
        selected = location;
        txtPickupAddress.setText(location.address);
        mapPickupPreview.setVisibility(View.VISIBLE);
        maps.showPin(mapPickupPreview, location.latitude, location.longitude,
                location.address, false);
    }
}
