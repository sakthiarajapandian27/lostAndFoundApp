package com.lostfound.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    private Button btnCreateAdvert;
    private Button btnShowAll;

    // NEW
    private Button btnShowMap;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_main);

        btnCreateAdvert =
                findViewById(R.id.btn_create_advert);

        btnShowAll =
                findViewById(R.id.btn_show_all);

        // NEW
        btnShowMap =
                findViewById(R.id.btn_show_map);

        btnCreateAdvert.setOnClickListener(v -> {

            Intent intent =
                    new Intent(MainActivity.this,
                            CreateAdvertActivity.class);

            startActivity(intent);
        });

        btnShowAll.setOnClickListener(v -> {

            Intent intent =
                    new Intent(MainActivity.this,
                            ShowAllItemsActivity.class);

            startActivity(intent);
        });

        // NEW
        btnShowMap.setOnClickListener(v -> {

            Intent intent =
                    new Intent(MainActivity.this,
                            MapsActivity.class);

            startActivity(intent);
        });
    }
}