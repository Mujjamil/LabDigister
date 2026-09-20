package com.labdigitiser;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.method.HideReturnsTransformationMethod;
import android.text.method.PasswordTransformationMethod;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.labdigitiser.databinding.ActivityLoginBinding;
import com.labdigitiser.network.WebsiteRepository;
import com.labdigitiser.network.model.ApiLoginData;
import com.labdigitiser.network.model.ApiPlant;
import com.labdigitiser.network.model.ApiResponse;
import com.labdigitiser.network.model.ApiSessionData;

import java.util.List;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {

    private ActivityLoginBinding binding;
    private WebsiteRepository websiteRepository;
    private boolean isPasswordVisible;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        websiteRepository = new WebsiteRepository(this);
        bindPasswordToggle();
        binding.loginButton.setOnClickListener(v -> attemptLogin());

        if (websiteRepository.hasActiveSession()) {
            verifySavedSession();
            return;
        }
    }

    private void bindPasswordToggle() {
        binding.loginPasswordToggle.setOnClickListener(v -> togglePasswordVisibility());
    }

    private void togglePasswordVisibility() {
        isPasswordVisible = !isPasswordVisible;
        int selection = binding.loginPassword.getSelectionEnd();
        binding.loginPassword.setTransformationMethod(
                isPasswordVisible
                        ? HideReturnsTransformationMethod.getInstance()
                        : PasswordTransformationMethod.getInstance()
        );
        binding.loginPassword.setSelection(Math.max(selection, 0));
    }

    private void attemptLogin() {
        String username = binding.loginEmail.getText() == null
                ? ""
                : binding.loginEmail.getText().toString().trim();
        String password = binding.loginPassword.getText() == null
                ? ""
                : binding.loginPassword.getText().toString().trim();

        if (TextUtils.isEmpty(username)) {
            binding.loginEmail.setError("Enter username");
            binding.loginEmail.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(password)) {
            binding.loginPassword.setError("Enter password");
            binding.loginPassword.requestFocus();
            return;
        }

        websiteRepository.clearSession();
        binding.loginButton.setEnabled(false);
        websiteRepository.login(username, password).enqueue(new Callback<ApiResponse<ApiLoginData>>() {
            @Override
            public void onResponse(
                    Call<ApiResponse<ApiLoginData>> call,
                    Response<ApiResponse<ApiLoginData>> response
            ) {
                binding.loginButton.setEnabled(true);

                ApiResponse<ApiLoginData> body = response.body();
                if (!response.isSuccessful() || body == null || !body.isSuccess() || body.getData() == null) {
                    String fallback = body != null ? body.getReadableMessage() : "Login failed";
                    String message = websiteRepository.getErrorMessage(response, fallback);
                    Toast.makeText(LoginActivity.this, message, Toast.LENGTH_LONG).show();
                    return;
                }

                ApiLoginData loginData = body.getData();
                if (!isValidMember(loginData)) {
                    websiteRepository.clearSession();
                    String role = loginData.getUser() == null ? null : loginData.getUser().getRole();
                    String message = isMemberRole(role)
                            ? "Member account is inactive or missing a login token. Please reset the user password from the website and try again."
                            : "This app is for member accounts only. Admin should use the website dashboard.";
                    Toast.makeText(
                            LoginActivity.this,
                            message,
                            Toast.LENGTH_LONG
                    ).show();
                    return;
                }

                websiteRepository.saveAuthToken(loginData.getToken());
                websiteRepository.savePermissions(loginData.getPermissions());
                saveDefaultPlant(loginData.getPlants());
                openMain();
            }

            @Override
            public void onFailure(Call<ApiResponse<ApiLoginData>> call, Throwable t) {
                binding.loginButton.setEnabled(true);
                Toast.makeText(LoginActivity.this, t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void verifySavedSession() {
        binding.loginButton.setEnabled(false);
        websiteRepository.getCurrentUser().enqueue(new Callback<ApiResponse<ApiSessionData>>() {
            @Override
            public void onResponse(
                    Call<ApiResponse<ApiSessionData>> call,
                    Response<ApiResponse<ApiSessionData>> response
            ) {
                binding.loginButton.setEnabled(true);
                ApiResponse<ApiSessionData> body = response.body();
                if (!response.isSuccessful() || body == null || !body.isSuccess() || body.getData() == null) {
                    forceFreshLogin();
                    return;
                }

                ApiSessionData sessionData = body.getData();
                if (sessionData.getUser() == null
                        || !sessionData.getUser().isActive()
                        || !isMemberRole(sessionData.getUser().getRole())) {
                    forceFreshLogin();
                    return;
                }

                websiteRepository.savePermissions(sessionData.getPermissions());
                ensureSelectedPlantBelongsToSession(sessionData.getPlants());
                openMain();
            }

            @Override
            public void onFailure(Call<ApiResponse<ApiSessionData>> call, Throwable t) {
                binding.loginButton.setEnabled(true);
                forceFreshLogin();
            }
        });
    }

    private void forceFreshLogin() {
        websiteRepository.clearSession();
        Toast.makeText(this, "Please sign in again.", Toast.LENGTH_SHORT).show();
    }

    private void saveDefaultPlant(List<ApiPlant> plants) {
        if (plants == null || plants.isEmpty()) {
            return;
        }

        ApiPlant firstPlant = plants.get(0);
        websiteRepository.selectPlant(String.valueOf(firstPlant.getId()), firstPlant.getPlantName());
    }

    private void ensureSelectedPlantBelongsToSession(List<ApiPlant> plants) {
        if (plants == null || plants.isEmpty()) {
            return;
        }

        String selectedPlantId = websiteRepository.getSelectedPlantId();
        if (selectedPlantId != null) {
            for (ApiPlant plant : plants) {
                if (selectedPlantId.equals(String.valueOf(plant.getId()))) {
                    return;
                }
            }
        }

        saveDefaultPlant(plants);
    }

    private boolean isValidMember(ApiLoginData loginData) {
        return loginData.getToken() != null
                && !loginData.getToken().trim().isEmpty()
                && loginData.getUser() != null
                && loginData.getUser().isActive()
                && isMemberRole(loginData.getUser().getRole());
    }

    private boolean isMemberRole(String role) {
        return role != null && "member".equalsIgnoreCase(role.trim());
    }

    private void openMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
