package ai;

import model.Problem;
import util.JsonParser;

public class CodeGenerator {

    public void generateACCode(String problemContent, GeminiTask.GeminiCallback callback) {
        String prompt = "Bạn là một Master Competitive Programmer. Hãy viết một đoạn code C++ (chuẩn C++14 trở lên) " +
                "giải quyết bài toán sau với thuật toán tối ưu nhất (AC Code). \n" +
                "Chỉ trả về MÃ NGUỒN C++, KHÔNG giải thích gì thêm, KHÔNG dùng markdown.\n\n" +
                "Đề bài:\n" + problemContent;

        GeminiTask task = new GeminiTask(prompt, callback);
        new Thread(task).start();
    }
}