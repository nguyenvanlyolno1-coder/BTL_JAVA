package dao;

import model.Submission;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class SubmissionDAO {


    // INSERT


    public Submission insert(Submission sub) {
        String sql = "INSERT INTO submissions " +
                "(problem_id, code, language, expected_verdict) " +
                "VALUES (?, ?, ?, ?) RETURNING id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt   (1, sub.getProblemId());
            ps.setString(2, sub.getCode());
            ps.setString(3, sub.getLanguage());
            ps.setString(4, sub.getExpectedVerdict());

            ResultSet rs = ps.executeQuery();
            if (rs.next()) sub.setId(rs.getInt("id"));
            return sub;

        } catch (SQLException e) {
            System.err.println("[SubmissionDAO] Lỗi insert: " + e.getMessage());
            return null;
        }
    }


    // UPDATE VERDICT - Cập nhật kết quả sau khi chấm xong



    public boolean updateVerdict(int submissionId, String actualVerdict,
                                 int passedCount, int totalCount, String judgeMode) {
        // Đã thêm cột judge_mode vào câu SQL
        String sql = "UPDATE submissions " +
                "SET actual_verdict = ?, passed_count = ?, total_count = ?, judge_mode = ? " +
                "WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, actualVerdict);
            ps.setInt   (2, passedCount);
            ps.setInt   (3, totalCount);
            ps.setString(4, judgeMode); // Gán giá trị judge_mode
            ps.setInt   (5, submissionId);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("[SubmissionDAO] Lỗi updateVerdict: " + e.getMessage());
            return false;
        }
    }


    // SELECT


    public List<Submission> findByProblemId(int problemId) {
        List<Submission> list = new ArrayList<>();
        String sql = "SELECT * FROM submissions WHERE problem_id = ? " +
                "ORDER BY id DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, problemId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));

        } catch (SQLException e) {
            System.err.println("[SubmissionDAO] Lỗi findByProblemId: " + e.getMessage());
        }
        return list;
    }

    public Submission findById(int id) {
        String sql = "SELECT * FROM submissions WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);

        } catch (SQLException e) {
            System.err.println("[SubmissionDAO] Lỗi findById: " + e.getMessage());
        }
        return null;
    }


    // DELETE


    public boolean delete(int id) {
        String sql = "DELETE FROM submissions WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            System.err.println("[SubmissionDAO] Lỗi delete: " + e.getMessage());
            return false;
        }
    }


    // HELPER


    private Submission mapRow(ResultSet rs) throws SQLException {
        Submission s = new Submission();
        s.setId              (rs.getInt      ("id"));
        s.setProblemId       (rs.getInt      ("problem_id"));
        s.setCode            (rs.getString   ("code"));
        s.setLanguage        (rs.getString   ("language"));
        s.setExpectedVerdict (rs.getString   ("expected_verdict"));
        s.setActualVerdict   (rs.getString   ("actual_verdict"));
        s.setPassedCount     (rs.getInt      ("passed_count"));
        s.setTotalCount      (rs.getInt      ("total_count"));
        s.setSubmittedAt     (rs.getTimestamp("submitted_at"));
        s.setJudgeMode       (rs.getString   ("judge_mode"));

        return s;
    }
}