package com.example.quizbyte.ui;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentTransaction;

import com.example.quizbyte.R;
import com.example.quizbyte.data.repository.ActivitySyncManager;
import com.example.quizbyte.data.repository.AuthRepository;
import com.example.quizbyte.databinding.ActivityMainBinding;
import com.example.quizbyte.ui.main.CertificatesFragment;
import com.example.quizbyte.ui.main.HistoryFragment;
import com.example.quizbyte.ui.main.HomeFragment;
import com.example.quizbyte.ui.main.ProfileFragment;
import com.example.quizbyte.ui.main.SettingsFragment;
import com.example.quizbyte.ui.main.StatsFragment;
import com.example.quizbyte.util.AvatarHelper;
import com.example.quizbyte.util.MotionHelper;
import com.example.quizbyte.util.SessionManager;
import com.google.android.material.imageview.ShapeableImageView;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_DESTINATION = "state_destination";

    private static final int DEST_HOME = 0;
    private static final int DEST_HISTORY = 1;
    private static final int DEST_CERTIFICATES = 2;
    private static final int DEST_PROFILE = 3;
    private static final int DEST_STATS = 4;
    private static final int DEST_SETTINGS = 5;

    private ActivityMainBinding binding;
    private SessionManager sessionManager;
    private int currentDestination = DEST_HOME;
    private boolean updatingSelection = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        sessionManager = new SessionManager(this);
        if (!sessionManager.isLoggedIn()) {
            goToLogin();
            return;
        }

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainContent, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.topAppBar.setPadding(
                    binding.topAppBar.getPaddingLeft(),
                    bars.top,
                    binding.topAppBar.getPaddingRight(),
                    binding.topAppBar.getPaddingBottom());
            binding.bottomNavigation.setPadding(
                    binding.bottomNavigation.getPaddingLeft(),
                    binding.bottomNavigation.getPaddingTop(),
                    binding.bottomNavigation.getPaddingRight(),
                    bars.bottom);
            return insets;
        });

        binding.topAppBar.setNavigationOnClickListener(v ->
                binding.drawerLayout.openDrawer(GravityCompat.START));

        bindDrawerHeader();

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            if (updatingSelection) {
                return true;
            }
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                switchDestination(DEST_HOME, false);
                return true;
            } else if (id == R.id.nav_history) {
                switchDestination(DEST_HISTORY, false);
                return true;
            } else if (id == R.id.nav_certificates) {
                switchDestination(DEST_CERTIFICATES, false);
                return true;
            } else if (id == R.id.nav_profile) {
                switchDestination(DEST_PROFILE, false);
                return true;
            }
            return false;
        });

        binding.navigationView.setNavigationItemSelectedListener(item -> {
            binding.drawerLayout.closeDrawer(GravityCompat.START);
            int id = item.getItemId();
            if (id == R.id.drawer_dashboard) {
                switchDestination(DEST_HOME, false);
                return true;
            } else if (id == R.id.drawer_history) {
                switchDestination(DEST_HISTORY, false);
                return true;
            } else if (id == R.id.drawer_certificates) {
                switchDestination(DEST_CERTIFICATES, false);
                return true;
            } else if (id == R.id.drawer_stats) {
                switchDestination(DEST_STATS, false);
                return true;
            } else if (id == R.id.drawer_settings) {
                switchDestination(DEST_SETTINGS, false);
                return true;
            } else if (id == R.id.drawer_logout) {
                performLogout();
                return true;
            }
            return false;
        });

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START);
                    return;
                }
                if (currentDestination != DEST_HOME) {
                    switchDestination(DEST_HOME, false);
                    return;
                }
                setEnabled(false);
                getOnBackPressedDispatcher().onBackPressed();
            }
        });

        if (savedInstanceState != null) {
            currentDestination = savedInstanceState.getInt(STATE_DESTINATION, DEST_HOME);
            syncNavigationUi(currentDestination);
        } else {
            switchDestination(DEST_HOME, true);
        }

        ActivitySyncManager syncManager = ActivitySyncManager.getInstance(this);
        syncManager.syncOncePerSession(sessionManager.getUserId(), hadError -> {
            if (hadError && !isFinishing() && !isDestroyed()
                    && syncManager.shouldShowOfflineNoticeOnce()) {
                Toast.makeText(this, R.string.sync_offline_notice, Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void bindDrawerHeader() {
        View header = binding.navigationView.getHeaderView(0);
        if (header == null) {
            return;
        }
        ShapeableImageView avatar = header.findViewById(R.id.drawerAvatar);
        TextView name = header.findViewById(R.id.drawerName);
        TextView email = header.findViewById(R.id.drawerEmail);

        new AuthRepository(this).getUserById(sessionManager.getUserId())
                .observe(this, user -> {
                    if (user != null) {
                        AvatarHelper.bindAvatar(avatar, user.getPhotoPath());
                        name.setText(user.getName());
                        email.setText(user.getEmail());
                    }
                });
    }

    public void openStats() {
        switchDestination(DEST_STATS, false);
    }

    public void openHistory() {
        switchDestination(DEST_HISTORY, false);
    }

    public void performLogout() {
        ActivitySyncManager.getInstance(this).resetSession();
        new AuthRepository(this).signOut();
        sessionManager.clear();
        goToLogin();
    }

    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void switchDestination(int destination, boolean initial) {
        if (!initial && destination == currentDestination
                && getSupportFragmentManager().findFragmentById(R.id.fragmentContainer) != null) {
            return;
        }
        currentDestination = destination;
        syncNavigationUi(destination);

        Fragment fragment;
        switch (destination) {
            case DEST_HISTORY:
                fragment = new HistoryFragment();
                break;
            case DEST_CERTIFICATES:
                fragment = new CertificatesFragment();
                break;
            case DEST_PROFILE:
                fragment = new ProfileFragment();
                break;
            case DEST_STATS:
                fragment = new StatsFragment();
                break;
            case DEST_SETTINGS:
                fragment = new SettingsFragment();
                break;
            case DEST_HOME:
            default:
                fragment = new HomeFragment();
                break;
        }

        FragmentTransaction tx = getSupportFragmentManager().beginTransaction();
        if (!initial && MotionHelper.areAnimationsEnabled(this)) {
            tx.setCustomAnimations(android.R.anim.fade_in, android.R.anim.fade_out);
        }
        tx.replace(R.id.fragmentContainer, fragment).commit();
    }

    private void syncNavigationUi(int destination) {
        updatingSelection = true;
        try {
            if (destination == DEST_HOME) {
                binding.topAppBar.setTitle(R.string.app_name);
                binding.topAppBar.setSubtitle(R.string.tagline_home);
                binding.bottomNavigation.setSelectedItemId(R.id.nav_home);
                binding.navigationView.setCheckedItem(R.id.drawer_dashboard);
            } else if (destination == DEST_HISTORY) {
                binding.topAppBar.setTitle(R.string.history_title);
                binding.topAppBar.setSubtitle(null);
                binding.bottomNavigation.setSelectedItemId(R.id.nav_history);
                binding.navigationView.setCheckedItem(R.id.drawer_history);
            } else if (destination == DEST_CERTIFICATES) {
                binding.topAppBar.setTitle(R.string.certificates_title);
                binding.topAppBar.setSubtitle(null);
                binding.bottomNavigation.setSelectedItemId(R.id.nav_certificates);
                binding.navigationView.setCheckedItem(R.id.drawer_certificates);
            } else if (destination == DEST_PROFILE) {
                binding.topAppBar.setTitle(R.string.profile_title);
                binding.topAppBar.setSubtitle(null);
                binding.bottomNavigation.setSelectedItemId(R.id.nav_profile);
            } else if (destination == DEST_STATS) {
                binding.topAppBar.setTitle(R.string.stats_title);
                binding.topAppBar.setSubtitle(null);
                binding.navigationView.setCheckedItem(R.id.drawer_stats);
            } else if (destination == DEST_SETTINGS) {
                binding.topAppBar.setTitle(R.string.settings_title);
                binding.topAppBar.setSubtitle(null);
                binding.navigationView.setCheckedItem(R.id.drawer_settings);
            }
        } finally {
            updatingSelection = false;
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_DESTINATION, currentDestination);
    }
}
