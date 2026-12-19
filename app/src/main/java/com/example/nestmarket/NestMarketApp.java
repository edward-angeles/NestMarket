
package com.example.nestmarket;

import android.app.Application;
import android.text.TextUtils;
import android.util.Log;

import com.google.android.libraries.places.api.Places;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
/**
 * Initializes the NestMarket application.
 * Firebase connects to the configured Firebase project
 * instead of local emulators.
 */
public class
NestMarketApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        FirebaseOptions options = FirebaseApp.getInstance().getOptions();

        Log.d("FIREBASE_DEBUG",
                "Project ID: " + options.getProjectId());

        Log.d("FIREBASE_DEBUG",
                "Application ID: " + options.getApplicationId());

        // Firebase services use the project configured in google-services.json.
        Log.d("NESTMARKET_APP", "Connected to Firebase project configuration");

        String mapsApiKey = BuildConfig.MAPS_API_KEY;
        if (TextUtils.isEmpty(mapsApiKey)) {
            Log.w("NESTMARKET_APP", "MAPS_API_KEY is missing from local.properties");
        } else if (!Places.isInitialized()) {
            Places.initializeWithNewPlacesApiEnabled(getApplicationContext(), mapsApiKey);
        }
    }
}
