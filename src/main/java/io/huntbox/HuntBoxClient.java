package io.huntbox;

import burp.api.montoya.MontoyaApi;
import burp.api.montoya.http.HttpService;
import burp.api.montoya.http.message.HttpRequestResponse;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.awt.Color;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class HuntBoxClient {

    private final MontoyaApi api;
    private final HttpClient httpClient;
    private final Gson gson;
    private final HuntBoxState state = HuntBoxState.getInstance();

    private static final String BASE_URL = "https://app.huntbox.io";
    private static final String API_PREFIX = "/api/v1/integrations/burp/";

    public static final String REQUEST_TYPE = "REQUEST";
    public static final String ENDPOINT_TYPE = "ENDPOINT";

    public HuntBoxClient(MontoyaApi api) {
        this.api = api;
        this.httpClient =
            HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
        this.gson = new Gson();
    }

    public boolean fetchBoxes() {
        String errorContextMessage = "Failed to load boxes: ";

        try {
            String apiToken = state.getApiToken();
            String url = BASE_URL + API_PREFIX + "boxes";

            HttpRequest request =
                HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiToken)
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            int statusCode = response.statusCode();

            // Success
            if (statusCode == 200) {
                List<Box> boxes = parseBoxes(response.body());
                state.setBoxes(boxes);

                return true;
            }

            if (statusCode >= 400) {
                if (statusCode == 401 || statusCode == 403) {
                    state.setSelectedBox(null);
                    state.setBoxes(null);
                    state.notifySelectedBoxChanged();

                    if (statusCode == 401) {
                        String unauthorizedMessage = "Invalid API Token (401 Unauthorized)";
                        HuntBoxLogger.error(api, errorContextMessage + unauthorizedMessage);
                        state.notifyHuntBoxTabStatusChange(unauthorizedMessage, Color.RED);

                        return false;
                    }
                }

                String serverMessage = extractServerMessage(response.body());
                String message = "HTTP " + statusCode;
                if (serverMessage != null) {
                    message = serverMessage;
                }

                HuntBoxLogger.error(api, errorContextMessage + message);
                state.notifyHuntBoxTabStatusChange("Error (" + message + ")", Color.RED);

                return false;
            }

            throw new Exception("Unexpected response: HTTP " + statusCode);

        } catch (Exception e) {
            String errorMessage = e.getMessage();
            if (errorMessage == null || errorMessage.isBlank()) {
                errorMessage = "Network connection failed";
            }

            HuntBoxLogger.error(api, errorContextMessage + errorMessage);
            state.notifyHuntBoxTabStatusChange("Error (" + errorMessage + ")", Color.RED);

            return false;
        }
    }

    public boolean saveToHuntBox(HttpRequestResponse requestResponse, Box box, String saveType) {
        String boxName = box.name();
        String errorContextMessage = "Failed to save to \"" + boxName + "\": ";

        StringBuilder dialogMessage = new StringBuilder();
        dialogMessage.append("Box: ").append(boxName).append("\n");
        dialogMessage.append("Type: ").append(saveType);

        try {
            String url = BASE_URL + API_PREFIX + (
                saveType.equals(REQUEST_TYPE) ? "requests" : "endpoints"
            );
            String apiToken = state.getApiToken();
            String jsonBody = buildSavePayload(requestResponse, box, saveType);

            HttpRequest request =
                HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(15))
                    .header("Accept", "application/json")
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiToken)
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            int statusCode = response.statusCode();

            // Success
            if (statusCode == 200 || statusCode == 201) {
                HuntBoxNotifier.showSuccess("HuntBox - Saved Successfully", dialogMessage.toString());

                return true;
            }

            if (statusCode >= 400) {
                String message = "HTTP " + statusCode;
                String serverMessage = extractServerMessage(response.body());
                if (serverMessage != null) {
                    message = serverMessage;
                }

                if (statusCode == 401 || statusCode == 403) {
                    state.setSelectedBox(null);
                    state.setBoxes(null);
                    state.notifySelectedBoxChanged();

                    if (statusCode == 401) {
                        message = "Invalid API Token (401 Unauthorized)";
                    }
                    state.notifyHuntBoxTabStatusChange(message, Color.RED);
                }

                dialogMessage.append("\n").append("Details: ").append(message);

                HuntBoxLogger.error(api, errorContextMessage + message);
                HuntBoxNotifier.showError("HuntBox - Save Failed", dialogMessage.toString());

                return false;
            }

            throw new Exception("Unexpected response: HTTP " + statusCode);

        } catch (Exception e) {
            String errorMessage = e.getMessage();
            if (errorMessage == null || errorMessage.isBlank()) {
                errorMessage = "Network connection failed";
            }
            dialogMessage.append("\n").append("Details: ").append(errorMessage);

            HuntBoxLogger.error(api, errorContextMessage + errorMessage);
            HuntBoxNotifier.showError("HuntBox - Save Failed", dialogMessage.toString());

            return false;
        }
    }

    private String buildSavePayload(HttpRequestResponse requestResponse, Box box, String saveType) {
        JsonObject payload = new JsonObject();

        payload.addProperty("box", box.uuid());

        HttpService httpService = requestResponse.request().httpService();

        if (httpService == null) {
            HuntBoxLogger.error(api, "Failed to get httpService from request in buildSavePayload.");

        } else {
            String domain = httpService.host();
            if (domain == null || domain.isBlank()) {
                HuntBoxLogger.error(api, "Failed to extract host domain from HttpService in buildSavePayload.");
            } else {
                payload.addProperty("domain", domain);
            }

            payload.addProperty("port", String.valueOf(httpService.port()));
        }

        String endpoint = requestResponse.request().pathWithoutQuery();
        if (endpoint == null || endpoint.isEmpty()) {
            endpoint = "/";
        }
        payload.addProperty("endpoint", endpoint);

        if (saveType.equals(REQUEST_TYPE)) {
            String rawRequest = requestResponse.request().toString();
            String rawResponse = "";

            if (requestResponse.hasResponse() && requestResponse.response() != null) {
                rawResponse = requestResponse.response().toString();
            }

            payload.addProperty("raw_request", rawRequest);
            payload.addProperty("raw_response", rawResponse);
        }

        return gson.toJson(payload);
    }

    private List<Box> parseBoxes(String responseBody) {
        try {
            Box[] boxesArray = gson.fromJson(responseBody, Box[].class);

            if (boxesArray != null) {
                return List.of(boxesArray);
            }
        } catch (Exception e) {
            HuntBoxLogger.error(api, "Failed to parse boxes: " + e.getMessage());
        }

        return new ArrayList<>();
    }

    private String extractServerMessage(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            return null;
        }

        try {
            JsonObject obj = JsonParser.parseString(responseBody).getAsJsonObject();

            if (obj.has("message") && !obj.get("message").isJsonNull()) {
                return obj.get("message").getAsString();
            }
            if (obj.has("error") && !obj.get("error").isJsonNull()) {
                return obj.get("error").getAsString();
            }
        } catch (Exception e) {
            HuntBoxLogger.error(api, "Failed to extract server message: " + e.getMessage());
        }

        return null;
    }

}