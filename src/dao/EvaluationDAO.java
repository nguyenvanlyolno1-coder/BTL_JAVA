package dao;

import model.Evaluation;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class EvaluationDAO {


    // INSERT - Lưu kết quả đánh giá mới


    public Evaluation insert(Evaluation eval) {
        String sql = "INSERT INTO evaluations " +
                "(problem_id, coverage_score, discrimination_score, " +
                " stress_score, overall_score, notes) " +
                "VALUES (?, ?, ?, ?, ?, ?) RETURNING id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt   (1, eval.getProblemId());
            ps.setInt   (2, eval.getCoverageScore());
            ps.setInt   (3, eval.getDiscriminationScore());
            ps.setInt   (4, eval.getStressScore());
            ps.setInt   (5, eval.getOverallScore());
            ps.setString(6, eval.getNotes());

            ResultSet rs = ps.executeQuery();
            if (rs.next()) eval.setId(rs.getInt("id"));
            return eval;

        } catch (SQLException e) {
            System.err.println("[EvaluationDAO] Lỗi insert: " + e.getMessage());
            return null;
        }
    }


    // SELECT - Lấy kết quả đánh giá mới nhất của 1 bài



    public Evaluation findLatestByProblemId(int problemId) {
        String sql = "SELECT * FROM evaluations WHERE problem_id = ? " +
                "ORDER BY evaluated_at DESC LIMIT 1";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, problemId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);

        } catch (SQLException e) {
            System.err.println("[EvaluationDAO] Lỗi findLatest: " + e.getMessage());
        }
        return null;
    }


    public List<Evaluation> findAllByProblemId(int problemId) {
        List<Evaluation> list = new ArrayList<>();
        String sql = "SELECT * FROM evaluations WHERE problem_id = ? " +
                "ORDER BY evaluated_at ASC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, problemId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));

        } catch (SQLException e) {
            System.err.println("[EvaluationDAO] Lỗi findAll: " + e.getMessage());
        }
        return list;
    }

    // HELPER


    private Evaluation mapRow(ResultSet rs) throws SQLException {
        Evaluation e = new Evaluation();
        e.setId                  (rs.getInt      ("id"));
        e.setProblemId           (rs.getInt      ("problem_id"));
        e.setCoverageScore       (rs.getInt      ("coverage_score"));
        e.setDiscriminationScore (rs.getInt      ("discrimination_score"));
        e.setStressScore         (rs.getInt      ("stress_score"));
        e.setOverallScore        (rs.getInt      ("overall_score"));
        e.setNotes               (rs.getString   ("notes"));
        e.setEvaluatedAt         (rs.getTimestamp("evaluated_at"));
        return e;
    }
}