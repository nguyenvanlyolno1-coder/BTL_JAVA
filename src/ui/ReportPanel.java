package ui;

import dao.EvaluationDAO;
import dao.ProblemDAO;
import dao.SubmissionDAO;
import dao.TestcaseDAO;
import model.Evaluation;
import model.Problem;
import model.Submission;
import model.Testcase;

import javax.swing.*;
import java.awt.*;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ReportPanel extends JPanel {
    private JComboBox<Problem> cbProblems;
    private JLabel lblCoverage, lblDiscrimination, lblStress, lblOverall;
    private JTextArea txtNotes;
    private JButton btnEvaluate;
    private JProgressBar progressBar;

    private ProblemDAO problemDAO = new ProblemDAO();
    private TestcaseDAO testcaseDAO = new TestcaseDAO();
    private SubmissionDAO submissionDAO = new SubmissionDAO();
    private EvaluationDAO evaluationDAO = new EvaluationDAO();
    private ai.ReportAnalyzer reportAnalyzer = new ai.ReportAnalyzer();
    public ReportPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));
        initComponents();
    }

    private void initComponents() {
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("Chọn đề bài để xuất báo cáo:"));
        cbProblems = new JComboBox<>();
        topPanel.add(cbProblems);

        JButton btnRefresh = new JButton("Làm mới DB");
        btnRefresh.addActionListener(e -> loadProblems());
        topPanel.add(btnRefresh);
        add(topPanel, BorderLayout.NORTH);

        cbProblems.addActionListener(e -> {
            Problem selected = (Problem) cbProblems.getSelectedItem();
            if (selected != null) loadLatestEvaluation(selected.getId());
        });

        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 20, 0));


        JPanel scorePanel = new JPanel(new GridLayout(5, 1, 10, 10));
        scorePanel.setBorder(BorderFactory.createTitledBorder("Điểm Đánh Giá Bộ Testcase (0-100)"));

        Font scoreFont = new Font("Arial", Font.BOLD, 18);
        lblCoverage = new JLabel("Độ bao phủ (Coverage): --");
        lblDiscrimination = new JLabel("Độ phân loại (Discrimination): --");
        lblStress = new JLabel("Độ áp lực (Stress): --");
        lblOverall = new JLabel("ĐIỂM TỔNG HỢP: --");
        lblOverall.setForeground(Color.RED);

        lblCoverage.setFont(scoreFont);
        lblDiscrimination.setFont(scoreFont);
        lblStress.setFont(scoreFont);
        lblOverall.setFont(new Font("Arial", Font.BOLD, 22));

        scorePanel.add(lblCoverage);
        scorePanel.add(lblDiscrimination);
        scorePanel.add(lblStress);
        scorePanel.add(new JSeparator());
        scorePanel.add(lblOverall);

        centerPanel.add(scorePanel);

        JPanel notePanel = new JPanel(new BorderLayout());
        notePanel.setBorder(BorderFactory.createTitledBorder("AI Phân Tích & Góp Ý"));
        txtNotes = new JTextArea();
        txtNotes.setFont(new Font("Arial", Font.PLAIN, 14));
        txtNotes.setLineWrap(true);
        txtNotes.setWrapStyleWord(true);
        txtNotes.setBackground(new Color(245, 245, 245));
        txtNotes.setEditable(false);
        notePanel.add(new JScrollPane(txtNotes), BorderLayout.CENTER);

        centerPanel.add(notePanel);
        add(centerPanel, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new BorderLayout());
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        bottomPanel.add(progressBar, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnEvaluate = new JButton("Đánh Giá & Chấm Điểm Bộ Testcase");
        btnEvaluate.setFont(new Font("Arial", Font.BOLD, 16));
        btnEvaluate.setBackground(new Color(40, 167, 69));
        btnEvaluate.setForeground(Color.WHITE);
        btnEvaluate.setPreferredSize(new Dimension(350, 45));
        btnEvaluate.addActionListener(e -> evaluateWorkflow());

        btnPanel.add(btnEvaluate);
        bottomPanel.add(btnPanel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);
        loadProblems();
    }

    public void loadProblems() {
        cbProblems.removeAllItems();
        List<Problem> list = problemDAO.findAll();
        for (Problem p : list) cbProblems.addItem(p);
    }


    private void loadLatestEvaluation(int problemId) {
        Evaluation eval = evaluationDAO.findLatestByProblemId(problemId);
        if (eval != null) {
            updateScoreUI(eval);
            txtNotes.setText(eval.getNotes());
        } else {
            resetUI();
            txtNotes.setText("Chưa có báo cáo nào. Hãy bấm nút Đánh Giá bên dưới.");
        }
    }

    private void resetUI() {
        lblCoverage.setText("Độ bao phủ (Coverage): --");
        lblDiscrimination.setText("Độ phân loại (Discrimination): --");
        lblStress.setText("Độ áp lực (Stress): --");
        lblOverall.setText("ĐIỂM TỔNG HỢP: --");
    }

    private void updateScoreUI(Evaluation eval) {
        lblCoverage.setText("Độ bao phủ (Coverage): " + eval.getCoverageScore() + "/100");
        lblDiscrimination.setText("Độ phân loại (Discrimination): " + eval.getDiscriminationScore() + "/100");
        lblStress.setText("Độ áp lực (Stress): " + eval.getStressScore() + "/100");
        lblOverall.setText("ĐIỂM TỔNG HỢP: " + eval.getOverallScore() + "/100");
    }


    private void evaluateWorkflow() {
        Problem selected = (Problem) cbProblems.getSelectedItem();
        if (selected == null) return;

        List<Testcase> testcases = testcaseDAO.findByProblemId(selected.getId());
        List<Submission> submissions = submissionDAO.findByProblemId(selected.getId());

        if (testcases.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có testcase. Hãy qua Tab 2 để sinh!");
            return;
        }
        if (submissions.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Chưa có lịch sử chạy code. Hãy qua Tab 3 nộp vài code AC, WA, TLE để hệ thống có cơ sở đánh giá!");
            return;
        }
//        boolean latestAcFailed = false;
//        boolean hasAcSubmission = false;
//        System.out.println("====== KIỂM TRA TAB 4 ======");
//        System.out.println("Tổng số bài nộp kéo lên được: " + submissions.size());
//        if (!submissions.isEmpty()) {
//            System.out.println("ID đầu tiên trong mảng (Index 0): " + submissions.get(0).getId());
//            System.out.println("Kỳ vọng: " + submissions.get(0).getExpectedVerdict());
//            System.out.println("Thực tế: " + submissions.get(0).getActualVerdict());
//        }
//        // Duyệt ngược từ cuối danh sách (mới nhất) lên đầu (cũ nhất)
//        for (int i = submissions.size() - 1; i >= 0; i--) {
//            Submission sub = submissions.get(i);
//
//            if ("AC".equals(sub.getExpectedVerdict())) {
//                hasAcSubmission = true;
//                // Nếu lần nộp AC gần nhất bị lệch khỏi kỳ vọng (bị WA, TLE, RE...)
//                if (!"AC".equals(sub.getActualVerdict())) {
//                    latestAcFailed = true;
//                }
//                // Tìm thấy lần nộp AC mới nhất rồi thì dừng vòng lặp, bỏ qua các lần cũ
//                break;
//            }
//        }
        boolean latestAcFailed = false;
        boolean hasAcSubmission = false;

        System.out.println("--- BẮT ĐẦU DUYỆT TÌM AC MỚI NHẤT ---");

        for (int i = 0; i < submissions.size(); i++) {
            Submission sub = submissions.get(i);

            // Ép kiểu an toàn: Xóa mọi khoảng trắng dư thừa và in hoa
            String exp = sub.getExpectedVerdict() != null ? sub.getExpectedVerdict().trim().toUpperCase() : "";
            String act = sub.getActualVerdict() != null ? sub.getActualVerdict().trim().toUpperCase() : "";

            if ("AC".equals(exp)) {
                hasAcSubmission = true;

                if (!"AC".equals(act)) {
                    latestAcFailed = true;
                    System.out.println("[THẤT BẠI] ID " + sub.getId() + " bị trượt! Thực tế trả về: '" + act + "'");
                } else {
                    System.out.println("[THÀNH CÔNG] ID " + sub.getId() + " đã Pass hoàn hảo!");
                }

                // CỰC KỲ QUAN TRỌNG: Phải có dòng break này để dừng ngay tại ID mới nhất!
                break;
            }
        }
        // Bật cảnh báo và ngắt luồng nếu thước đo bị sai
        if (latestAcFailed) {
            JOptionPane.showMessageDialog(this,
                    "LỖI NGHIÊM TRỌNG: Thước đo bị gãy!\n\n" +
                            "Lần nộp code chuẩn (Kỳ vọng: AC) mới nhất của bạn đã bị testcase đánh trượt.\n" +
                            "Điều này chứng tỏ thuật toán sinh Testcase hoặc Checker đang bị sai lệch.\n\n" +
                            "Hướng giải quyết: Vui lòng quay lại Tab 2 để sửa lại C++ Generator/Checker,\n" +
                            "sau đó nộp lại code AC thành công ở Tab 3 trước khi xuất báo cáo.",
                    "Kiểm tra tính hợp lệ thất bại",
                    JOptionPane.ERROR_MESSAGE);
            return; // Chặn không cho chạy xuống đoạn tính điểm bên dưới
        }

        // (Tùy chọn) Cảnh báo nhẹ nếu người dùng chưa thèm nộp code AC nào để đối chứng
        if (!hasAcSubmission) {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "Bạn chưa nộp thử đoạn code AC nào để kiểm chứng bộ testcase.\n" +
                            "Hệ thống không chắc chắn testcase này có đánh trượt oan thí sinh hay không.\n" +
                            "Bạn có chắc chắn muốn tiếp tục xuất báo cáo?",
                    "Thiếu dữ liệu đối chứng",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) return;
        }
        btnEvaluate.setEnabled(false);
        progressBar.setVisible(true);
        txtNotes.setText("Đang tính toán điểm số và nhờ AI phân tích...");

        new Thread(() -> {
            try {
                Evaluation eval = new Evaluation();
                eval.setProblemId(selected.getId());


                Set<String> groups = new HashSet<>();
                for (Testcase tc : testcases) groups.add(tc.getGroupType());
                int coverageScore = (int) ((groups.size() / 4.0) * 100);
                eval.setCoverageScore(coverageScore);


                int waTotal = 0, waCaught = 0;
                int tleTotal = 0, tleCaught = 0;

                for (Submission sub : submissions) {
                    if (sub.getExpectedVerdict().equals("WA")) {
                        waTotal++;
                        if (sub.getActualVerdict().equals("WA")) waCaught++;
                    }
                    if (sub.getExpectedVerdict().equals("TLE")) {
                        tleTotal++;
                        if (sub.getActualVerdict().equals("TLE")) tleCaught++;
                    }
                }

                int discScore = (waTotal == 0) ? 50 : (int) (((double) waCaught / waTotal) * 100);
                eval.setDiscriminationScore(discScore);

                int stressScore = (tleTotal == 0) ? 50 : (int) (((double) tleCaught / tleTotal) * 100);
                eval.setStressScore(stressScore);


                eval.computeOverallScore();


                reportAnalyzer.generateReport(selected.getTitle(), coverageScore, discScore, stressScore, new ai.ReportAnalyzer.ReportCallback() {
                    @Override
                    public void onSuccess(String cleanNotes) {
                        eval.setNotes(cleanNotes);
                        evaluationDAO.insert(eval);

                        SwingUtilities.invokeLater(() -> {
                            updateScoreUI(eval);
                            txtNotes.setText(cleanNotes);
                            progressBar.setVisible(false);
                            btnEvaluate.setEnabled(true);
                            JOptionPane.showMessageDialog(ReportPanel.this, "Hoàn tất xuất báo cáo!");
                        });
                    }

                    @Override
                    public void onError(String error) {
                        SwingUtilities.invokeLater(() -> {
                            progressBar.setVisible(false);
                            btnEvaluate.setEnabled(true);
                            JOptionPane.showMessageDialog(ReportPanel.this, "Lỗi AI: " + error);
                        });
                    }
                });

            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    progressBar.setVisible(false);
                    btnEvaluate.setEnabled(true);
                    JOptionPane.showMessageDialog(this, "Lỗi khi đánh giá: " + e.getMessage());
                });
            }
        }).start();
    }
}