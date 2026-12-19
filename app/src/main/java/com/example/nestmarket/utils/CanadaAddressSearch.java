package com.example.nestmarket.utils;

import android.content.Context;
import android.content.Intent;
import android.text.TextUtils;

import com.example.nestmarket.BuildConfig;
import com.example.nestmarket.data.models.PickupLocation;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.AddressComponent;
import com.google.android.libraries.places.api.model.AddressComponents;
import com.google.android.libraries.places.api.model.AutocompletePrediction;
import com.google.android.libraries.places.api.model.AutocompleteSessionToken;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.api.net.FetchPlaceRequest;
import com.google.android.libraries.places.api.net.PlacesClient;
import com.google.android.libraries.places.widget.PlaceAutocomplete;
import com.google.android.libraries.places.widget.PlaceAutocompleteActivity;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public final class CanadaAddressSearch {

    public static final String COUNTRY_CODE = "CA";

    public interface PlaceCallback {
        void onPlace(PickupLocation location);

        void onError(String message);
    }

    private CanadaAddressSearch() {
    }

    public static boolean hasApiKey() {
        return !TextUtils.isEmpty(BuildConfig.MAPS_API_KEY);
    }

    public static Intent autocompleteIntent(Context context) {
        return new PlaceAutocomplete.IntentBuilder()
                .setCountries(Collections.singletonList(COUNTRY_CODE))
                .setRegionCode(COUNTRY_CODE)
                .setTypesFilter(Collections.singletonList("geocode"))
                .build(context);
    }

    public static boolean isSuccess(int resultCode) {
        return resultCode == PlaceAutocompleteActivity.RESULT_OK;
    }

    public static boolean isError(int resultCode) {
        return resultCode == PlaceAutocompleteActivity.RESULT_ERROR;
    }

    public static void resolveSelection(Context context, Intent data, PlaceCallback callback) {
        if (data == null) {
            callback.onError("No address was selected.");
            return;
        }
        if (!Places.isInitialized()) {
            callback.onError("Address search is not ready. Add a Maps API key and try again.");
            return;
        }

        AutocompletePrediction prediction = PlaceAutocomplete.getPredictionFromIntent(data);
        if (prediction == null || TextUtils.isEmpty(prediction.getPlaceId())) {
            callback.onError("Could not read the selected address.");
            return;
        }

        AutocompleteSessionToken sessionToken = PlaceAutocomplete.getSessionTokenFromIntent(data);
        List<Place.Field> fields = Arrays.asList(
                Place.Field.ID,
                Place.Field.FORMATTED_ADDRESS,
                Place.Field.LOCATION,
                Place.Field.ADDRESS_COMPONENTS
        );
        FetchPlaceRequest.Builder requestBuilder =
                FetchPlaceRequest.builder(prediction.getPlaceId(), fields);
        if (sessionToken != null) {
            requestBuilder.setSessionToken(sessionToken);
        }

        PlacesClient placesClient = Places.createClient(context);
        placesClient.fetchPlace(requestBuilder.build())
                .addOnSuccessListener(response -> {
                    Place place = response.getPlace();
                    PickupLocation location = fromPlace(place);
                    if (location == null) {
                        callback.onError("Choose a real street address in Canada.");
                        return;
                    }
                    if (!isCanada(place)) {
                        callback.onError("Pickup addresses must be in Canada.");
                        return;
                    }
                    callback.onPlace(location);
                })
                .addOnFailureListener(error -> {
                    String message = error.getMessage() == null
                            ? "Could not load that address."
                            : error.getMessage();
                    callback.onError(message);
                });
    }

    static PickupLocation fromPlace(Place place) {
        if (place == null) {
            return null;
        }
        String address = place.getFormattedAddress();
        LatLng latLng = place.getLocation();
        if (TextUtils.isEmpty(address) || latLng == null) {
            return null;
        }
        return new PickupLocation(address, latLng.latitude, latLng.longitude, place.getId());
    }

    static boolean isCanada(Place place) {
        if (place == null) {
            return false;
        }
        AddressComponents components = place.getAddressComponents();
        if (components == null) {
            return false;
        }
        for (AddressComponent component : components.asList()) {
            if (component.getTypes() != null
                    && component.getTypes().contains("country")
                    && isCanadaCountryCode(component.getShortName())) {
                return true;
            }
        }
        return false;
    }

    public static boolean isCanadaCountryCode(String shortName) {
        return COUNTRY_CODE.equalsIgnoreCase(shortName);
    }
}
