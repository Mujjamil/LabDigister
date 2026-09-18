package com.labdigitiser;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.MenuItem;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.labdigitiser.databinding.ActivityMainBinding;
import com.labdigitiser.network.PermissionManager;
import com.labdigitiser.network.WebsiteRepository;
import com.labdigitiser.network.model.ApiResponse;
import com.labdigitiser.network.model.ApiSessionData;

public class MainActivity extends AppCompatActivity {

    public static final String RESULT_PERMISSIONS_UPDATED = "permissions_updated";

    private ActivityMainBinding binding;
    private WebsiteRepository websiteRepository;
    private final Handler permissionRefreshHandler = new Handler(Looper.getMainLooper());
    private boolean isPermissionRefreshInFlight;
    private final Runnable permissionRefreshRunnable = new Runnable() {
        @Override
        public void run() {
            refreshPermissions();
            permissionRefreshHandler.postDelayed(this, 10000L);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        websiteRepository = new WebsiteRepository(this);

        applyNavigationPermissions();

        binding.bottomNav.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_home) {
                swap(new HomeFragment());
                return true;
            } else if (itemId == R.id.nav_entries) {
                swap(new EntriesFragment());
                return true;
            } else if (itemId == R.id.nav_reports) {
                if (!websiteRepository.hasPermission(PermissionManager.ACCESS_REPORTS_MODULE)) {
                    Toast.makeText(this, "Reports access is disabled by admin.", Toast.LENGTH_SHORT).show();
                    return false;
                }
                swap(new ReportsFragment());
                return true;
            } else if (itemId == R.id.nav_profile) {
                swap(new ProfileFragment());
                return true;
            }
            return false;
        });

        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        startPermissionRefreshLoop();
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopPermissionRefreshLoop();
    }

    private void swap(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragment_container, fragment)
                .commit();
    }

    private void applyNavigationPermissions() {
        MenuItem reportsItem = binding.bottomNav.getMenu().findItem(R.id.nav_reports);
        boolean canAccessReports = websiteRepository.hasPermission(PermissionManager.ACCESS_REPORTS_MODULE);
        reportsItem.setVisible(canAccessReports);

        if (!canAccessReports && binding.bottomNav.getSelectedItemId() == R.id.nav_reports) {
            binding.bottomNav.setSelectedItemId(R.id.nav_home);
        }
    }

    private void refreshPermissions() {
        if (isPermissionRefreshInFlight || !websiteRepository.hasActiveSession()) {
            return;
        }

        isPermissionRefreshInFlight = true;
        websiteRepository.getCurrentUser().enqueue(new retrofit2.Callback<ApiResponse<ApiSessionData>>() {
            @Override
            public void onResponse(
                    retrofit2.Call<ApiResponse<ApiSessionData>> call,
                    retrofit2.Response<ApiResponse<ApiSessionData>> response
            ) {
                isPermissionRefreshInFlight = false;
                ApiResponse<ApiSessionData> body = response.body();
                if (!response.isSuccessful() || body == null || !body.isSuccess() || body.getData() == null) {
                    if (response.code() == 401 || response.code() == 403) {
                        handleExpiredSession();
                    }
                    return;
                }

                String previousPermissions = websiteRepository.getPermissionsJson();
                websiteRepository.savePermissions(body.getData().getPermissions());
                String latestPermissions = websiteRepository.getPermissionsJson();
                runOnUiThread(() -> {
                    applyNavigationPermissions();
                    if (hasPermissionsChanged(previousPermissions, latestPermissions)) {
                        Bundle result = new Bundle();
                        result.putString("permissions_json", latestPermissions);
                        getSupportFragmentManager().setFragmentResult(RESULT_PERMISSIONS_UPDATED, result);
                    }
                });
            }

            @Override
            public void onFailure(retrofit2.Call<ApiResponse<ApiSessionData>> call, Throwable t) {
                isPermissionRefreshInFlight = false;
                // Keep the last known permission state.
            }
        });
    }

    private void startPermissionRefreshLoop() {
        permissionRefreshHandler.removeCallbacks(permissionRefreshRunnable);
        refreshPermissions();
        permissionRefreshHandler.postDelayed(permissionRefreshRunnable, 10000L);
    }

    private void stopPermissionRefreshLoop() {
        permissionRefreshHandler.removeCallbacks(permissionRefreshRunnable);
    }

    private boolean hasPermissionsChanged(String previousPermissions, String latestPermissions) {
        if (previousPermissions == null) {
            return latestPermissions != null;
        }
        return !previousPermissions.equals(latestPermissions);
    }

    private void handleExpiredSession() {
        websiteRepository.clearSession();
        Toast.makeText(this, "Session expired. Please sign in again.", Toast.LENGTH_LONG).show();
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }
}
