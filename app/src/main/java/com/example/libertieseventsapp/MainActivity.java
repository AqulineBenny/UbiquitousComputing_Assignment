package com.example.libertieseventsapp;

import android.os.Bundle;
import android.view.Menu;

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

        // BottomNavigationView supports a maximum of five items.
        menu.add(Menu.NONE, 1, Menu.NONE, "Discover");
        menu.add(Menu.NONE, 2, Menu.NONE, "Calendar");
        menu.add(Menu.NONE, 3, Menu.NONE, "Map");
        menu.add(Menu.NONE, 4, Menu.NONE, "Services");
        menu.add(Menu.NONE, 5, Menu.NONE, "Account");

        bottomNavigation.setOnItemSelectedListener(item -> {

            Fragment selectedFragment;

            int id = item.getItemId();

            if (id == 1) {
                selectedFragment = new DiscoverFragment();
            } else if (id == 2) {
                selectedFragment = new CalendarFragment();
            } else if (id == 3) {
                selectedFragment = new MapFragment();
            } else if (id == 4) {
                selectedFragment = new ServicesFragment();
            } else if (id == 5) {
                selectedFragment = new MyAccountFragment();
            } else {
                return false;
            }

            getSupportFragmentManager()
                    .beginTransaction()
                    .replace(R.id.fragmentContainer, selectedFragment)
                    .commit();

            return true;
        });

        if (savedInstanceState == null) {
            bottomNavigation.setSelectedItemId(1);
        }
    }

    public void openFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .addToBackStack(null)
                .commit();
    }
}
