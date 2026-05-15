package com.lostfound.app;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.RadioButton;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.libraries.places.api.Places;
import com.google.android.libraries.places.api.model.Place;
import com.google.android.libraries.places.widget.Autocomplete;
import com.google.android.libraries.places.widget.AutocompleteActivity;
import com.google.android.libraries.places.widget.model.AutocompleteActivityMode;

import android.location.Address;
import android.location.Geocoder;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class CreateAdvertActivity extends AppCompatActivity {

    private RadioButton rbLost;
    private RadioButton rbFound;

    private EditText etName;
    private EditText etPhone;
    private EditText etDescription;
    private EditText etDate;
    private EditText etLocation;

    private Spinner spinnerCategory;

    private ImageView ivPreview;

    private Button btnPickImage;
    private Button btnSave;
    private Button btnPickLocation;
    private Button btnCurrentLocation;

    private DatabaseHelper dbHelper;

    private String selectedImagePath = "";

    private String currentTimestamp = "";

    private double selectedLat = 0;
    private double selectedLng = 0;

    private FusedLocationProviderClient fusedLocationClient;

    private static final int AUTOCOMPLETE_REQUEST_CODE = 200;

    private final ActivityResultLauncher<Intent> imagePickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK
                                && result.getData() != null) {
                            Uri imageUri = result.getData().getData();
                            if (imageUri != null) {
                                try {
                                    getContentResolver().takePersistableUriPermission(
                                            imageUri,
                                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                                } catch (Exception e) {
                                    e.printStackTrace();
                                }
                                selectedImagePath = imageUri.toString();
                                ivPreview.setImageURI(null);
                                ivPreview.setImageURI(imageUri);
                                ivPreview.setVisibility(ImageView.VISIBLE);
                            }
                        }
                    });

    // AUTOCOMPLETE LAUNCHER
    private final ActivityResultLauncher<Intent> autocompleteLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {
                        if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                            Place place = Autocomplete.getPlaceFromIntent(result.getData());
                            etLocation.setText(place.getName() + ", " + place.getAddress());
                            if (place.getLatLng() != null) {
                                selectedLat = place.getLatLng().latitude;
                                selectedLng = place.getLatLng().longitude;
                            }
                        } else if (result.getResultCode() == AutocompleteActivity.RESULT_ERROR) {
                            Toast.makeText(this, "Autocomplete error", Toast.LENGTH_SHORT).show();
                        }
                    });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN);
        setContentView(R.layout.activity_create_advert);

        // INIT PLACES SDK (safe to call multiple times)
        if (!Places.isInitialized()) {
            Places.initialize(getApplicationContext(), getString(R.string.google_maps_key));
        }

        dbHelper = new DatabaseHelper(this);
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        initializeViews();

        currentTimestamp = new SimpleDateFormat(
                "dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());

        setupCategorySpinner();

        btnPickImage.setOnClickListener(v -> openImagePicker());

        btnSave.setOnClickListener(v -> saveAdvert());

        etLocation.setFocusable(false);
        etLocation.setClickable(true);
        etLocation.setOnClickListener(v -> openAutocomplete());

        btnPickLocation.setOnClickListener(v -> {
            Intent intent = new Intent(CreateAdvertActivity.this, MapsActivity.class);
            intent.putExtra("pick_mode", true);
            startActivityForResult(intent, 300);
        });

        btnCurrentLocation.setOnClickListener(v -> getCurrentLocation());

        setupActionBar();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        // Receive lat/lng back from MapsActivity when in pick_mode
        if (requestCode == 300 && resultCode == RESULT_OK && data != null) {
            selectedLat = data.getDoubleExtra("lat", 0);
            selectedLng = data.getDoubleExtra("lng", 0);
            String address = data.getStringExtra("address");
            if (address != null && !address.isEmpty()) {
                etLocation.setText(address);
            } else {
                etLocation.setText(selectedLat + ", " + selectedLng);
            }
        }
    }

    private void openAutocomplete() {
        List<Place.Field> fields = Arrays.asList(
                Place.Field.ID,
                Place.Field.NAME,
                Place.Field.ADDRESS,
                Place.Field.LAT_LNG
        );
        Intent intent = new Autocomplete.IntentBuilder(
                AutocompleteActivityMode.FULLSCREEN, fields)
                .build(this);
        autocompleteLauncher.launch(intent);
    }

    private void getCurrentLocation() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 101);
            return;
        }
        Toast.makeText(this, "Getting location…", Toast.LENGTH_SHORT).show();
        fusedLocationClient.getLastLocation().addOnSuccessListener(location -> {
            if (location != null) {
                selectedLat = location.getLatitude();
                selectedLng = location.getLongitude();
                // Reverse geocode to get a human-readable address
                String address = reverseGeocode(selectedLat, selectedLng);
                etLocation.setText(address);
                Toast.makeText(this, "Location captured", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Could not get location. Enable GPS and try again.", Toast.LENGTH_LONG).show();
            }
        });
    }

    private String reverseGeocode(double lat, double lng) {
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                StringBuilder sb = new StringBuilder();
                // Build a clean readable string: suburb, state, country
                if (addr.getSubLocality() != null) sb.append(addr.getSubLocality()).append(", ");
                if (addr.getLocality() != null) sb.append(addr.getLocality()).append(", ");
                if (addr.getAdminArea() != null) sb.append(addr.getAdminArea()).append(", ");
                if (addr.getCountryName() != null) sb.append(addr.getCountryName());
                if (sb.length() > 0) return sb.toString().replaceAll(", $", "");
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return String.format(Locale.getDefault(), "%.6f, %.6f", lat, lng);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode,
                                           String[] permissions,
                                           int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 101 && grantResults.length > 0
                && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            getCurrentLocation();
        }
    }

    private void initializeViews() {
        rbLost = findViewById(R.id.rb_lost);
        rbFound = findViewById(R.id.rb_found);
        etName = findViewById(R.id.et_name);
        etPhone = findViewById(R.id.et_phone);
        etDescription = findViewById(R.id.et_description);
        etDate = findViewById(R.id.et_date);
        etLocation = findViewById(R.id.et_location);
        spinnerCategory = findViewById(R.id.spinner_category);
        ivPreview = findViewById(R.id.iv_image_preview);
        btnPickImage = findViewById(R.id.btn_pick_image);
        btnSave = findViewById(R.id.btn_save);
        btnPickLocation = findViewById(R.id.btn_pick_location);
        btnCurrentLocation = findViewById(R.id.btn_current_location);
    }

    private void setupCategorySpinner() {
        String[] categories = {
                "Select Category", "Electronics", "Pets", "Wallets",
                "Keys", "Bags", "Clothing", "Documents", "Jewellery", "Other"
        };
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item, categories);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerCategory.setAdapter(adapter);
    }

    private void openImagePicker() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("image/*");
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        imagePickerLauncher.launch(intent);
    }

    private void saveAdvert() {
        String name = etName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String description = etDescription.getText().toString().trim();
        String date = etDate.getText().toString().trim();
        String location = etLocation.getText().toString().trim();
        String category = spinnerCategory.getSelectedItem().toString();
        String postType = rbFound.isChecked() ? "Found" : "Lost";

        if (TextUtils.isEmpty(name)) { etName.setError("Required"); etName.requestFocus(); return; }
        if (TextUtils.isEmpty(phone)) { etPhone.setError("Required"); etPhone.requestFocus(); return; }
        if (TextUtils.isEmpty(description)) { etDescription.setError("Required"); etDescription.requestFocus(); return; }
        if (TextUtils.isEmpty(date)) { etDate.setError("Required"); etDate.requestFocus(); return; }
        if (TextUtils.isEmpty(location)) { etLocation.setError("Required"); etLocation.requestFocus(); return; }
        if (category.equals("Select Category")) {
            Toast.makeText(this, "Please select category", Toast.LENGTH_SHORT).show(); return;
        }
        if (TextUtils.isEmpty(selectedImagePath)) {
            Toast.makeText(this, "Please upload image", Toast.LENGTH_SHORT).show(); return;
        }

        LostFoundItem item = new LostFoundItem();
        item.setPostType(postType);
        item.setName(name);
        item.setPhone(phone);
        item.setDescription(description);
        item.setDate(date);
        item.setLocation(location);
        item.setCategory(category);
        item.setImagePath(selectedImagePath);
        item.setTimestamp(currentTimestamp);
        item.setLatitude(selectedLat);
        item.setLongitude(selectedLng);

        long result = dbHelper.insertItem(item);
        if (result != -1) {
            Toast.makeText(this, "Listing saved successfully!", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            Toast.makeText(this, "Error saving listing", Toast.LENGTH_SHORT).show();
        }
    }

    private void setupActionBar() {
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Create New Advert");
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}