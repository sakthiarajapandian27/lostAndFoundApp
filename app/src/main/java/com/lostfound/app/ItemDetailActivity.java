package com.lostfound.app;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class ItemDetailActivity extends AppCompatActivity {

    private ImageView ivImage;
    private TextView tvPostType, tvName, tvPhone, tvDescription,
            tvDate, tvLocation, tvCategory, tvTimestamp;
    private Button btnRemove;
    private DatabaseHelper dbHelper;
    private int itemId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_item_detail);

        dbHelper = new DatabaseHelper(this);

        ivImage = findViewById(R.id.iv_detail_image);
        tvPostType = findViewById(R.id.tv_detail_post_type);
        tvName = findViewById(R.id.tv_detail_name);
        tvPhone = findViewById(R.id.tv_detail_phone);
        tvDescription = findViewById(R.id.tv_detail_description);
        tvDate = findViewById(R.id.tv_detail_date);
        tvLocation = findViewById(R.id.tv_detail_location);
        tvCategory = findViewById(R.id.tv_detail_category);
        tvTimestamp = findViewById(R.id.tv_detail_timestamp);
        btnRemove = findViewById(R.id.btn_remove);

        itemId = getIntent().getIntExtra("item_id", -1);
        if (itemId == -1) { finish(); return; }

        LostFoundItem item = dbHelper.getItemById(itemId);
        if (item == null) { finish(); return; }

        populateViews(item);
        btnRemove.setOnClickListener(v -> confirmRemove());

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Item Details");
        }
    }

    private void populateViews(LostFoundItem item) {
        tvPostType.setText(item.getPostType());
        if ("Found".equals(item.getPostType())) {
            tvPostType.setBackgroundResource(R.drawable.badge_found);
            tvPostType.setTextColor(
                    getResources().getColor(R.color.badge_found_text, null));
        } else {
            tvPostType.setBackgroundResource(R.drawable.badge_lost);
            tvPostType.setTextColor(
                    getResources().getColor(R.color.badge_lost_text, null));
        }

        tvName.setText("Contact: " + item.getName());
        tvPhone.setText("Phone: " + item.getPhone());
        tvDescription.setText(item.getDescription());
        tvDate.setText(item.getDate());
        tvLocation.setText(item.getLocation());
        tvCategory.setText(item.getCategory());
        tvTimestamp.setText("Posted: " + item.getTimestamp());

        if (item.getImagePath() != null
                && !item.getImagePath().isEmpty()) {
            try {
                Uri imageUri = Uri.parse(item.getImagePath());
                try {
                    getContentResolver().takePersistableUriPermission(
                            imageUri,
                            Intent.FLAG_GRANT_READ_URI_PERMISSION);
                } catch (Exception ignored) {}
                ivImage.setImageURI(null);
                ivImage.setImageURI(imageUri);
                if (ivImage.getDrawable() == null) {
                    ivImage.setImageResource(
                            android.R.drawable.ic_menu_gallery);
                }
            } catch (Exception e) {
                ivImage.setImageResource(
                        android.R.drawable.ic_menu_gallery);
            }
        } else {
            ivImage.setImageResource(
                    android.R.drawable.ic_menu_gallery);
        }
    }

    private void confirmRemove() {
        new AlertDialog.Builder(this)
                .setTitle("Remove Listing")
                .setMessage("Has this item been returned to its owner?")
                .setPositiveButton("Yes, Remove", (dialog, which) -> {
                    dbHelper.deleteItem(itemId);
                    Toast.makeText(this, "Listing removed!",
                            Toast.LENGTH_SHORT).show();
                    finish();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}