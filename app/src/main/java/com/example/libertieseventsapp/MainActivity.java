package com.example.libertieseventsapp;

import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private BottomNavigationView bottomNavigation;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        bottomNavigation = findViewById(R.id.bottomNavigation);

        Menu menu = bottomNavigation.getMenu();
        menu.clear();

        menu.add(Menu.NONE, 1, Menu.NONE, "Home")
                .setIcon(android.R.drawable.ic_menu_view);

        menu.add(Menu.NONE, 2, Menu.NONE, "Calendar")
                .setIcon(android.R.drawable.ic_menu_month);

        menu.add(Menu.NONE, 3, Menu.NONE, "Map")
                .setIcon(android.R.drawable.ic_dialog_map);

        menu.add(Menu.NONE, 4, Menu.NONE, "Services")
                .setIcon(android.R.drawable.ic_menu_agenda);

        menu.add(Menu.NONE, 5, Menu.NONE, "Profile")
                .setIcon(android.R.drawable.ic_menu_myplaces);

        bottomNavigation.setOnItemSelectedListener(item -> {
            openTab(item.getItemId());
            return true;
        });

        if (savedInstanceState == null) {
            bottomNavigation.setSelectedItemId(1);
        }
    }

    private void openTab(int itemId) {
        Fragment fragment;

        if (itemId == 1) {
            fragment = new DiscoverFragment();
        } else if (itemId == 2) {
            fragment = new CalendarFragment();
        } else if (itemId == 3) {
            fragment = new MapFragment();
        } else if (itemId == 4) {
            fragment = new ServicesFragment();
        } else {
            fragment = new MyAccountFragment();
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    public void openFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }
}