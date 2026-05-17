package ui;

import dao.CheckerDAO;
import dao.ProblemDAO;
import dao.SubmissionDAO;
import dao.TestcaseDAO;
import executor.CodeExecutor;
import executor.CppExecutor;
import executor.ExecutionResult;
import executor.JavaExecutor;
import executor.PythonExecutor;
import model.Checker;
import model.Problem;
import model.Submission;
import model.Testcase;
import util.FileUtils;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.List;
import java.util.concurrent.TimeUnit;

public class JudgePanel extends JPanel {


    private JComboBox<Problem> cbProblems;
    private JComboBox<String> cbExpectedVerdict;
    private JTextArea txtCode;
    private JTable tableSubmissions;
    private DefaultTableModel tableModel;
    private JButton btnJudge;
    private JProgressBar progressBar;
    private JLabel lblJudgeMode;
    private JComboBox<String> cbLanguage;


    private ProblemDAO problemDAO       = new ProblemDAO();
    private TestcaseDAO testcaseDAO     = new TestcaseDAO();
    private SubmissionDAO submissionDAO = new SubmissionDAO();
    private CheckerDAO checkerDAO       = new CheckerDAO();

    public JudgePanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        initComponents();
    }

    private void initComponents() {

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.add(new JLabel("Chọn đề bài:"));

        cbProblems = new JComboBox<>();
        cbProblems.addActionListener(e -> {
            Problem selected = (Problem) cbProblems.getSelectedItem();
            if (selected != null) {
                loadSubmissionsToTable(selected.getId());
                updateJudgeModeLabel(selected.getId());
            }
        });
        topPanel.add(cbProblems);

        topPanel.add(new JLabel("Ngôn ngữ:"));
        cbLanguage = new JComboBox<>(new String[]{"C++", "Java", "Python"});
        cbLanguage.setSelectedItem("C++"); // Đặt mặc định
        topPanel.add(cbLanguage);

        JButton btnRefresh = new JButton("Làm mới DB");
        btnRefresh.addActionListener(e -> loadProblems());
        topPanel.add(btnRefresh);

        // Label chế độ chấm
        lblJudgeMode = new JLabel("Chế độ: Chưa chọn đề");
        lblJudgeMode.setFont(new Font("Arial", Font.BOLD, 13));
        lblJudgeMode.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        topPanel.add(lblJudgeMode);

        add(topPanel, BorderLayout.NORTH);


        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.45);


        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));
        JPanel leftHeader = new JPanel(new FlowLayout(FlowLayout.LEFT));
        leftHeader.add(new JLabel("Code của bạn:"));
        leftHeader.add(new JLabel("  Kỳ vọng:"));
        cbExpectedVerdict = new JComboBox<>(new String[]{"AC", "WA", "TLE", "RE"});
        leftHeader.add(cbExpectedVerdict);


        JButton btnGenCode = new JButton("🤖 AI Sinh Code (Không khuyến khích)");
        btnGenCode.setForeground(new Color(220, 53, 69));
        btnGenCode.setToolTipText("Tính năng này dùng để test nhanh.");
        btnGenCode.addActionListener(e -> generateCodeWithAI());
        leftHeader.add(btnGenCode);

        leftPanel.add(leftHeader, BorderLayout.NORTH);

        txtCode = new JTextArea();
        txtCode.setFont(new Font("Monospaced", Font.PLAIN, 13));
        leftPanel.add(new JScrollPane(txtCode), BorderLayout.CENTER);


        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.add(new JLabel("Lịch sử chấm thử:"), BorderLayout.NORTH);

        String[] cols = {"ID", "Kỳ vọng", "Thực tế", "Pass/Tổng", "Kết quả", "Chế độ chấm"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableSubmissions = new JTable(tableModel);
        tableSubmissions.setRowHeight(22);
        rightPanel.add(new JScrollPane(tableSubmissions), BorderLayout.CENTER);

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        add(splitPane, BorderLayout.CENTER);


        JPanel bottomPanel = new JPanel(new BorderLayout());
        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        bottomPanel.add(progressBar, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnJudge = new JButton("▶ Chấm Bài (Chạy qua toàn bộ Testcase)");
        btnJudge.setFont(new Font("Arial", Font.BOLD, 14));
        btnJudge.setBackground(new Color(220, 53, 69));
        btnJudge.setForeground(Color.WHITE);
        btnJudge.addActionListener(e -> judgeCodeWorkflow());
        btnPanel.add(btnJudge);
        bottomPanel.add(btnPanel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);
        loadProblems();
    }



    public void loadProblems() {
        cbProblems.removeAllItems();
        List<Problem> list = problemDAO.findAll();
        for (Problem p : list) cbProblems.addItem(p);
    }

    private void loadSubmissionsToTable(int problemId) {
        tableModel.setRowCount(0);
        List<Submission> list = submissionDAO.findByProblemId(problemId);
        for (Submission sub : list) {
            String matchStatus = "";
            if (sub.getActualVerdict() != null) {
                matchStatus = sub.getExpectedVerdict().equals(sub.getActualVerdict())
                        ? "✅ ĐẠT" : "❌ KHÔNG ĐẠT";
            }

            String judgeMode = sub.getJudgeMode() != null ? sub.getJudgeMode() : "Exact Match";

            tableModel.addRow(new Object[]{
                    sub.getId(),
                    sub.getExpectedVerdict(),
                    sub.getActualVerdict() != null ? sub.getActualVerdict() : "—",
                    sub.getPassedCount() + " / " + sub.getTotalCount(),
                    matchStatus,
                    judgeMode
            });
        }
    }

    private void updateJudgeModeLabel(int problemId) {
        Checker checker = checkerDAO.findByProblemId(problemId);
        if (checker != null) {
            lblJudgeMode.setText("⚖️ Chế độ: Special Judge (Checker C++)");
            lblJudgeMode.setForeground(new Color(40, 167, 69));
        } else {
            lblJudgeMode.setText("📋 Chế độ: Exact Match (so sánh chính xác)");
            lblJudgeMode.setForeground(new Color(108, 117, 125));
        }
    }



    private void judgeCodeWorkflow() {
        Problem selected = (Problem) cbProblems.getSelectedItem();
        String code = txtCode.getText().trim();
        String expectedVerdict = cbExpectedVerdict.getSelectedItem().toString();
        String selectedLang = cbLanguage.getSelectedItem().toString(); // Lấy ngôn ngữ

        if (selected == null || code.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn đề bài và nhập code!");
            return;
        }

        List<Testcase> testcases = testcaseDAO.findByProblemId(selected.getId());
        if (testcases.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Bài này chưa có Testcase. Hãy qua Tab 2 để sinh!");
            return;
        }

        Checker checker = checkerDAO.findByProblemId(selected.getId());
        final String[] appliedMode = {(checker != null) ? "Special Judge" : "Exact Match"};

        Submission submission = new Submission();
        submission.setProblemId(selected.getId());
        submission.setCode(code);
        submission.setLanguage(selectedLang); // Lưu đúng ngôn ngữ
        submission.setExpectedVerdict(expectedVerdict);
        Submission savedSub = submissionDAO.insert(submission);
        if (savedSub == null) return;

        btnJudge.setEnabled(false);
        progressBar.setVisible(true);

        final Checker finalChecker = checker;

        new Thread(() -> {
            String workDir = "/tmp/judge_sandbox/judge_" + System.currentTimeMillis();
            String checkerDir = "/tmp/judge_sandbox/checker_" + System.currentTimeMillis();

            try {

                CodeExecutor executor;
                int baseTimeLimit = selected.getTimeLimit();
                int scaledTimeLimitMs = baseTimeLimit;

                if ("Java".equals(selectedLang)) {
                    executor = new JavaExecutor();
                    scaledTimeLimitMs = baseTimeLimit * 2; // Java x2 thời gian
                } else if ("Python".equals(selectedLang)) {
                    executor = new PythonExecutor();
                    scaledTimeLimitMs = baseTimeLimit * 3; // Python x3 thời gian
                } else {
                    executor = new CppExecutor(); // Mặc định C++
                }


                String compileErr = executor.compile(code, workDir);
                if (!compileErr.isEmpty()) {
                    finishJudging(savedSub, "CE", 0, testcases.size(),
                            workDir, checkerDir, appliedMode[0]);
                    return;
                }


                String compiledCheckerDir = null;
                if (finalChecker != null) {
                    compiledCheckerDir = compileChecker(finalChecker, checkerDir);
                    if (compiledCheckerDir == null) {
                        appliedMode[0] = "Exact Match (Fallback)";
                        SwingUtilities.invokeLater(() ->
                                JOptionPane.showMessageDialog(JudgePanel.this,
                                        "⚠️ Checker compile lỗi! Chuyển sang Exact Match.",
                                        "Cảnh báo", JOptionPane.WARNING_MESSAGE)
                        );
                    }
                }


                int passedCount = 0;
                String actualVerdict = "AC";

                for (Testcase tc : testcases) {
                    ExecutionResult res = executor.run(
                            workDir, tc.getInputData(), scaledTimeLimitMs
                    );

                    if (res.getVerdict().equals("TLE")) {
                        if (actualVerdict.equals("AC")) actualVerdict = "TLE";
                        continue;
                    }
                    if (!res.getVerdict().equals("OK")) {
                        if (actualVerdict.equals("AC")) actualVerdict = res.getVerdict();
                        continue;
                    }


                    boolean passed;
                    if (compiledCheckerDir != null) {
                        passed = judgeWithChecker(
                                compiledCheckerDir,
                                tc.getInputData(),
                                tc.getExpectedOutput(),
                                res.getOutput()
                        );
                    } else {
                        passed = res.getOutput().trim()
                                .equals(tc.getExpectedOutput().trim());
                    }

                    if (passed) {
                        passedCount++;
                    } else {
                        if (actualVerdict.equals("AC")) actualVerdict = "WA";
                    }
                }

                finishJudging(savedSub, actualVerdict, passedCount,
                        testcases.size(), workDir, checkerDir, appliedMode[0]);

            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    btnJudge.setEnabled(true);
                    progressBar.setVisible(false);
                    JOptionPane.showMessageDialog(JudgePanel.this, "Lỗi Sandbox: " + e.getMessage());
                });
                FileUtils.deleteFolder(new File(workDir));
                FileUtils.deleteFolder(new File(checkerDir));
            }
        }).start();
    }



    private String compileChecker(Checker checker, String checkerDir) {
        try {
            File dir = new File(checkerDir);
            dir.mkdirs();

            String checkerFile = checkerDir + "/checker.cpp";
            FileUtils.writeStringToFile(checkerFile, checker.getCheckerCode());
            String includePath = System.getProperty("user.dir") + "/lib";
            ProcessBuilder pb = new ProcessBuilder("g++", "-O2", "-I" + includePath, "checker.cpp", "-o", "checker");
            pb.directory(dir);
            Process p = pb.start();
            boolean ok = p.waitFor(10, TimeUnit.SECONDS);

            java.util.Scanner s = new java.util.Scanner(p.getErrorStream()).useDelimiter("\\A");
            String errorOutput = s.hasNext() ? s.next() : "";

            if (!ok || p.exitValue() != 0) {
                System.err.println("[JudgePanel] Checker compile lỗi chi tiết:\n" + errorOutput);
                return null;
            }
            return checkerDir;
        } catch (Exception e) {
            System.err.println("[JudgePanel] Lỗi compile checker: " + e.getMessage());
            return null;
        }
    }

    private boolean judgeWithChecker(String checkerDir, String input,
                                     String expectedOutput, String actualOutput) {
        String inputFile    = checkerDir + "/input.txt";
        String outputFile   = checkerDir + "/output.txt";
        String answerFile   = checkerDir + "/answer.txt";

        try {
            FileUtils.writeStringToFile(inputFile, input);
            FileUtils.writeStringToFile(outputFile, actualOutput);
            FileUtils.writeStringToFile(answerFile, expectedOutput);

            ProcessBuilder pb = new ProcessBuilder("./checker", inputFile, outputFile, answerFile);
            pb.directory(new File(checkerDir));
            Process p = pb.start();
            boolean finished = p.waitFor(5, TimeUnit.SECONDS);

            if (!finished) {
                p.destroyForcibly();
                return false;
            }
            return p.exitValue() == 0;
        } catch (Exception e) {
            System.err.println("[JudgePanel] Lỗi gọi checker: " + e.getMessage());
            return actualOutput.trim().equals(expectedOutput.trim());
        }
    }

    private void finishJudging(Submission sub, String actualVerdict,
                               int pass, int total,
                               String workDir, String checkerDir, String finalMode) {
        FileUtils.deleteFolder(new File(workDir));
        FileUtils.deleteFolder(new File(checkerDir));

        submissionDAO.updateVerdict(sub.getId(), actualVerdict, pass, total, finalMode);

        SwingUtilities.invokeLater(() -> {
            loadSubmissionsToTable(sub.getProblemId());
            progressBar.setVisible(false);
            btnJudge.setEnabled(true);

            boolean asExpected = sub.getExpectedVerdict().equals(actualVerdict);
            String msg = asExpected
                    ? "✅ Bộ testcase đã bắt đúng lỗi!\nVerdict: " + actualVerdict + " | Pass: " + pass + "/" + total
                    : "⚠️ Kết quả KHÔNG khớp kỳ vọng!\nKỳ vọng: " + sub.getExpectedVerdict() +
                      " | Thực tế: " + actualVerdict + "\nBộ testcase có thể chưa đủ mạnh.";

            JOptionPane.showMessageDialog(this, msg,
                    asExpected ? "Thành công" : "Cần cải thiện testcase",
                    asExpected ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE);
        });
    }


    private void generateCodeWithAI() {
        Problem selected = (Problem) cbProblems.getSelectedItem();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn đề bài trước!");
            return;
        }

        String expected = cbExpectedVerdict.getSelectedItem().toString();
        String selectedLang = cbLanguage.getSelectedItem().toString(); // Lấy ngôn ngữ người dùng chọn
        String content = selected.getParsedContent() != null ? selected.getParsedContent() : selected.getRawContent();

        if (content == null || content.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Đề bài chưa có nội dung!");
            return;
        }

        btnJudge.setEnabled(false);
        progressBar.setVisible(true);
        txtCode.setText("// Đang nhờ AI giả làm thí sinh viết code " + selectedLang + " nhận điểm " + expected + "...");

        new Thread(() -> {
            try {
                String prompt = "Đóng vai một thí sinh làm bài Competitive Programming.\n" +
                        "Hãy viết một mã nguồn bằng ngôn ngữ " + selectedLang + " giải bài toán sau: \n" + content + "\n\n" +
                        "YÊU CẦU QUAN TRỌNG: Mã nguồn này CỐ TÌNH phải nhận kết quả là " + expected + " khi chấm.\n";

                // Quy tắc riêng cho Java
                if (selectedLang.equals("Java")) {
                    prompt += "LƯU Ý JAVA: Bắt buộc dùng 'public class Main' chứa hàm 'public static void main(String[] args)'.\n";
                }

                switch (expected) {
                    case "AC":
                        prompt += "- Thuật toán tối ưu nhất, chuẩn xác 100%, vượt qua mọi ranh giới thời gian.\n";
                        break;
                    case "WA":
                        prompt += "- Viết code bị sai logic (ví dụ: tràn số nguyên, bỏ qua trường hợp N=0, hoặc sai công thức).\n";
                        break;
                    case "TLE":
                        prompt += "- Viết thuật toán quá chậm (ví dụ: dùng 2 vòng lặp lồng nhau O(N^2) thay vì O(N log N)).\n";
                        break;
                    case "RE":
                        prompt += "- Viết code gây lỗi Runtime (ví dụ: truy cập mảng ngoài giới hạn, chia cho 0).\n";
                        break;
                }
                prompt += "CHỈ TRẢ VỀ MÃ NGUỒN THUẦN TÚY (KHÔNG GIẢI THÍCH, KHÔNG DÙNG MARKDOWN).";

                String rawRes = ai.GeminiClient.sendPrompt(prompt);

                // Loại bỏ markdown tags dựa trên ngôn ngữ
                String langTag = selectedLang.toLowerCase();
                if (langTag.equals("c++")) langTag = "cpp";

                String cleanCode = util.JsonParser.extractGeminiText(rawRes)
                        .replaceAll("```" + langTag + "\\s*", "")
                        .replaceAll("```\\s*", "")
                        .trim();

                SwingUtilities.invokeLater(() -> {
                    txtCode.setText(cleanCode);
                    progressBar.setVisible(false);
                    btnJudge.setEnabled(true);
                });
            } catch (Exception e) {
                SwingUtilities.invokeLater(() -> {
                    txtCode.setText("// Lỗi khi gọi AI: " + e.getMessage());
                    progressBar.setVisible(false);
                    btnJudge.setEnabled(true);
                });
            }
        }).start();
    }
}