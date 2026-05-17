package dao;

import model.Testcase;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class TestcaseDAO {


    // INSERT SINGLE


    public Testcase insert(Testcase tc) {
        String sql = "INSERT INTO testcases " +
                "(problem_id, input_data, expected_output, is_sample, " +
                " group_type, strength_score, created_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt    (1, tc.getProblemId());
            ps.setString (2, tc.getInputData());
            ps.setString (3, tc.getExpectedOutput());
            ps.setBoolean(4, tc.isSample());
            ps.setString (5, tc.getGroupType());
            ps.setInt    (6, tc.getStrengthScore());
            ps.setString (7, tc.getCreatedBy());

            ResultSet rs = ps.executeQuery();
            if (rs.next()) tc.setId(rs.getInt("id"));
            return tc;

        } catch (SQLException e) {
            System.err.println("[TestcaseDAO] Lỗi insert: " + e.getMessage());
            return null;
        }
    }


    // INSERT BATCH - Lưu nhiều testcase cùng lúc (dùng sau khi AI sinh)



    public int insertBatch(List<Testcase> testcases) {
        if (testcases == null || testcases.isEmpty()) return 0;

        String sql = "INSERT INTO testcases " +
                "(problem_id, input_data, expected_output, is_sample, " +
                " group_type, strength_score, created_by) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?)";


        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false);   // Bắt đầu transaction thủ công

            PreparedStatement ps = conn.prepareStatement(sql);
            for (Testcase tc : testcases) {
                ps.setInt    (1, tc.getProblemId());
                ps.setString (2, tc.getInputData());
                ps.setString (3, tc.getExpectedOutput());
                ps.setBoolean(4, tc.isSample());
                ps.setString (5, tc.getGroupType());
                ps.setInt    (6, tc.getStrengthScore());
                ps.setString (7, tc.getCreatedBy() != null ? tc.getCreatedBy() : "AI");
                ps.addBatch();
            }

            int[] results = ps.executeBatch();
            conn.commit();
            conn.setAutoCommit(true);

            System.out.println("[TestcaseDAO] Đã batch insert " +
                    results.length + " testcase");
            return results.length;

        } catch (SQLException e) {
            System.err.println("[TestcaseDAO] Lỗi batch insert: " + e.getMessage());

            try {
                if (conn != null) {
                    conn.rollback();
                    conn.setAutoCommit(true);
                }
            } catch (SQLException ex) {
                System.err.println("[TestcaseDAO] Lỗi rollback: " + ex.getMessage());
            }
            return 0;
        }
    }


    // SELECT - Lấy testcase theo problem_id



    public List<Testcase> findByProblemId(int problemId) {
        List<Testcase> list = new ArrayList<>();
        // ORDER BY group_type: CORNER → SMALL → SPECIAL → STRESS (abc)
        String sql = "SELECT * FROM testcases WHERE problem_id = ? " +
                "ORDER BY group_type, id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, problemId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));

        } catch (SQLException e) {
            System.err.println("[TestcaseDAO] Lỗi findByProblemId: " + e.getMessage());
        }
        return list;
    }


    public List<Testcase> findByGroup(int problemId, String groupType) {
        List<Testcase> list = new ArrayList<>();
        String sql = "SELECT * FROM testcases " +
                "WHERE problem_id = ? AND group_type = ? ORDER BY id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt   (1, problemId);
            ps.setString(2, groupType);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) list.add(mapRow(rs));

        } catch (SQLException e) {
            System.err.println("[TestcaseDAO] Lỗi findByGroup: " + e.getMessage());
        }
        return list;
    }


    public int countByGroup(int problemId, String groupType) {
        String sql = "SELECT COUNT(*) FROM testcases " +
                "WHERE problem_id = ? AND group_type = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt   (1, problemId);
            ps.setString(2, groupType);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return rs.getInt(1);

        } catch (SQLException e) {
            System.err.println("[TestcaseDAO] Lỗi countByGroup: " + e.getMessage());
        }
        return 0;
    }



    public boolean updateStrengthScore(int testcaseId, int score) {
        String sql = "UPDATE testcases SET strength_score = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, score);
            ps.setInt(2, testcaseId);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            System.err.println("[TestcaseDAO] Lỗi updateStrengthScore: " + e.getMessage());
            return false;
        }
    }


    public int deleteByProblemId(int problemId) {
        String sql = "DELETE FROM testcases WHERE problem_id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, problemId);
            int deleted = ps.executeUpdate();
            System.out.println("[TestcaseDAO] Đã xóa " + deleted +
                    " testcase của problem " + problemId);
            return deleted;

        } catch (SQLException e) {
            System.err.println("[TestcaseDAO] Lỗi deleteByProblemId: " + e.getMessage());
            return 0;
        }
    }


    private Testcase mapRow(ResultSet rs) throws SQLException {
        Testcase tc = new Testcase();
        tc.setId             (rs.getInt    ("id"));
        tc.setProblemId      (rs.getInt    ("problem_id"));
        tc.setInputData      (rs.getString ("input_data"));
        tc.setExpectedOutput (rs.getString ("expected_output"));
        tc.setSample         (rs.getBoolean("is_sample"));
        tc.setGroupType      (rs.getString ("group_type"));
        tc.setStrengthScore  (rs.getInt    ("strength_score"));
        tc.setCreatedBy      (rs.getString ("created_by"));
        return tc;
    }
}