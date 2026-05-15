package com.lostfound.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Bundle;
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
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.List;

public class MapsActivity extends FragmentActivity
        implements OnMapReadyCallback {

    private GoogleMap mMap;

    private DatabaseHelper dbHelper;

    private FusedLocationProviderClient fusedLocationClient;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_maps);

        dbHelper = new DatabaseHelper(this);

        fusedLocationClient =
                LocationServices
                        .getFusedLocationProviderClient(this);

        SupportMapFragment mapFragment =
                (SupportMapFragment)
                        getSupportFragmentManager()
                                .findFragmentById(R.id.map);

        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {

        mMap = googleMap;

        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(
                    this,
                    new String[]{
                            Manifest.permission.ACCESS_FINE_LOCATION
                    },
                    100);

            return;
        }

        mMap.setMyLocationEnabled(true);

        fusedLocationClient
                .getLastLocation()
                .addOnSuccessListener(location -> {

                    if (location != null) {

                        double userLat =
                                location.getLatitude();

                        double userLng =
                                location.getLongitude();

                        LatLng current =
                                new LatLng(
                                        userLat,
                                        userLng
                                );

                        mMap.moveCamera(
                                CameraUpdateFactory
                                        .newLatLngZoom(
                                                current,
                                                11
                                        )
                        );

                        loadMarkers();
                    }
                });

        mMap.setOnMapLongClickListener(
                latLng -> {

                    mMap.addMarker(
                            new MarkerOptions()
                                    .position(latLng)
                                    .title("Selected Location")
                    );

                    Toast.makeText(
                            this,
                            "Location selected",
                            Toast.LENGTH_SHORT
                    ).show();
                }
        );
    }

    private void loadMarkers() {

        List<LostFoundItem> items =
                dbHelper.getAllItems();

        for (LostFoundItem item : items) {

            if(item.getLatitude()==0
                    && item.getLongitude()==0)
                continue;

            LatLng point =
                    new LatLng(
                            item.getLatitude(),
                            item.getLongitude()
                    );

            mMap.addMarker(
                    new MarkerOptions()
                            .position(point)
                            .title(item.getDescription())
            );
        }
    }

    @Override
    public void onRequestPermissionsResult(
            int requestCode,
            @NonNull String[] permissions,
            @NonNull int[] grantResults) {

        super.onRequestPermissionsResult(
                requestCode,
                permissions,
                grantResults
        );

        if(requestCode==100 &&
                grantResults.length>0 &&
                grantResults[0]==
                        PackageManager.PERMISSION_GRANTED){

            recreate();
        }
    }
}