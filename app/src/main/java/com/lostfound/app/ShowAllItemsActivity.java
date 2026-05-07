package com.lostfound.app;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ShowAllItemsActivity extends AppCompatActivity
        implements ItemAdapter.OnItemClickListener {

    private RecyclerView recyclerView;
    private ItemAdapter adapter;
    private Spinner spinnerFilter;
    private TextView tvEmpty;
    private DatabaseHelper dbHelper;

    private final String[] categories = {
            "All Categories",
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

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Prevent UI overlap with status bar/action bar
        WindowCompat.setDecorFitsSystemWindows(getWindow(), true);

        setContentView(R.layout.activity_show_all_items);

        // Initialize database
        dbHelper = new DatabaseHelper(this);

        // Initialize views
        recyclerView = findViewById(R.id.recycler_view);
        spinnerFilter = findViewById(R.id.spinner_filter);
        tvEmpty = findViewById(R.id.tv_empty);

        // RecyclerView setup
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setHasFixedSize(true);

        // Spinner adapter
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                categories
        );

        filterAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );

        spinnerFilter.setAdapter(filterAdapter);

        // Filter selection listener
        spinnerFilter.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {

                    @Override
                    public void onItemSelected(AdapterView<?> parent,
                                               View view,
                                               int position,
                                               long id) {

                        String selectedCategory = categories[position];

                        if (selectedCategory.equals("All Categories")) {
                            loadItems(dbHelper.getAllItems());
                        } else {
                            loadItems(
                                    dbHelper.getItemsByCategory(selectedCategory)
                            );
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                        loadItems(dbHelper.getAllItems());
                    }
                }
        );

        // Action bar setup
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle("Lost & Found Items");
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        // Initial load
        loadItems(dbHelper.getAllItems());
    }

    @Override
    protected void onResume() {
        super.onResume();

        // Refresh current filter selection
        String selectedCategory =
                spinnerFilter.getSelectedItem().toString();

        if (selectedCategory.equals("All Categories")) {
            loadItems(dbHelper.getAllItems());
        } else {
            loadItems(dbHelper.getItemsByCategory(selectedCategory));
        }
    }

    private void loadItems(List<LostFoundItem> items) {

        if (items == null || items.isEmpty()) {

            recyclerView.setVisibility(View.GONE);
            tvEmpty.setVisibility(View.VISIBLE);

        } else {

            recyclerView.setVisibility(View.VISIBLE);
            tvEmpty.setVisibility(View.GONE);

            adapter = new ItemAdapter(this, items, this);
            recyclerView.setAdapter(adapter);
        }
    }

    @Override
    public void onItemClick(LostFoundItem item) {

        Intent intent =
                new Intent(ShowAllItemsActivity.this,
                        ItemDetailActivity.class);

        intent.putExtra("item_id", item.getId());

        startActivity(intent);
    }

    @Override
    public boolean onSupportNavigateUp() {
        finish();
        return true;
    }
}