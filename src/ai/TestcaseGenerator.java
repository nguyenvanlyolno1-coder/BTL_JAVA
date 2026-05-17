package ai;

public class TestcaseGenerator {

    public interface TestcaseCodeCallback {
        void onSuccess(String cppCode);
        void onError(String message);
    }

    public void generateCppCode(int problemId, String content, String customNote, int numTestcases, TestcaseCodeCallback callback) {
        new Thread(() -> {
            try {
                String prompt = "Bạn là chuyên gia Problem Setter. Dựa vào đề bài sau, hãy viết MỘT mã nguồn C++ đóng vai trò là Generator.\n" +
                        "=== ĐỀ BÀI ===\n" + content + "\n\n" +
                        "=== YÊU CẦU CHO CODE C++ (QUAN TRỌNG) ===\n" +
                        "1. Bắt buộc include <iostream>, <vector>, <string>, <algorithm> và \"testlib.h\".\n" +
                        "2. Trong hàm main, gọi registerGen(argc, argv, 1);\n" +
                        "3. Viết vòng lặp để sinh ra đúng " + numTestcases + " testcases hợp lệ.\n" +
                        "   - Phân bổ đều độ khó thành 4 nhóm - (group_type): 'Corner', 'Small', 'Random', 'Stress'.\n" +
                        "   - ĐẶC BIỆT LƯU Ý CHO NHÓM 'Stress': Bạn PHẢI TỰ ĐỌC phần 'Giới hạn' của đề bài, tìm ra giá trị lớn nhất cho phép của các biến (ví dụ N <= 10^5 thì giá trị trần là 100000). Sau đó GÁN CỨNG các biến bằng chính giá trị trần đó. Tuyệt đối không dùng random cho các biến kích thước ở nhóm Stress để đảm bảo bài toán đạt đỉnh hiệu năng tối đa.\n" +
                        "4. Generator phải TỰ TÍNH TOÁN Output đúng cho từng Input bằng thuật toán tối ưu (Ưu tiên O(N log N) hoặc O(N)).\n" +
                        "5. In ra màn hình stdout DUY NHẤT một mảng JSON chuẩn.\n\n" +
                        "=== QUY TẮC ÉP BUỘC VỀ KIỂU DỮ LIỆU & TESTLIB (ĐỂ TRÁNH LỖI BIÊN DỊCH) ===\n" +
                        "- BẮT BUỘC dùng `long long` cho các giá trị có thể vượt quá 2*10^9 (như giá tiền, tổng tích lũy).\n" +
                        "- Khi gọi `rnd.next(L, R)`, hai tham số L và R PHẢI cùng kiểu dữ liệu. Nếu R là long long (ví dụ 10^9), hãy dùng 1LL cho L: `rnd.next(1LL, 1000000000LL)`.\n" +
                        "- Tuyệt đối tránh trộn lẫn int và long long trong hàm `rnd.next()` để không gây lỗi 'ambiguous overload'.\n\n" +
                        "=== QUY TẮC ÉP BUỘC VỀ JSON (NẾU VI PHẠM SẼ BỊ LỖI UNTERMINATED STRING) ===\n" +
                        "- BẠN BẮT BUỘC PHẢI VIẾT một hàm `string escapeJson(string s)` để replace các ký tự đặc biệt.\n" +
                        "- Trong hàm escapeJson: Ký tự '\\n' đổi thành \"\\\\n\", ký tự '\"' đổi thành \"\\\\\\\"\", ký tự '\\\\' đổi thành \"\\\\\\\\\".\n" +
                        "- Dữ liệu Input và Output BẮT BUỘC phải được cho qua hàm escapeJson trước khi in vào JSON.\n" +
                        "- TUYỆT ĐỐI KHÔNG để dư dấu phẩy ',' ở testcase cuối cùng.\n" +
                        "- Định dạng in ra phải là: [ {\"group_type\": \"...\", \"input_data\": \"...\", \"expected_output\": \"...\"} ]\n" +
                        "CHỈ trả về CODE C++ THUẦN TÚY, KHÔNG markdown, KHÔNG giải thích.";

                if (customNote != null && !customNote.isEmpty()) {
                    prompt += "\n\n=== LƯU Ý BỔ SUNG TỪ NGƯỜI DÙNG ===\n" + customNote;
                }

                String rawResponse = GeminiClient.sendPrompt(prompt);
                // Dọn dẹp Markdown nếu AI lỡ tay thêm vào
                String cppCode = rawResponse.replaceAll("```cpp\\s*", "")
                        .replaceAll("```c\\+\\+\\s*", "")
                        .replaceAll("```\\s*", "")
                        .trim();

                callback.onSuccess(cppCode);
            } catch (Exception e) {
                callback.onError(e.getMessage());
            }
        }).start();
    }
}