package ai;

import dao.CheckerDAO;
import model.Checker;


public class CheckerGenerator {

    private final CheckerDAO checkerDAO;

    public CheckerGenerator() {
        this.checkerDAO = new CheckerDAO();
    }


    public void generate(int problemId, String problemContent,
                         String reason, GeminiTask.GeminiCallback callback) {

        String prompt =
                "Bạn là chuyên gia Problem Setter chuyên viết Checker C++ bằng thư viện testlib.h cho Online Judge.\n" +
                        "Chỉ trả về CODE C++ thuần túy, KHÔNG có markdown, KHÔNG giải thích, KHÔNG bọc trong ```cpp.\n\n" +
                        "Viết checker C++ cho bài toán sau:\n" +
                        "=== ĐỀ BÀI ===\n" + problemContent + "\n\n" +
                        "=== LÝ DO CẦN SPECIAL JUDGE ===\n" + reason + "\n\n" +
                        "=== YÊU CẦU BẮT BUỘC CHUẨN TESTLIB.H ===\n" +
                        "1. BẮT BUỘC phải có `#include \"testlib.h\"` ở đầu file.\n" +
                        "2. Trong hàm `main(int argc, char* argv[])`, dòng đầu tiên BẮT BUỘC phải gọi `registerTestlibCmd(argc, argv);`.\n" +
                        "3. Sử dụng các stream chuẩn của testlib đã được tự động liên kết:\n" +
                        "   - `inf`: để đọc input gốc của đề bài.\n" +
                        "   - `ouf`: để đọc output do thí sinh in ra.\n" +
                        "   - `ans`: để đọc output mẫu (đáp án chuẩn của hệ thống).\n" +
                        "4. QUY TẮC ĐỌC DỮ LIỆU & XỬ LÝ NGOẠI LỆ (CỰC KỲ QUAN TRỌNG):\n" +
                        "   - TUYỆT ĐỐI KHÔNG SỬ DỤNG `try...catch` trong C++. Thư viện testlib.h không sử dụng cơ chế Exception.\n" +
                        "   - TUYỆT ĐỐI KHÔNG tự bịa ra các class lỗi như `UnexpectedEofException` hay `CharExpectedException`.\n" +
                        "   - Hãy gọi trực tiếp các hàm như `ouf.readInt()`, `ouf.readLong()`, `ouf.readWord()`. Nếu thí sinh in thiếu dữ liệu (EOF) hoặc sai định dạng (chữ thay vì số), testlib sẽ TỰ ĐỘNG kết thúc chương trình và văng mã lỗi WA/PE. Bạn không cần và không được phép bắt lỗi thủ công.\n" +
                        "5. Đánh giá kết quả bằng các hàm quitf:\n" +
                        "   - Nếu output thí sinh ĐÚNG, gọi `quitf(_ok, \"Đúng\");`\n" +
                        "   - Nếu output thí sinh SAI, gọi `quitf(_wa, \"Sai: [lý do chi tiết]\");`\n" +
                        "   - Nếu phát hiện đáp án chuẩn bị sai/thiếu, gọi `quitf(_fail, \"Lỗi đáp án chuẩn\");`\n" +
                        "6. Ở cuối quá trình kiểm tra, luôn nhớ gọi `ouf.readEof();` để đảm bảo thí sinh không in thừa dữ liệu rác ở cuối file.";

        GeminiTask.GeminiCallback wrappedCallback = new GeminiTask.GeminiCallback() {

            @Override
            public void onSuccess(String rawResult) {
                try {
                    // Bóc tách lấy text từ JSON trước
                    String extractedText = util.JsonParser.extractGeminiText(rawResult);

                    // Làm sạch markdown
                    String cleanCode = extractedText
                            .replaceAll("```cpp\\s*", "")
                            .replaceAll("```c\\+\\+\\s*", "")
                            .replaceAll("```\\s*", "")
                            .trim();

                    // Lưu vào DB
                    saveChecker(problemId, cleanCode);

                    // Gọi callback gốc của UI
                    callback.onSuccess(cleanCode);
                } catch (Exception e) {
                    callback.onError("Lỗi parse dữ liệu từ AI: " + e.getMessage());
                }
            }

            @Override
            public void onError(String errorMessage) {
                callback.onError(errorMessage);
            }
        };

        GeminiTask task = new GeminiTask(prompt, wrappedCallback);
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        thread.setName("gen-checker-" + problemId);
        thread.start();
    }


    private void saveChecker(int problemId, String checkerCode) {
        Checker existing = checkerDAO.findByProblemId(problemId);

        if (existing != null) {
            checkerDAO.updateCheckerCode(problemId, checkerCode);
            System.out.println("[CheckerGenerator] Đã cập nhật checker cho problem " + problemId);
        } else {
            Checker checker = new Checker();
            checker.setProblemId(problemId);
            checker.setCheckerCode(checkerCode);
            checker.setCheckerType("SPECIAL_JUDGE");
            checker.setLanguage("CPP");
            checkerDAO.insert(checker);
            System.out.println("[CheckerGenerator] Đã lưu checker mới cho problem " + problemId);
        }
    }


    public Checker getChecker(int problemId) {
        return checkerDAO.findByProblemId(problemId);
    }
}