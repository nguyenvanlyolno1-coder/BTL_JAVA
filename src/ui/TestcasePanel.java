package ui;

import ai.CheckerGenerator;
import ai.GeminiTask;
import ai.TestcaseGenerator;
import dao.CheckerDAO;
import dao.ProblemDAO;
import dao.TestcaseDAO;
import model.Checker;
import model.Problem;
import model.Testcase;
import util.FileUtils;
import util.JsonParser;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

public class TestcasePanel extends JPanel {

    private JComboBox<Problem> cbProblems;
    private JTable tableTestcases;
    private DefaultTableModel tableModel;
    private JButton  btnGenTestcases;
    private JButton btnGenChecker, btnViewChecker;
    private JProgressBar progressBar;
    private JLabel lblCheckerStatus;
    private JTextArea txtCustomPrompt;
    private JTextArea txtSystemPrompt;
    private JSpinner spinNumTestcases;
    private ProblemDAO problemDAO           = new ProblemDAO();
    private TestcaseDAO testcaseDAO         = new TestcaseDAO();
    private CheckerDAO checkerDAO           = new CheckerDAO();
    private TestcaseGenerator tcGenerator   = new TestcaseGenerator();
    private CheckerGenerator checkerGen     = new CheckerGenerator();

    public TestcasePanel() {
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
                loadTestcasesToTable(selected.getId());
                updateCheckerStatus(selected.getId());
            }
        });
        topPanel.add(cbProblems);

        JButton btnRefresh = new JButton("Làm mới danh sách");
        btnRefresh.addActionListener(e -> loadProblems());
        topPanel.add(btnRefresh);
        lblCheckerStatus = new JLabel("Checker: Chưa kiểm tra");
        lblCheckerStatus.setFont(new Font("Arial", Font.BOLD, 13));
        lblCheckerStatus.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 0));
        topPanel.add(lblCheckerStatus);

        add(topPanel, BorderLayout.NORTH);
        JSplitPane splitPane = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        splitPane.setResizeWeight(0.4);
        JPanel leftPanel = new JPanel(new BorderLayout(5, 5));

        JPanel leftHeader = new JPanel(new BorderLayout());
        leftHeader.add(new JLabel("Cấu trúc Prompt (Hệ thống + Tùy chỉnh):"), BorderLayout.WEST);

        JPanel configPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        configPanel.add(new JLabel("Số Testcase:"));
        spinNumTestcases = new JSpinner(new SpinnerNumberModel(20, 5, 100, 1));
        configPanel.add(spinNumTestcases);
        leftHeader.add(configPanel, BorderLayout.EAST);

        leftPanel.add(leftHeader, BorderLayout.NORTH);
        JPanel promptContainer = new JPanel(new BorderLayout(0, 0));
        promptContainer.setBorder(BorderFactory.createLineBorder(Color.LIGHT_GRAY));
        String systemPromptText = "HỆ THỐNG (Mặc định):\n" +
                "1. Đóng vai chuyên gia ra đề Competitive Programming.\n" +
                "2. Viết Code C++ Generator sử dụng testlib.h\n" +
                "3. Tự động sinh ra số lượng testcase theo cấu hình bên trên.\n" +
                "4. Chương trình in ra định dạng JSON chuẩn.\n" +
                "----------------------------------------------------------";

        txtSystemPrompt = new JTextArea(systemPromptText);
        txtSystemPrompt.setFont(new Font("Monospaced", Font.ITALIC, 12));
        txtSystemPrompt.setForeground(new Color(120, 120, 120));
        txtSystemPrompt.setBackground(new Color(245, 245, 245));
        txtSystemPrompt.setEditable(false);
        txtSystemPrompt.setLineWrap(true);
        txtSystemPrompt.setWrapStyleWord(true);
        txtSystemPrompt.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        txtCustomPrompt = new JTextArea();
        txtCustomPrompt.setFont(new Font("Arial", Font.PLAIN, 13));
        txtCustomPrompt.setToolTipText("Nhập thêm yêu cầu tại đây... (Ví dụ: mảng có số âm, số cực lớn...)");
        txtCustomPrompt.setLineWrap(true);
        txtCustomPrompt.setWrapStyleWord(true);
        txtCustomPrompt.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        promptContainer.add(txtSystemPrompt, BorderLayout.NORTH);
        promptContainer.add(new JScrollPane(txtCustomPrompt), BorderLayout.CENTER);

        leftPanel.add(promptContainer, BorderLayout.CENTER);

        JPanel checkerPanel = new JPanel(new BorderLayout(5, 5));
        checkerPanel.setBorder(BorderFactory.createTitledBorder("Checker (Bài có nhiều đáp án đúng)"));

        JLabel lblCheckerHint = new JLabel("<html><i>Dùng khi output không duy nhất (đồ thị, số thực...)</i></html>");
        lblCheckerHint.setForeground(Color.GRAY);
        checkerPanel.add(lblCheckerHint, BorderLayout.NORTH);

        JPanel checkerBtnPanel = new JPanel(new GridLayout(1, 2, 5, 0));

        btnGenChecker = new JButton("🤖 AI Sinh Checker");
        btnGenChecker.setBackground(new Color(108, 117, 125));
        btnGenChecker.setForeground(Color.WHITE);
        btnGenChecker.setFont(new Font("Arial", Font.BOLD, 12));
        btnGenChecker.addActionListener(e -> generateChecker());

        btnViewChecker = new JButton("👁 Xem / Sửa Checker");
        btnViewChecker.setEnabled(false);
        btnViewChecker.addActionListener(e -> viewCheckerCode());

        checkerBtnPanel.add(btnGenChecker);
        checkerBtnPanel.add(btnViewChecker);
        checkerPanel.add(checkerBtnPanel, BorderLayout.SOUTH);

        leftPanel.add(checkerPanel, BorderLayout.SOUTH);

        JPanel rightPanel = new JPanel(new BorderLayout());
        rightPanel.add(new JLabel("Danh sách Testcase:"), BorderLayout.NORTH);

        String[] cols = {"ID", "Nhóm", "Input (tóm tắt)", "Expected Output (tóm tắt)"};
        tableModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        tableTestcases = new JTable(tableModel);
        tableTestcases.setRowHeight(22);
        rightPanel.add(new JScrollPane(tableTestcases), BorderLayout.CENTER);

        splitPane.setLeftComponent(leftPanel);
        splitPane.setRightComponent(rightPanel);
        add(splitPane, BorderLayout.CENTER);
        JPanel bottomPanel = new JPanel(new BorderLayout());

        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        bottomPanel.add(progressBar, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        btnGenTestcases = new JButton("🚀 Tự động sinh Testcases (Generator)");
        btnGenTestcases.setFont(new Font("Arial", Font.BOLD, 14));
        btnGenTestcases.setBackground(new Color(0, 123, 255));
        btnGenTestcases.setForeground(Color.WHITE);
        btnGenTestcases.addActionListener(e -> generateTestcasesWorkflow());
        btnPanel.add(btnGenTestcases);
        bottomPanel.add(btnPanel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);

        loadProblems();
    }


    public void loadProblems() {
        cbProblems.removeAllItems();
        List<Problem> list = problemDAO.findAll();
        for (Problem p : list) cbProblems.addItem(p);
    }

    private void loadTestcasesToTable(int problemId) {
        tableModel.setRowCount(0);
        List<Testcase> list = testcaseDAO.findByProblemId(problemId);
        for (Testcase tc : list) {
            String shortInput = shorten(tc.getInputData(), 50);
            String shortOutput = shorten(
                    tc.getExpectedOutput() != null ? tc.getExpectedOutput() : "", 50);
            tableModel.addRow(new Object[]{
                    tc.getId(), tc.getGroupType(), shortInput, shortOutput
            });
        }
    }

    private void updateCheckerStatus(int problemId) {
        Checker checker = checkerDAO.findByProblemId(problemId);
        if (checker != null) {
            lblCheckerStatus.setText("✅ Có Checker (" + checker.getCheckerType() + ")");
            lblCheckerStatus.setForeground(new Color(40, 167, 69)); // xanh lá
            btnViewChecker.setEnabled(true);
        } else {
            lblCheckerStatus.setText("⬜ Exact Match (chưa có Checker)");
            lblCheckerStatus.setForeground(Color.GRAY);
            btnViewChecker.setEnabled(false);
        }
    }


    private void generateChecker() {
        Problem selected = (Problem) cbProblems.getSelectedItem();
        if (selected == null) {
            JOptionPane.showMessageDialog(this, "Vui lòng chọn đề bài!");
            return;
        }

        String content = selected.getParsedContent() != null
                ? selected.getParsedContent()
                : selected.getRawContent();

        if (content == null || content.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Đề bài chưa có nội dung. Hãy qua Tab 1 lưu đề trước!");
            return;
        }

        String reason = JOptionPane.showInputDialog(this,
                "Mô tả ngắn lý do bài này cần Checker:\n" +
                        "(VD: nhiều hoán vị đúng, số thực sai số 1e-6, đường đi bất kỳ...)",
                "Lý do cần Special Judge",
                JOptionPane.QUESTION_MESSAGE);

        if (reason == null || reason.trim().isEmpty()) {
            reason = "Bài có nhiều output đúng, cần kiểm tra tính hợp lệ thay vì so sánh chính xác";
        }

        setLoading(true, btnGenChecker);
        lblCheckerStatus.setText("⏳ Đang sinh Checker...");
        lblCheckerStatus.setForeground(Color.ORANGE);

        final String finalReason = reason;
        final int problemId = selected.getId();
        final Problem finalProblem = selected;

        checkerGen.generate(problemId, content, finalReason,
                new GeminiTask.GeminiCallback() {
                    @Override
                    public void onSuccess(String checkerCode) {
                        setLoading(false, btnGenChecker);
                        updateCheckerStatus(problemId);
                        showCheckerDialog(finalProblem, checkerCode);
                        JOptionPane.showMessageDialog(TestcasePanel.this,
                                "✅ Đã sinh và lưu Checker thành công!\n" +
                                        "Từ giờ Tab 3 sẽ dùng Checker này để chấm bài.",
                                "Thành công", JOptionPane.INFORMATION_MESSAGE);
                    }

                    @Override
                    public void onError(String err) {
                        setLoading(false, btnGenChecker);
                        updateCheckerStatus(problemId);
                        JOptionPane.showMessageDialog(TestcasePanel.this,
                                "Lỗi sinh Checker: " + err, "Lỗi", JOptionPane.ERROR_MESSAGE);
                    }
                });
    }

    private void viewCheckerCode() {
        Problem selected = (Problem) cbProblems.getSelectedItem();
        if (selected == null) return;

        Checker checker = checkerDAO.findByProblemId(selected.getId());
        if (checker == null) {
            JOptionPane.showMessageDialog(this, "Bài này chưa có Checker!");
            return;
        }

        showCheckerDialog(selected, checker.getCheckerCode());
    }

    private void showCheckerDialog(Problem problem, String checkerCode) {
        JDialog dialog = new JDialog(
                SwingUtilities.getWindowAncestor(this),
                "Checker Code — " + problem.getTitle(),
                Dialog.ModalityType.APPLICATION_MODAL
        );
        dialog.setSize(700, 550);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(10, 10));

        JLabel lblTitle = new JLabel("  Checker C++ (testlib.h) cho bài: " + problem.getTitle());
        lblTitle.setFont(new Font("Arial", Font.BOLD, 13));
        lblTitle.setBackground(new Color(52, 73, 94));
        lblTitle.setForeground(Color.WHITE);
        lblTitle.setOpaque(true);
        lblTitle.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        dialog.add(lblTitle, BorderLayout.NORTH);

        JTextArea txtChecker = new JTextArea(checkerCode);
        txtChecker.setFont(new Font("Monospaced", Font.PLAIN, 13));
        txtChecker.setBackground(new Color(30, 30, 30));
        txtChecker.setForeground(new Color(212, 212, 212));
        txtChecker.setCaretColor(Color.WHITE);
        dialog.add(new JScrollPane(txtChecker), BorderLayout.CENTER);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        JButton btnSave = new JButton("💾 Lưu thay đổi");
        btnSave.setBackground(new Color(40, 167, 69));
        btnSave.setForeground(Color.WHITE);
        btnSave.addActionListener(e -> {
            String newCode = txtChecker.getText().trim();
            if (!newCode.isEmpty()) {
                checkerDAO.updateCheckerCode(problem.getId(), newCode);
                JOptionPane.showMessageDialog(dialog, "Đã lưu Checker!");
                dialog.dispose();
            }
        });

        JButton btnDelete = new JButton("🗑 Xóa Checker");
        btnDelete.setForeground(Color.RED);
        btnDelete.addActionListener(e -> {
            int confirm = JOptionPane.showConfirmDialog(dialog,
                    "Xóa Checker? Bài sẽ chuyển về chấm Exact Match.",
                    "Xác nhận", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                checkerDAO.deleteByProblemId(problem.getId());
                updateCheckerStatus(problem.getId());
                dialog.dispose();
            }
        });

        JButton btnClose = new JButton("Đóng");
        btnClose.addActionListener(e -> dialog.dispose());

        btnPanel.add(btnDelete);
        btnPanel.add(btnClose);
        btnPanel.add(btnSave);
        dialog.add(btnPanel, BorderLayout.SOUTH);

        dialog.setVisible(true);
    }


    private void generateTestcasesWorkflow() {
        Problem selected = (Problem) cbProblems.getSelectedItem();
        if (selected == null) return;

        String content = selected.getParsedContent() != null ? selected.getParsedContent() : selected.getRawContent();
        String customNote = txtCustomPrompt.getText().trim();
        int numTestcases = (Integer) spinNumTestcases.getValue();

        setLoading(true, btnGenTestcases);

        tcGenerator.generateCppCode(selected.getId(), content, customNote, numTestcases, new TestcaseGenerator.TestcaseCodeCallback() {
            @Override
            public void onSuccess(String cppCode) {

                executeGeneratorWorkflow(cppCode, selected.getId());
            }
            @Override
            public void onError(String err) {
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(TestcasePanel.this, "Lỗi AI: " + err);
                    setLoading(false, btnGenTestcases);
                });
            }
        });
    }

    private void executeGeneratorWorkflow(String rawResult, int problemId) {
        new Thread(() -> {
            String workDir = "/tmp/generator_sandbox_" + System.currentTimeMillis();
            File dir = new File(workDir);

            try {

                String cppCode = JsonParser.extractGeminiText(rawResult)
                        .replaceAll("```cpp\\s*", "")
                        .replaceAll("```c\\+\\+\\s*", "")
                        .replaceAll("```\\s*", "")
                        .trim();


                dir.mkdirs();

                String genFile = workDir + "/gen.cpp";
                FileUtils.writeStringToFile(genFile, cppCode);


                File sourceTestlib = new File("/usr/include/testlib.h");
                File destTestlib = new File(workDir + "/testlib.h");
                Files.copy(sourceTestlib.toPath(), destTestlib.toPath(), StandardCopyOption.REPLACE_EXISTING);


                ProcessBuilder compilePb = new ProcessBuilder("g++", "-O2", "gen.cpp", "-o", "gen");
                compilePb.directory(dir);
                Process compileProcess = compilePb.start();
                boolean compiled = compileProcess.waitFor(15, TimeUnit.SECONDS);

                if (!compiled || compileProcess.exitValue() != 0) {
                    Scanner s = new Scanner(compileProcess.getErrorStream()).useDelimiter("\\A");
                    String error = s.hasNext() ? s.next() : "Lỗi biên dịch không xác định";
                    System.err.println("Lỗi compile Generator: \n" + error);
                    throw new Exception("Lỗi biên dịch C++ Generator:\n" + error);
                }


                ProcessBuilder runPb = new ProcessBuilder("./gen", "12345");
                runPb.directory(dir);
                Process runProcess = runPb.start();


                Scanner sc = new Scanner(runProcess.getInputStream(), "UTF-8").useDelimiter("\\A");
                String generatedJson = sc.hasNext() ? sc.next() : "";

                runProcess.waitFor(10, TimeUnit.SECONDS);


                System.out.println("Kết quả JSON từ Generator:\n" + generatedJson);


                String cleanJson = JsonParser.cleanJson(generatedJson);


                List<Testcase> newTestcases = JsonParser.parseTestcaseList(cleanJson, problemId);

                if (newTestcases != null && !newTestcases.isEmpty()) {
                    testcaseDAO.deleteByProblemId(problemId); // Xóa testcase cũ trước khi lưu mới
                    for (Testcase tc : newTestcases) {
                        testcaseDAO.insert(tc);
                    }

                    // Cập nhật UI
                    SwingUtilities.invokeLater(() -> {
                        loadTestcasesToTable(problemId);
                        setLoading(false, btnGenTestcases);
                        JOptionPane.showMessageDialog(TestcasePanel.this, "✅ Đã sinh thành công " + newTestcases.size() + " testcases bằng C++ Generator!");
                    });
                } else {
                    throw new Exception("File C++ chạy thành công nhưng không in ra JSON hợp lệ. Vui lòng thử lại.");
                }

            } catch (Exception e) {
                e.printStackTrace();
                SwingUtilities.invokeLater(() -> {
                    JOptionPane.showMessageDialog(TestcasePanel.this, "Lỗi chạy Generator: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
                    setLoading(false, btnGenTestcases);
                });
            } finally {
                // Xóa thư mục tạm
                FileUtils.deleteFolder(dir);
            }
        }).start();
    }




    private void setLoading(boolean loading, JButton btn) {
        SwingUtilities.invokeLater(() -> {
            progressBar.setVisible(loading);
            btn.setEnabled(!loading);
        });
    }

    private String shorten(String s, int max) {
        if (s == null) return "";
        return s.length() > max ? s.substring(0, max) + "..." : s;
    }
}