package com.lostfound.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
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
import androidx.core.view.WindowCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class CreateAdvertActivity extends AppCompatActivity {

    private RadioButton rbLost, rbFound;

    private EditText etName;
    private EditText etPhone;
    private EditText etDescription;
    private EditText etDate;
    private EditText etLocation;

    private Spinner spinnerCategory;

    private ImageView ivPreview;

    private Button btnPickImage;
    private Button btnSave;

    private String selectedImagePath = "";
    private String currentTimestamp = "";

    private DatabaseHelper dbHelper;

    // IMAGE PICKER
    private final ActivityResultLauncher<Intent> imagePickerLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (result.getResultCode() == RESULT_OK
                                && result.getData() != null) {

                            Uri imageUri = result.getData().getData();

                            if (imageUri != null) {

                                try {

                                    getContentResolver()
                                            .takePersistableUriPermission(
                                                    imageUri,
                                                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                                            );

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

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        // FIX TOP OVERLAP
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);

        setContentView(R.layout.activity_create_advert);

        // DATABASE
        dbHelper = new DatabaseHelper(this);

        // INITIALIZE VIEWS
        initializeViews();

        // SET TIMESTAMP
        currentTimestamp = new SimpleDateFormat(
                "dd MMM yyyy, hh:mm a",
                Locale.getDefault()
        ).format(new Date());

        // SETUP SPINNER
        setupCategorySpinner();

        // BUTTON LISTENERS
        btnPickImage.setOnClickListener(v -> openImagePicker());

        btnSave.setOnClickListener(v -> saveAdvert());

        // ACTION BAR
        setupActionBar();
    }

    // INITIALIZE ALL VIEWS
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
    }

    // SETUP CATEGORY SPINNER
    private void setupCategorySpinner() {

        String[] categories = {
                "Select Category",
                "Electronics",
                "Pets",
                "Wallets",
                "Keys",
                "Bags",
                "Clothing",
                "Documents",
                "Jewellery",
                "Other"
        };

        ArrayAdapter<String> adapter =
                new ArrayAdapter<>(
                        this,
                        android.R.layout.simple_spinner_item,
                        categories
                );

        adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerCategory.setAdapter(adapter);
    }

    // OPEN IMAGE PICKER
    private void openImagePicker() {

        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);

        intent.addCategory(Intent.CATEGORY_OPENABLE);

        intent.setType("image/*");

        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);

        imagePickerLauncher.launch(intent);
    }

    // SAVE ADVERT
    private void saveAdvert() {

        String name =
                etName.getText().toString().trim();

        String phone =
                etPhone.getText().toString().trim();

        String description =
                etDescription.getText().toString().trim();

        String date =
                etDate.getText().toString().trim();

        String location =
                etLocation.getText().toString().trim();

        String category =
                spinnerCategory.getSelectedItem().toString();

        String postType =
                rbFound.isChecked() ? "Found" : "Lost";

        // VALIDATION
        if (TextUtils.isEmpty(name)) {

            etName.setError("Required");
            etName.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(phone)) {

            etPhone.setError("Required");
            etPhone.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(description)) {

            etDescription.setError("Required");
            etDescription.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(date)) {

            etDate.setError("Required");
            etDate.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(location)) {

            etLocation.setError("Required");
            etLocation.requestFocus();
            return;
        }

        if (category.equals("Select Category")) {

            Toast.makeText(
                    this,
                    "Please select a category",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        if (TextUtils.isEmpty(selectedImagePath)) {

            Toast.makeText(
                    this,
                    "Please upload an image",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        // CREATE ITEM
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

        // SAVE TO DATABASE
        long result = dbHelper.insertItem(item);

        if (result != -1) {

            Toast.makeText(
                    this,
                    "Listing saved successfully!",
                    Toast.LENGTH_SHORT
            ).show();

            finish();

        } else {

            Toast.makeText(
                    this,
                    "Error saving listing",
                    Toast.LENGTH_SHORT
            ).show();
        }
    }

    // ACTION BAR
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