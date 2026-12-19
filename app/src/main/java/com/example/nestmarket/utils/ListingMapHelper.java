package com.example.nestmarket.utils;

import android.os.Bundle;
import android.view.MotionEvent;
import android.view.ViewParent;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.MapView;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.ArrayList;
import java.util.List;

public final class ListingMapHelper {

    private final List<MapView> mapViews = new ArrayList<>();

    public void create(MapView mapView, Bundle savedInstanceState) {
        if (mapView == null) {
            return;
        }
        mapView.onCreate(savedInstanceState);
        mapViews.add(mapView);
    }

    public void showPin(MapView mapView, double latitude, double longitude,
                        String title, boolean interactive) {
        if (mapView == null) {
            return;
        }
        if (interactive) {
            mapView.setOnTouchListener((view, event) -> {
                ViewParent parent = view.getParent();
                if (parent != null) {
                    parent.requestDisallowInterceptTouchEvent(
                            event.getAction() != MotionEvent.ACTION_UP
                                    && event.getAction() != MotionEvent.ACTION_CANCEL);
                }
                return false;
            });
        }
        mapView.getMapAsync(googleMap -> bindMap(googleMap, latitude, longitude, title, interactive));
    }

    public void onStart() {
        for (MapView mapView : mapViews) {
            mapView.onStart();
        }
    }

    public void onResume() {
        for (MapView mapView : mapViews) {
            mapView.onResume();
        }
    }

    public void onPause() {
        for (MapView mapView : mapViews) {
            mapView.onPause();
        }
    }

    public void onStop() {
        for (MapView mapView : mapViews) {
            mapView.onStop();
        }
    }

    public void onDestroy() {
        for (MapView mapView : mapViews) {
            mapView.onDestroy();
        }
        mapViews.clear();
    }

    public void onLowMemory() {
        for (MapView mapView : mapViews) {
            mapView.onLowMemory();
        }
    }

    public void onSaveInstanceState(Bundle outState) {
        for (MapView mapView : mapViews) {
            mapView.onSaveInstanceState(outState);
        }
    }

    private void bindMap(GoogleMap googleMap, double latitude, double longitude,
                         String title, boolean interactive) {
        LatLng point = new LatLng(latitude, longitude);
        googleMap.clear();
        googleMap.addMarker(new MarkerOptions().position(point).title(title));
        googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(point, 15f));
        googleMap.getUiSettings().setAllGesturesEnabled(interactive);
        googleMap.getUiSettings().setMapToolbarEnabled(false);
        googleMap.getUiSettings().setZoomControlsEnabled(interactive);
        googleMap.getUiSettings().setCompassEnabled(interactive);
    }
}
