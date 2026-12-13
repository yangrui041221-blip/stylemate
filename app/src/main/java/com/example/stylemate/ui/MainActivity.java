package com.example.stylemate.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.Menu;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.fragment.app.Fragment;

import com.example.stylemate.R;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.navigation.NavigationView;

public class MainActivity extends AppCompatActivity
        implements NavigationView.OnNavigationItemSelectedListener {

    private static final String STATE_SELECTED_NAV = "selected_nav_id";

    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
    private BottomNavigationView bottomNav;
    private int currentNavId = R.id.nav_today;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawerLayout);
        navigationView = findViewById(R.id.navigationView);
        bottomNav = findViewById(R.id.bottomNav);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                this, drawerLayout, toolbar, R.string.drawer_open, R.string.drawer_close);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        navigationView.setNavigationItemSelectedListener(this);

        bottomNav.setOnNavigationItemSelectedListener(new BottomNavigationView.OnNavigationItemSelectedListener() {
            @Override
            public boolean onNavigationItemSelected(@NonNull MenuItem item) {
                int id = item.getItemId();
                if (id == currentNavId && getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) != null) {
                    return true;
                }
                showSection(id);
                return true;
            }
        });

        if (savedInstanceState == null) {
            showSection(R.id.nav_today);
        } else {
            currentNavId = savedInstanceState.getInt(STATE_SELECTED_NAV, R.id.nav_today);
            updateTitleAndDrawerSelection(currentNavId);
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_SELECTED_NAV, currentNavId);
    }

    private void showSection(int navId) {
        currentNavId = navId;
        Fragment target;
        if (navId == R.id.nav_wardrobe) {
            target = new WardrobeFragment();
        } else if (navId == R.id.nav_planner) {
            target = new PlannerFragment();
        } else if (navId == R.id.nav_saved) {
            target = new SavedAndStatsFragment();
        } else {
            target = new TodayFragment();
        }

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, target)
                .commit();

        updateTitleAndDrawerSelection(navId);
    }

    private void updateTitleAndDrawerSelection(int navId) {
        if (getSupportActionBar() != null) {
            if (navId == R.id.nav_wardrobe) {
                getSupportActionBar().setTitle(R.string.nav_wardrobe);
                navigationView.setCheckedItem(R.id.drawer_wardrobe);
            } else if (navId == R.id.nav_planner) {
                getSupportActionBar().setTitle(R.string.nav_planner);
                navigationView.setCheckedItem(R.id.drawer_planner);
            } else if (navId == R.id.nav_saved) {
                getSupportActionBar().setTitle(R.string.nav_saved);
                navigationView.setCheckedItem(R.id.drawer_saved);
            } else {
                getSupportActionBar().setTitle(R.string.app_name);
                navigationView.setCheckedItem(R.id.drawer_today);
            }
        }
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.toolbar_main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_open_mix) {
            startActivity(new Intent(this, MixOutfitActivity.class));
            return true;
        }
        if (id == R.id.action_open_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.drawer_today) {
            bottomNav.setSelectedItemId(R.id.nav_today);
        } else if (id == R.id.drawer_wardrobe) {
            bottomNav.setSelectedItemId(R.id.nav_wardrobe);
        } else if (id == R.id.drawer_planner) {
            bottomNav.setSelectedItemId(R.id.nav_planner);
        } else if (id == R.id.drawer_saved) {
            bottomNav.setSelectedItemId(R.id.nav_saved);
        } else if (id == R.id.drawer_mix) {
            startActivity(new Intent(this, MixOutfitActivity.class));
        } else if (id == R.id.drawer_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
        } else if (id == R.id.drawer_about) {
            new AlertDialog.Builder(this)
                    .setTitle(R.string.nav_about)
                    .setMessage(R.string.about_message)
                    .setPositiveButton("OK", null)
                    .show();
        }
        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }

    @Override
    public void onBackPressed() {
        if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
            drawerLayout.closeDrawer(GravityCompat.START);
            return;
        }
        super.onBackPressed();
    }
}
