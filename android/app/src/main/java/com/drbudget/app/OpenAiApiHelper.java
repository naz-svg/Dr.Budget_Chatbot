package com.drbudget.app;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class OpenAiApiHelper {

    // Replace with your real key in a secure way before production.
    private static final String API_KEY = "YOUR_API_KEY";
    private static final String API_URL = "https://api.openai.com/v1/chat/completions";
    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");

    private final OkHttpClient client = new OkHttpClient();

    public interface ChatCallback {
        void onSuccess(String reply);
        void onError(String errorMessage);
    }

    public boolean isConfigured() {
        return API_KEY != null && !API_KEY.trim().isEmpty() && !"YOUR_API_KEY".equals(API_KEY);
    }

    public void sendMessage(String userMessage, ChatCallback callback) {
        JSONObject bodyJson = new JSONObject();
        try {
            bodyJson.put("model", "gpt-4.1-mini");

            JSONArray messages = new JSONArray();
            JSONObject system = new JSONObject();
            system.put("role", "system");
            system.put("content", "You are Dr. Budget, a friendly finance assistant for students.");
            messages.put(system);

            JSONObject user = new JSONObject();
            user.put("role", "user");
            user.put("content", userMessage);
            messages.put(user);

            bodyJson.put("messages", messages);
            bodyJson.put("temperature", 0.6);
            bodyJson.put("max_tokens", 180);
        } catch (JSONException e) {
            callback.onError("Failed to build request.");
            return;
        }

        RequestBody requestBody = RequestBody.create(bodyJson.toString(), JSON);
        Request request = new Request.Builder()
                .url(API_URL)
                .addHeader("Authorization", "Bearer " + API_KEY)
                .addHeader("Content-Type", "application/json")
                .post(requestBody)
                .build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError("Network error. Please try again.");
            }

            @Override
            public void onResponse(Call call, Response response) throws IOException {
                String responseBody = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful()) {
                    callback.onError("API error: " + response.code());
                    return;
                }

                try {
                    JSONObject json = new JSONObject(responseBody);
                    JSONArray choices = json.getJSONArray("choices");
                    if (choices.length() == 0) {
                        callback.onError("No response from assistant.");
                        return;
                    }

                    JSONObject firstChoice = choices.getJSONObject(0);
                    JSONObject message = firstChoice.getJSONObject("message");
                    String content = message.optString("content", "").trim();
                    if (content.isEmpty()) {
                        callback.onError("Empty response from assistant.");
                    } else {
                        callback.onSuccess(content);
                    }
                } catch (JSONException e) {
                    callback.onError("Failed to read API response.");
                }
            }
        });
    }
}
