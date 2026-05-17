package ai;

import util.JsonParser;

public class ReportAnalyzer {
    public interface ReportCallback {
        void onSuccess(String notes);
        void onError(String error);
    }

    public void generateReport(String problemTitle, int coverageScore, int discScore, int stressScore, ReportCallback callback) {
        new Thread(() -> {
            try {
                String prompt = "Bạn là chuyên gia kiểm định chất lượng đề thi. Bộ testcase của bài '" + problemTitle + "' " +
                        "vừa đạt được số điểm sau:\n" +
                        "- Độ bao phủ: " + coverageScore + "/100\n" +
                        "- Khả năng bắt lỗi (Discrimination): " + discScore + "/100\n" +
                        "- Khả năng ép quá thời gian (Stress): " + stressScore + "/100\n" +
                        "Hãy viết 1 đoạn nhận xét ngắn gọn (tiếng Việt), đánh giá chất lượng và đưa ra lời khuyên. Không dùng markdown.";

                String rawAiResponse = GeminiClient.sendPrompt(prompt);
                String cleanNotes = JsonParser.extractGeminiText(rawAiResponse);
                callback.onSuccess(cleanNotes);
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }
}