package com.lostfound.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Geocoder;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.FragmentActivity;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.CircleOptions;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class MapsActivity extends FragmentActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private DatabaseHelper dbHelper;
    private FusedLocationProviderClient fusedLocationClient;

    // UI for radius filter (only shown in browse mode)
    private SeekBar seekBarRadius;
    private TextView tvRadiusLabel;
    private Button btnApplyRadius;

    private double userLat = 0;
    private double userLng = 0;
    private int radiusKm = 10;

    private boolean pickMode = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_maps);

        pickMode = getIntent().getBooleanExtra("pick_mode", false);

        dbHelper = new DatabaseHelper(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Radius controls (only visible in browse mode)
        seekBarRadius = findViewById(R.id.seekbar_radius);
        tvRadiusLabel = findViewById(R.id.tv_radius_label);
        btnApplyRadius = findViewById(R.id.btn_apply_radius);

        if (pickMode) {
            // Hide radius controls in pick mode
            seekBarRadius.setVisibility(View.GONE);
            tvRadiusLabel.setVisibility(View.GONE);
            btnApplyRadius.setVisibility(View.GONE);
            Toast.makeText(this, "Long-press the map to select a location", Toast.LENGTH_LONG).show();
        } else {
            // Set up radius seekbar (1–50 km)
            seekBarRadius.setMax(49); // 0 = 1 km, 49 = 50 km
            seekBarRadius.setProgress(radiusKm - 1);
            tvRadiusLabel.setText("Radius: " + radiusKm + " km");

            seekBarRadius.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
                @Override
                public void onProgressChanged(SeekBar s, int progress, boolean fromUser) {
                    radiusKm = progress + 1;
                    tvRadiusLabel.setText("Radius: " + radiusKm + " km");
                }
                @Override public void onStartTrackingTouch(SeekBar s) {}
                @Override public void onStopTrackingTouch(SeekBar s) {}
            });

            btnApplyRadius.setOnClickListener(v -> {
                mMap.clear();
                drawRadiusCircle();
                loadMarkersWithinRadius();
            });
        }

        SupportMapFragment mapFragment =
                (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;

        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 100);
            return;
        }

        mMap.setMyLocationEnabled(true);

        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                userLat = location.getLatitude();
                userLng = location.getLongitude();
                LatLng current = new LatLng(userLat, userLng);
                mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(current, 12));

                if (!pickMode) {
                    drawRadiusCircle();
                    loadMarkersWithinRadius();
                }
            }
        });

        mMap.setOnMapLongClickListener(latLng -> {
            if (pickMode) {
                mMap.clear();
                mMap.addMarker(new MarkerOptions()
                        .position(latLng)
                        .title("Selected Location"));

                // Try to reverse geocode for a human-readable address
                String address = reverseGeocode(latLng);

                Intent resultIntent = new Intent();
                resultIntent.putExtra("lat", latLng.latitude);
                resultIntent.putExtra("lng", latLng.longitude);
                resultIntent.putExtra("address", address);
                setResult(RESULT_OK, resultIntent);
                finish();
            } else {
                mMap.addMarker(new MarkerOptions()
                        .position(latLng)
                        .title("Custom Pin"));
            }
        });
    }


    private void drawRadiusCircle() {
        if (userLat == 0 && userLng == 0) return;
        mMap.addCircle(new CircleOptions()
                .center(new LatLng(userLat, userLng))
                .radius(radiusKm * 1000.0) // metres
                .strokeColor(0xFF1565C0)
                .fillColor(0x221565C0)
                .strokeWidth(3));
    }


    private void loadMarkersWithinRadius() {
        List<LostFoundItem> items = dbHelper.getAllItems();
        int shown = 0;

        for (LostFoundItem item : items) {
            if (item.getLatitude() == 0 && item.getLongitude() == 0) continue;

            float distanceKm = distanceBetween(
                    userLat, userLng,
                    item.getLatitude(), item.getLongitude());

            if (distanceKm <= radiusKm) {
                LatLng point = new LatLng(item.getLatitude(), item.getLongitude());

                float colour = "Found".equals(item.getPostType())
                        ? BitmapDescriptorFactory.HUE_GREEN
                        : BitmapDescriptorFactory.HUE_RED;

                mMap.addMarker(new MarkerOptions()
                        .position(point)
                        .title(item.getPostType() + ": " + item.getDescription())
                        .snippet( item.getLocation() + "  |  " + item.getCategory())
                        .icon(BitmapDescriptorFactory.defaultMarker(colour)));
                shown++;
            }
        }

        Toast.makeText(this, shown + " item(s) within " + radiusKm + " km", Toast.LENGTH_SHORT).show();
    }


    private float distanceBetween(double lat1, double lng1, double lat2, double lng2) {
        float[] results = new float[1];
        android.location.Location.distanceBetween(lat1, lng1, lat2, lng2, results);
        return results[0] / 1000f; // convert metres → km
    }


    private String reverseGeocode(LatLng latLng) {
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<android.location.Address> addresses =
                    geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1);
            if (addresses != null && !addresses.isEmpty()) {
                android.location.Address addr = addresses.get(0);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i <= addr.getMaxAddressLineIndex(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(addr.getAddressLine(i));
                }
                return sb.toString();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return latLng.latitude + ", " + latLng.longitude;
    }


    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 100 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            recreate();
        }
    }
}