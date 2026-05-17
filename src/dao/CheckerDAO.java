package dao;

import model.Checker;

import java.sql.*;


public class CheckerDAO {


    // INSERT


    public Checker insert(Checker checker) {
        String sql = "INSERT INTO checkers (problem_id, checker_code, checker_type, language) " +
                "VALUES (?, ?, ?, ?) RETURNING id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt   (1, checker.getProblemId());
            ps.setString(2, checker.getCheckerCode());
            ps.setString(3, checker.getCheckerType());
            ps.setString(4, checker.getLanguage());

            ResultSet rs = ps.executeQuery();
            if (rs.next()) checker.setId(rs.getInt("id"));
            return checker;

        } catch (SQLException e) {
            System.err.println("[CheckerDAO] Lỗi insert: " + e.getMessage());
            return null;
        }
    }


    // SELECT



    public Checker findByProblemId(int problemId) {
        String sql = "SELECT * FROM checkers WHERE problem_id = ? LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, problemId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                Checker c = new Checker();
                c.setId          (rs.getInt   ("id"));
                c.setProblemId   (rs.getInt   ("problem_id"));
                c.setCheckerCode (rs.getString("checker_code"));
                c.setCheckerType (rs.getString("checker_type"));
                c.setLanguage    (rs.getString("language"));
                return c;
            }

        } catch (SQLException e) {
            System.err.println("[CheckerDAO] Lỗi findByProblemId: " + e.getMessage());
        }
        return null;
    }


    // UPDATE - Cập nhật code checker (nếu AI sinh lại)


    public boolean updateCheckerCode(int problemId, String newCode) {
        String sql = "UPDATE checkers SET checker_code = ? WHERE problem_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, newCode);
            ps.setInt   (2, problemId);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("[CheckerDAO] Lỗi update: " + e.getMessage());
            return false;
        }
    }


    // DELETE


    public boolean deleteByProblemId(int problemId) {
        String sql = "DELETE FROM checkers WHERE problem_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, problemId);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("[CheckerDAO] Lỗi delete: " + e.getMessage());
            return false;
        }
    }
}