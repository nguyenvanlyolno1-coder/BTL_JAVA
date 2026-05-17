package ai;

import model.Problem;
import util.AppConfig;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.swing.SwingUtilities;

public class ProblemAnalyzer {

    private static final String API_URL =
            "https://generativelanguage.googleapis.com/v1beta/models/" +
                    "gemini-2.5-flash:generateContent?key=";

    public void analyze(String rawContent, GeminiTask.GeminiCallback callback) {
        String prompt =
                "Bạn là chuyên gia Competitive Programming. Hãy phân tích đề bài sau " +
                        "và trả về cấu trúc JSON gồm các trường: title, description, " +
                        "input_format, output_format, constraints, examples.\n" +
                        "Đề bài:\n" + rawContent;

        GeminiTask task = new GeminiTask(prompt, callback);
        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    public void analyzeImageProblem(Problem problem, byte[] imageBytes,
                                    String mimeType,
                                    GeminiTask.GeminiCallback callback) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String base64 = Base64.getEncoder()
                            .encodeToString(imageBytes);

                    String requestBody = buildVisionRequest(base64, mimeType);

                    String rawResponse = sendPost(requestBody);

                    if (rawResponse == null) {
                        notifyError("Không nhận được phản hồi từ Gemini Vision",
                                callback);
                        return;
                    }

                    final String result = rawResponse;
                    SwingUtilities.invokeLater(new Runnable() {
                        @Override
                        public void run() {
                            callback.onSuccess(result);
                        }
                    });

                } catch (Exception e) {
                    notifyError("Lỗi Vision API: " + e.getMessage(), callback);
                }
            }
        }).start();
    }


    private String buildVisionRequest(String base64Image, String mimeType) {
        String prompt = escapeJson(
                "Bạn là chuyên gia đọc đề lập trình thi đấu IOI/ICPC.\n" +
                        "Trích xuất toàn bộ nội dung từ ảnh đề thi này.\n" +
                        "Trả về JSON với cấu trúc:\n" +
                        "{\n" +
                        "  \"title\": \"tên bài\",\n" +
                        "  \"time_limit_ms\": 2000,\n" +
                        "  \"memory_limit_mb\": 256,\n" +
                        "  \"description\": \"mô tả đầy đủ\",\n" +
                        "  \"input_format\": \"định dạng input\",\n" +
                        "  \"output_format\": \"định dạng output\",\n" +
                        "  \"constraints\": [\"ràng buộc 1\"],\n" +
                        "  \"examples\": [{\"input\": \"...\", \"output\": \"...\"}]\n" +
                        "}\n" +
                        "Chú ý giữ nguyên công thức toán, ký hiệu đặc biệt."
        );

        return "{\n" +
                "  \"contents\": [{\n" +
                "    \"parts\": [\n" +
                "      {\n" +
                "        \"inline_data\": {\n" +
                "          \"mime_type\": \"" + mimeType + "\",\n" +
                "          \"data\": \"" + base64Image + "\"\n" +
                "        }\n" +
                "      },\n" +
                "      {\"text\": \"" + prompt + "\"}\n" +
                "    ]\n" +
                "  }],\n" +
                "  \"generationConfig\": {\n" +
                "    \"temperature\": 0.1,\n" +
                "    \"maxOutputTokens\": 4096\n" +
                "  }\n" +
                "}";
    }

    private String sendPost(String requestBody) {
        String apiKey = AppConfig.getGeminiApiKey();
        HttpURLConnection conn = null;

        try {
            URL url = new URL(API_URL + apiKey);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type",
                    "application/json; charset=UTF-8");
            conn.setDoOutput(true);
            conn.setConnectTimeout(15_000);
            conn.setReadTimeout(60_000);


            try (OutputStream os = conn.getOutputStream()) {
                os.write(requestBody.getBytes(StandardCharsets.UTF_8));
                os.flush();
            }


            int status = conn.getResponseCode();
            if (status != 200) {
                System.err.println("[ProblemAnalyzer] HTTP lỗi: " + status);
                return null;
            }


            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(
                    new InputStreamReader(conn.getInputStream(),
                            StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line.trim());
            }

            return sb.toString();

        } catch (Exception e) {
            System.err.println("[ProblemAnalyzer] Lỗi HTTP: " + e.getMessage());
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }



    private String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private void notifyError(String msg, GeminiTask.GeminiCallback callback) {
        System.err.println("[ProblemAnalyzer] " + msg);
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                callback.onError(msg);
            }
        });
    }
}