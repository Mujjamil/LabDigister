package com.labdigitiser.network;

import android.content.Context;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.labdigitiser.network.model.ApiDashboardData;
import com.labdigitiser.network.model.ApiLocation;
import com.labdigitiser.network.model.ApiParameter;
import com.labdigitiser.network.model.ApiReadingDetail;
import com.labdigitiser.network.model.ApiLoginRequest;
import com.labdigitiser.network.model.ApiLoginData;
import com.labdigitiser.network.model.ApiPlant;
import com.labdigitiser.network.model.ApiResponse;
import com.labdigitiser.network.model.ApiSessionData;
import com.labdigitiser.network.model.ApiWriteResponse;
import com.labdigitiser.network.model.CreateReadingRequest;

import java.util.List;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Response;

public class WebsiteRepository {

    private final LabDigitiserApi api;
    private final SessionStore sessionStore;

    public WebsiteRepository(Context context) {
        api = ApiClient.getService(context);
        sessionStore = new SessionStore(context);
    }

    public Call<ApiResponse<ApiLoginData>> login(String email, String password) {
        return api.login(new ApiLoginRequest(email, password));
    }

    public String getErrorMessage(Response<?> response, String fallback) {
        if (response == null) {
            return fallback;
        }

        ResponseBody errorBody = response.errorBody();
        if (errorBody == null) {
            return fallback;
        }

        try {
            JsonElement element = JsonParser.parseString(errorBody.string());
            if (element != null && element.isJsonObject()) {
                JsonObject object = element.getAsJsonObject();
                String message = getNonEmptyString(object, "message");
                if (message != null) {
                    return message;
                }
                String error = getNonEmptyString(object, "error");
                if (error != null) {
                    return error;
                }
            }
        } catch (Exception ignored) {
            // Keep the user-facing fallback if the server returns non-JSON HTML.
        }

        return fallback;
    }

    public void saveAuthToken(String token) {
        sessionStore.saveAuthToken(token);
    }

    public void savePermissions(JsonElement permissions) {
        sessionStore.savePermissions(permissions);
    }

    public String getPermissionsJson() {
        return sessionStore.getPermissionsJson();
    }

    public boolean hasPermission(String key) {
        return sessionStore.hasPermission(key);
    }

    public boolean hasActiveSession() {
        return sessionStore.hasAuthToken();
    }

    public Call<ApiResponse<ApiSessionData>> getCurrentUser() {
        return api.getCurrentUser();
    }

    public Call<ApiResponse<List<ApiPlant>>> getPlants() {
        return api.getPlants();
    }

    public Call<ApiResponse<ApiDashboardData>> getDashboard() {
        return api.getDashboard(sessionStore.getSelectedPlantId());
    }

    public Call<ApiResponse<List<ApiLocation>>> getPlantLocations() {
        return api.getPlantLocations(sessionStore.getSelectedPlantId());
    }

    public Call<ApiResponse<List<ApiParameter>>> getPlantParameters() {
        return api.getPlantParameters(sessionStore.getSelectedPlantId());
    }

    public void selectPlant(String plantId, String plantName) {
        sessionStore.saveSelectedPlant(plantId, plantName);
    }

    public Call<ApiWriteResponse> createReading(CreateReadingRequest request) {
        return api.createReading(request);
    }

    public Call<ApiResponse<ApiReadingDetail>> getReading(String readingId) {
        return api.getReading(readingId);
    }

    public void clearSession() {
        sessionStore.clear();
    }

    public String getSelectedPlantId() {
        return sessionStore.getSelectedPlantId();
    }

    public String getSelectedPlantName() {
        return sessionStore.getSelectedPlantName();
    }

    public String getBaseUrl() {
        return com.labdigitiser.BuildConfig.LABDIGITISER_BASE_URL;
    }

    private String getNonEmptyString(JsonObject object, String key) {
        if (object == null || key == null || !object.has(key) || object.get(key).isJsonNull()) {
            return null;
        }

        String value = object.get(key).getAsString();
        return value == null || value.trim().isEmpty() ? null : value.trim();
    }
}
