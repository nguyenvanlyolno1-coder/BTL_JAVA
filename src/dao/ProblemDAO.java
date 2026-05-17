package dao;

import model.Problem;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;


public class ProblemDAO {

    // INSERT - Thêm đề thi mới

    public Problem insert(Problem problem) {
        // RETURNING id: PostgreSQL trả về id vừa insert
        String sql = "INSERT INTO problems " +
                "(title, source, input_type, raw_content, parsed_content, " +
                " time_limit, memory_limit) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?) RETURNING id";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            // Gán giá trị vào từng dấu ? theo thứ tự
            ps.setString(1, problem.getTitle());
            ps.setString(2, problem.getSource());
            ps.setString(3, problem.getInputType());
            ps.setString(4, problem.getRawContent());
            ps.setString(5, problem.getParsedContent());
            ps.setInt   (6, problem.getTimeLimit());
            ps.setInt   (7, problem.getMemoryLimit());


            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                problem.setId(rs.getInt("id"));
                System.out.println("[ProblemDAO] Đã lưu: " + problem.getTitle()
                        + " (id=" + problem.getId() + ")");
            }
            return problem;

        } catch (SQLException e) {
            System.err.println("[ProblemDAO] Lỗi insert: " + e.getMessage());
            return null;
        }
    }


    // SELECT ALL - Lấy tất cả đề thi



    public List<Problem> findAll() {
        List<Problem> list = new ArrayList<>();
        String sql = "SELECT * FROM problems ORDER BY created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();

             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {


            while (rs.next()) {
                list.add(mapRow(rs));  // chuyển 1 dòng DB → Problem object
            }

        } catch (SQLException e) {
            System.err.println("[ProblemDAO] Lỗi findAll: " + e.getMessage());
        }
        return list;
    }


    // SELECT BY ID - Tìm đề thi theo ID



    public Problem findById(int id) {
        String sql = "SELECT * FROM problems WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();

            if (rs.next()) {
                return mapRow(rs);
            }

        } catch (SQLException e) {
            System.err.println("[ProblemDAO] Lỗi findById: " + e.getMessage());
        }
        return null;
    }


    // SELECT BY SOURCE - Lọc theo IOI / ICPC / OTHER


    public List<Problem> findBySource(String source) {
        List<Problem> list = new ArrayList<>();
        String sql = "SELECT * FROM problems WHERE source = ? ORDER BY created_at DESC";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, source);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }

        } catch (SQLException e) {
            System.err.println("[ProblemDAO] Lỗi findBySource: " + e.getMessage());
        }
        return list;
    }


    // UPDATE - Cập nhật parsed_content sau khi AI phân tích xong



    public boolean updateParsedContent(int problemId, String parsedContent) {
        String sql = "UPDATE problems SET parsed_content = ? WHERE id = ?";

        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, parsedContent);
            ps.setInt   (2, problemId);

            // executeUpdate trả về số dòng bị ảnh hưởng
            int rowsAffected = ps.executeUpdate();
            return rowsAffected > 0;

        } catch (SQLException e) {
            System.err.println("[ProblemDAO] Lỗi updateParsedContent: " + e.getMessage());
            return false;
        }
    }


    // DELETE - Xóa đề thi (cascade sẽ xóa testcase, submission liên quan)


    public boolean delete(int id) {
        String sql = "DELETE FROM problems WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }


    // COUNT - Đếm tổng số đề


    public int count() {
        String sql = "SELECT COUNT(*) FROM problems";

        try (Connection conn = DatabaseConnection.getConnection();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            if (rs.next()) return rs.getInt(1);

        } catch (SQLException e) {
            System.err.println("[ProblemDAO] Lỗi count: " + e.getMessage());
        }
        return 0;
    }


    // HELPER - Chuyển 1 dòng ResultSet → Problem object



    private Problem mapRow(ResultSet rs) throws SQLException {
        Problem p = new Problem();
        p.setId            (rs.getInt      ("id"));
        p.setTitle         (rs.getString   ("title"));
        p.setSource        (rs.getString   ("source"));
        p.setInputType     (rs.getString   ("input_type"));
        p.setRawContent    (rs.getString   ("raw_content"));
        p.setParsedContent (rs.getString   ("parsed_content"));
        p.setTimeLimit     (rs.getInt      ("time_limit"));
        p.setMemoryLimit   (rs.getInt      ("memory_limit"));
        p.setCreatedAt     (rs.getTimestamp("created_at"));
        return p;
    }

    public Problem findByTitle(String title) {
        String sql = "SELECT * FROM problems WHERE title = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, title);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) return mapRow(rs);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return null;
    }

    // 2. Cập nhật đề bài đã có (Update)
    public boolean update(Problem p) {
        String sql = "UPDATE problems SET title = ?, raw_content = ?, parsed_content = ? WHERE id = ?";
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getTitle());
            ps.setString(2, p.getRawContent());
            ps.setString(3, p.getParsedContent());
            ps.setInt(4, p.getId());
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }
}
