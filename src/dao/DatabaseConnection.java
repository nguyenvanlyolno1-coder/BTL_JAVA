package dao;

import util.AppConfig;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {


    private static Connection connection = null;

    private DatabaseConnection() {}

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("org.postgresql.Driver");


                String url = AppConfig.getDbUrl();
                String user = AppConfig.getDbUsername();
                String password = AppConfig.getDbPassword();

                connection = DriverManager.getConnection(url, user, password);
                System.out.println("[DB] Kết nối PostgreSQL thành công!");

            } catch (ClassNotFoundException e) {
                throw new SQLException("Không tìm thấy PostgreSQL Driver.", e);
            }
        }
        return connection;
    }

    public static void closeConnection() {
        if (connection != null) {
            try {
                if (!connection.isClosed()) {
                    connection.close();
                    System.out.println("[DB] Đã đóng kết nối PostgreSQL");
                }
            } catch (SQLException e) {
                System.err.println("[DB] Lỗi khi đóng kết nối: " + e.getMessage());
            }
        }
    }

    public static boolean testConnection() {
        try {
            Connection conn = getConnection();
            return conn != null && conn.isValid(2);
        } catch (SQLException e) {
            System.err.println("[DB] Test kết nối thất bại: " + e.getMessage());
            return false;
        }
    }
}