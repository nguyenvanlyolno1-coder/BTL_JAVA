package ai;

import util.AppConfig;
import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class GeminiClient {
    private static final String API_URL = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=";


    public static String sendPrompt(String promptText) throws Exception {
        String apiKey = AppConfig.getGeminiApiKey();
        if (apiKey == null || apiKey.isEmpty()) {
            throw new Exception("Chưa cấu hình Gemini API Key trong application.properties");
        }

        URL url = new URL(API_URL + apiKey);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();

        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
        conn.setDoOutput(true);

        JSONObject textPart = new JSONObject();
        textPart.put("text", promptText);

        JSONObject partsObj = new JSONObject();
        JSONArray partsArray = new JSONArray();
        partsArray.put(textPart);
        partsObj.put("parts", partsArray);

        JSONArray contentsArray = new JSONArray();
        contentsArray.put(partsObj);

        JSONObject requestBody = new JSONObject();
        requestBody.put("contents", contentsArray);

        String jsonBody = requestBody.toString();


        try (OutputStream os = conn.getOutputStream()) {
            byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
            os.write(input, 0, input.length);
        }

        int responseCode = conn.getResponseCode();
        if (responseCode != HttpURLConnection.HTTP_OK) {
            try (BufferedReader errBr = new BufferedReader(
                    new InputStreamReader(conn.getErrorStream(), StandardCharsets.UTF_8))) {
                StringBuilder errorDetail = new StringBuilder();
                String line;
                while ((line = errBr.readLine()) != null) {
                    errorDetail.append(line.trim());
                }
                throw new Exception("Lỗi từ Google (HTTP " + responseCode + "): " + errorDetail.toString());
            }
        }

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(
                new InputStreamReader(conn.getInputStream(), StandardCharsets.UTF_8))) {
            String responseLine;
            while ((responseLine = br.readLine()) != null) {
                response.append(responseLine.trim());
            }
        }

        return response.toString();
    }
}