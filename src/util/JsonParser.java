package util;

import org.json.JSONArray;
import org.json.JSONObject;

public class JsonParser {

    public static String extractGeminiText(String rawJson) {
        try {
            JSONObject jsonObject = new JSONObject(rawJson);

            JSONArray candidates = jsonObject.getJSONArray("candidates");
            if (candidates.length() > 0) {
                JSONObject firstCandidate = candidates.getJSONObject(0);
                JSONObject content = firstCandidate.getJSONObject("content");
                JSONArray parts = content.getJSONArray("parts");

                if (parts.length() > 0) {
                    JSONObject firstPart = parts.getJSONObject(0);
                    return firstPart.getString("text");
                }
            }
        } catch (Exception e) {
            System.err.println("Lỗi khi bóc tách JSON: " + e.getMessage());
            System.err.println("JSON Gốc: " + rawJson);
        }
        return "Không thể trích xuất kết quả từ AI.";
    }
    public static String cleanJson(String raw) {
        if (raw == null) return "[]";
        String processed = raw.trim();

        // Xóa các thẻ markdown nếu AI (hoặc C++) lỡ in ra
        if (processed.startsWith("```json")) {
            processed = processed.replaceFirst("```json", "");
        } else if (processed.startsWith("```")) {
            processed = processed.replaceFirst("```", "");
        }

        if (processed.endsWith("```")) {
            processed = processed.substring(0, processed.lastIndexOf("```"));
        }

        return processed.trim();
    }
    public static java.util.List<model.Testcase> parseTestcaseList(String jsonString, int problemId) {
        java.util.List<model.Testcase> list = new java.util.ArrayList<>();
        try {
            org.json.JSONArray array = new org.json.JSONArray(jsonString);
            for (int i = 0; i < array.length(); i++) {
                org.json.JSONObject obj = array.getJSONObject(i);

                model.Testcase tc = new model.Testcase();
                tc.setProblemId(problemId);
                tc.setInputData(obj.optString("input_data", ""));
                tc.setExpectedOutput(obj.optString("expected_output", ""));

                if (obj.has("group_type")) {
                    tc.setGroupType(obj.getString("group_type"));
                } else {
                    if (i < 2) {
                        tc.setGroupType("Corner");
                    } else if (i == array.length() - 1) {
                        tc.setGroupType("Stress");
                    } else {
                        tc.setGroupType("Random");
                    }
                }

                list.add(tc);
            }
        } catch (Exception e) {
            System.err.println("[JsonParser] Lỗi parse JSON Testcase: " + e.getMessage());
        }
        return list;
    }
}