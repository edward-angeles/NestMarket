package com.example.nestmarket;

import android.app.Application;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import android.content.pm.ApplicationInfo;
import java.net.HttpURLConnection;
import java.net.URL;

import android.util.Log;

public class NestMarketApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        Log.d("NESTMARKET_APP", "Application started");

        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {

            Log.d("NESTMARKET_APP", "Connecting to Firebase emulators");

            FirebaseAuth auth = FirebaseAuth.getInstance();
            auth.useEmulator("127.0.0.1", 9099);
            FirebaseFirestore.getInstance().useEmulator("127.0.0.1", 8080);

            Log.d("NESTMARKET_APP", "Firebase emulator configuration completed");
        }

        new Thread(() -> {
            try {
                URL url = new URL("http://10.0.2.2:9099/");
                HttpURLConnection connection =
                        (HttpURLConnection) url.openConnection();

                connection.setConnectTimeout(5000);
                connection.setReadTimeout(5000);

                Log.d("AUTH_NETWORK_TEST",
                        "HTTP response: " + connection.getResponseCode());

                connection.disconnect();

            } catch (Exception e) {
                Log.e("AUTH_NETWORK_TEST",
                        "Could not reach Auth emulator", e);
            }
        }).start();
    }

}
