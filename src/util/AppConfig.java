package util;

import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public class AppConfig {
    private static final Properties properties = new Properties();

    static {
        try (InputStream input = new FileInputStream("application.properties")) {
            properties.load(input);
            System.out.println("[AppConfig] Tải cấu hình application.properties thành công.");
        } catch (IOException ex) {
            System.err.println("[AppConfig] Lỗi: Không tìm thấy file application.properties ở thư mục gốc!");
        }
    }

    public static String getDbUrl() {
        return properties.getProperty("db.url", "jdbc:postgresql://localhost:5432/testcase_db");
    }

    public static String getDbUsername() {
        return properties.getProperty("db.username", "postgres");
    }

    public static String getDbPassword() {
        return properties.getProperty("db.password", "");
    }

    public static String getGeminiApiKey() {
        return properties.getProperty("gemini.api.key", "");
    }

    public static int getJudgeTimeoutMs() {
        return Integer.parseInt(properties.getProperty("judge.timeout.ms", "5000"));
    }
}