package ui;

import ai.GeminiTask;
import ai.ProblemAnalyzer;
import dao.ProblemDAO;
import model.Problem;
import util.JsonParser;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.*;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.List;


public class ImportPanel extends JPanel {


    private JComboBox<Problem> cbExistingProblems;
    private JButton btnNew, btnDelete;
    private boolean isUpdatingCombo = false;

    private JTextField txtTitle;
    private JComboBox<String> cbSource;


    private JRadioButton rbText, rbImage;
    private JPanel cardPanel;
    private CardLayout cardLayout;


    private JTextArea txtRawContent;


    private JLabel lblImagePreview;
    private JLabel lblImageName;
    private JButton btnSelectImage;
    private byte[] selectedImageBytes = null;  // dữ liệu ảnh đã chọn
    private String selectedMimeType = "image/png";


    private JTextArea txtAIResult;
    private JButton btnSave, btnAnalyze;
    private JProgressBar progressBar;


    private ProblemDAO problemDAO       = new ProblemDAO();
    private ProblemAnalyzer analyzer    = new ProblemAnalyzer();
    private Problem currentProblem      = null;

    public ImportPanel() {
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        initComponents();
    }

    private void initComponents() {

        JPanel topWrapper = new JPanel(new BorderLayout(0, 5));


        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        toolbar.setBackground(new Color(230, 240, 250));
        toolbar.setBorder(BorderFactory.createLineBorder(new Color(200, 220, 240)));

        toolbar.add(new JLabel("📚 Đề bài đã lưu:"));
        cbExistingProblems = new JComboBox<>();
        cbExistingProblems.setPreferredSize(new Dimension(250, 25));
        cbExistingProblems.addActionListener(e -> {
            if (!isUpdatingCombo) {
                Problem selected = (Problem) cbExistingProblems.getSelectedItem();
                if (selected != null) {
                    loadProblemToUI(selected);
                }
            }
        });
        toolbar.add(cbExistingProblems);

        btnNew = new JButton("➕ Tạo Mới Trắng");
        btnNew.addActionListener(e -> clearUIForNew());
        toolbar.add(btnNew);

        btnDelete = new JButton("🗑️ Xóa Đề Này");
        btnDelete.setForeground(Color.RED);
        btnDelete.setEnabled(false);
        btnDelete.addActionListener(e -> deleteCurrentProblem());
        toolbar.add(btnDelete);

        topWrapper.add(toolbar, BorderLayout.NORTH);


        JPanel topInputPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        topInputPanel.add(new JLabel("Tiêu đề:"));
        txtTitle = new JTextField(20);
        topInputPanel.add(txtTitle);

        topInputPanel.add(new JLabel("Nguồn:"));
        cbSource = new JComboBox<>(new String[]{"ICPC", "IOI", "OTHER"});
        topInputPanel.add(cbSource);

        topInputPanel.add(new JSeparator(SwingConstants.VERTICAL));
        topInputPanel.add(new JLabel("Hình thức nhập:"));

        ButtonGroup group = new ButtonGroup();
        rbText  = new JRadioButton("📝 Văn bản", true);
        rbImage = new JRadioButton("🖼 Hình ảnh");
        group.add(rbText);
        group.add(rbImage);

        rbText.addActionListener(e -> cardLayout.show(cardPanel, "TEXT"));
        rbImage.addActionListener(e -> cardLayout.show(cardPanel, "IMAGE"));

        topInputPanel.add(rbText);
        topInputPanel.add(rbImage);

        topWrapper.add(topInputPanel, BorderLayout.CENTER);

        add(topWrapper, BorderLayout.NORTH);


        JPanel centerPanel = new JPanel(new GridLayout(1, 2, 10, 0));


        cardLayout = new CardLayout();
        cardPanel  = new JPanel(cardLayout);


        JPanel textCard = new JPanel(new BorderLayout());
        textCard.add(new JLabel("Nội dung đề bài gốc:"), BorderLayout.NORTH);
        txtRawContent = new JTextArea();
        txtRawContent.setFont(new Font("Arial", Font.PLAIN, 14));
        txtRawContent.setLineWrap(true);
        txtRawContent.setWrapStyleWord(true);
        textCard.add(new JScrollPane(txtRawContent), BorderLayout.CENTER);
        cardPanel.add(textCard, "TEXT");


        JPanel imageCard = buildImageCard();
        cardPanel.add(imageCard, "IMAGE");

        centerPanel.add(cardPanel);


        JPanel rightCol = new JPanel(new BorderLayout());
        rightCol.add(new JLabel("AI Phân tích cấu trúc (JSON):"), BorderLayout.NORTH);
        txtAIResult = new JTextArea();
        txtAIResult.setEditable(false);
        txtAIResult.setBackground(new Color(245, 245, 245));
        txtAIResult.setFont(new Font("Monospaced", Font.PLAIN, 13));
        txtAIResult.setLineWrap(true);
        rightCol.add(new JScrollPane(txtAIResult), BorderLayout.CENTER);

        centerPanel.add(rightCol);
        add(centerPanel, BorderLayout.CENTER);


        JPanel bottomPanel = new JPanel(new BorderLayout());

        progressBar = new JProgressBar();
        progressBar.setIndeterminate(true);
        progressBar.setVisible(false);
        bottomPanel.add(progressBar, BorderLayout.NORTH);

        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        btnSave = new JButton("1. 💾 Lưu Đề Bài");
        btnSave.addActionListener(e -> saveProblemWorkflow());

        btnAnalyze = new JButton("2. 🤖 Phân Tích Với AI →");
        btnAnalyze.setBackground(new Color(0, 123, 255));
        btnAnalyze.setForeground(Color.WHITE);
        btnAnalyze.setFont(new Font("Arial", Font.BOLD, 13));
        btnAnalyze.setEnabled(false);
        btnAnalyze.addActionListener(e -> analyzeWithAI());

        btnPanel.add(btnSave);
        btnPanel.add(btnAnalyze);
        bottomPanel.add(btnPanel, BorderLayout.SOUTH);

        add(bottomPanel, BorderLayout.SOUTH);


        loadProblemsList();
    }



    public void loadProblemsList() {
        isUpdatingCombo = true;
        cbExistingProblems.removeAllItems();
        List<Problem> list = problemDAO.findAll();
        for (Problem p : list) {
            cbExistingProblems.addItem(p);
        }
        isUpdatingCombo = false;
        clearUIForNew();
    }

    private void clearUIForNew() {
        currentProblem = null;
        isUpdatingCombo = true;
        cbExistingProblems.setSelectedItem(null);
        isUpdatingCombo = false;

        txtTitle.setText("");
        txtRawContent.setText("");
        txtAIResult.setText("");
        clearImage();

        rbText.setSelected(true);
        cardLayout.show(cardPanel, "TEXT");

        btnDelete.setEnabled(false);
        btnAnalyze.setEnabled(false);
    }

    private void loadProblemToUI(Problem p) {
        currentProblem = p;
        txtTitle.setText(p.getTitle());
        cbSource.setSelectedItem(p.getSource());

        // Phục hồi Dữ liệu gốc
        if ("IMAGE".equals(p.getInputType())) {
            rbImage.setSelected(true);
            cardLayout.show(cardPanel, "IMAGE");

            // Thử phục hồi ảnh từ chuỗi Base64
            if (p.getRawContent() != null && p.getRawContent().startsWith("BASE64:")) {
                try {
                    String[] parts = p.getRawContent().split(":");
                    selectedMimeType = parts[1];
                    selectedImageBytes = java.util.Base64.getDecoder().decode(parts[2]);
                    renderImagePreview(selectedImageBytes, "Ảnh lưu trong Database");
                } catch (Exception e) {
                    clearImage();
                    lblImageName.setText("Lỗi phục hồi ảnh!");
                }
            } else {
                clearImage();
            }
        } else {
            rbText.setSelected(true);
            cardLayout.show(cardPanel, "TEXT");
            txtRawContent.setText(p.getRawContent());
            clearImage();
        }


        if (p.getParsedContent() != null && !p.getParsedContent().isEmpty()) {
            try {

                String prettyJson = new org.json.JSONObject(p.getParsedContent()).toString(4);
                txtAIResult.setText(prettyJson);
            } catch (Exception ex) {

                txtAIResult.setText(p.getParsedContent());
            }
            btnAnalyze.setEnabled(true);
        } else {
            txtAIResult.setText("");
            btnAnalyze.setEnabled(true);
        }

        btnDelete.setEnabled(true);
    }



    private void saveProblemWorkflow() {
        String title = txtTitle.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Vui lòng nhập tiêu đề bài!");
            txtTitle.requestFocus();
            return;
        }


        Problem existingWithSameTitle = problemDAO.findByTitle(title);
        if (existingWithSameTitle != null && (currentProblem == null || currentProblem.getId() != existingWithSameTitle.getId())) {
            JOptionPane.showMessageDialog(this, "Tên đề bài này đã tồn tại! Vui lòng chọn tên khác.", "Cảnh báo trùng lặp", JOptionPane.WARNING_MESSAGE);
            return;
        }

        boolean isNew = (currentProblem == null);
        if (isNew) {
            currentProblem = new Problem();
            currentProblem.setTimeLimit(2000);
            currentProblem.setMemoryLimit(256);
        }

        currentProblem.setTitle(title);
        currentProblem.setSource(cbSource.getSelectedItem().toString());

        // Lấy dữ liệu theo chế độ nhập
        if (rbImage.isSelected()) {
            if (selectedImageBytes == null) {
                JOptionPane.showMessageDialog(this, "Vui lòng chọn ảnh đề bài trước khi lưu!");
                return;
            }
            currentProblem.setInputType("IMAGE");
            String base64 = java.util.Base64.getEncoder().encodeToString(selectedImageBytes);
            currentProblem.setRawContent("BASE64:" + selectedMimeType + ":" + base64);
        } else {
            String content = txtRawContent.getText().trim();
            if (content.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Vui lòng nhập nội dung đề bài!");
                return;
            }
            currentProblem.setInputType("TEXT");
            currentProblem.setRawContent(content);
        }

        // Thực thi SQL
        if (isNew) {
            Problem saved = problemDAO.insert(currentProblem);
            if (saved != null) {
                currentProblem = saved;
                JOptionPane.showMessageDialog(this, "✅ Đã tạo mới đề bài thành công!\nBây giờ bấm nút 2 để AI phân tích.");
            }
        } else {
            if (problemDAO.update(currentProblem)) {
                JOptionPane.showMessageDialog(this, "✅ Đã cập nhật đề bài thành công!");
            }
        }

        btnAnalyze.setEnabled(true);

        int savedId = currentProblem.getId();

        loadProblemsList();


        for (int i = 0; i < cbExistingProblems.getItemCount(); i++) {
            if (cbExistingProblems.getItemAt(i).getId() == savedId) {
                cbExistingProblems.setSelectedIndex(i);
                break;
            }
        }
    }

    private void deleteCurrentProblem() {
        if (currentProblem == null) return;

        int confirm = JOptionPane.showConfirmDialog(this,
                "Bạn có chắc chắn muốn xóa đề bài '" + currentProblem.getTitle() + "'?\n" +
                        "Toàn bộ Testcase, Checker và Lịch sử chấm của bài này cũng sẽ bị mất!",
                "Xác nhận xóa", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);

        if (confirm == JOptionPane.YES_OPTION) {


            if (problemDAO.delete(currentProblem.getId())) {
                JOptionPane.showMessageDialog(this, "Đã xóa thành công!");
                loadProblemsList();
            } else {
                JOptionPane.showMessageDialog(this, "Lỗi khi xóa đề bài!");
            }
        }
    }




    private void analyzeWithAI() {
        if (currentProblem == null) {
            JOptionPane.showMessageDialog(this, "Hãy lưu đề bài trước!");
            return;
        }

        progressBar.setVisible(true);
        btnAnalyze.setEnabled(false);
        txtAIResult.setText("⏳ Đang gửi dữ liệu cho AI phân tích...\n" +
                "(Quá trình này mất khoảng 10-20 giây)");

        GeminiTask.GeminiCallback callback = new GeminiTask.GeminiCallback() {
            @Override
            public void onSuccess(String rawResult) {
                String cleanText = JsonParser.extractGeminiText(rawResult);

                // FORMAT PRETTY JSON
                String textToDisplay = cleanText;
                try {
                    textToDisplay = new org.json.JSONObject(cleanText).toString(4);
                } catch (Exception ignored) {}

                txtAIResult.setText(textToDisplay);

                problemDAO.updateParsedContent(currentProblem.getId(), cleanText);
                currentProblem.setParsedContent(cleanText);
                progressBar.setVisible(false);
                btnAnalyze.setEnabled(true);
                JOptionPane.showMessageDialog(ImportPanel.this,
                        "✅ AI đã phân tích xong!\nKết quả đã lưu vào CSDL.\n" +
                                "Chuyển sang Tab 2 để sinh Testcase.");
            }

            @Override
            public void onError(String err) {
                txtAIResult.setText("❌ Lỗi: " + err);
                progressBar.setVisible(false);
                btnAnalyze.setEnabled(true);
                JOptionPane.showMessageDialog(ImportPanel.this,
                        "Lỗi AI: " + err, "Lỗi", JOptionPane.ERROR_MESSAGE);
            }
        };

        if ("IMAGE".equals(currentProblem.getInputType()) && selectedImageBytes != null) {
            analyzer.analyzeImageProblem(currentProblem, selectedImageBytes, selectedMimeType, callback);
        } else {
            // Lấy text thực tế để phân tích
            analyzer.analyze(currentProblem.getRawContent(), callback);
        }
    }



    private JPanel buildImageCard() {
        JPanel card = new JPanel(new BorderLayout(8, 8));
        card.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));

        JLabel lblTitle = new JLabel("Ảnh đề thi:");
        card.add(lblTitle, BorderLayout.NORTH);

        JPanel dropZone = new JPanel(new BorderLayout());
        dropZone.setBackground(new Color(240, 248, 255));
        dropZone.setBorder(BorderFactory.createDashedBorder(
                new Color(100, 149, 237), 3, 5, 3, true));

        lblImagePreview = new JLabel(
                "<html><center>📂 Kéo thả ảnh vào đây<br>" +
                        "<small>(PNG, JPG, JPEG)</small></center></html>",
                SwingConstants.CENTER
        );
        lblImagePreview.setFont(new Font("Arial", Font.PLAIN, 14));
        lblImagePreview.setForeground(new Color(100, 149, 237));
        dropZone.add(lblImagePreview, BorderLayout.CENTER);

        lblImageName = new JLabel("Chưa chọn ảnh", SwingConstants.CENTER);
        lblImageName.setForeground(Color.GRAY);
        lblImageName.setFont(new Font("Arial", Font.ITALIC, 12));
        dropZone.add(lblImageName, BorderLayout.SOUTH);

        setupDragAndDrop(dropZone);
        card.add(dropZone, BorderLayout.CENTER);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        btnSelectImage = new JButton("📁 Chọn file ảnh...");
        btnSelectImage.setFont(new Font("Arial", Font.PLAIN, 13));
        btnSelectImage.addActionListener(e -> selectImageFile());
        btnRow.add(btnSelectImage);

        JButton btnClear = new JButton("✕ Xóa ảnh");
        btnClear.setForeground(Color.RED);
        btnClear.addActionListener(e -> clearImage());
        btnRow.add(btnClear);

        card.add(btnRow, BorderLayout.SOUTH);
        return card;
    }

    private void selectImageFile() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Chọn ảnh đề thi");
        fc.setFileFilter(new FileNameExtensionFilter("Ảnh (PNG, JPG, JPEG)", "png", "jpg", "jpeg"));
        fc.setAcceptAllFileFilterUsed(false);

        int result = fc.showOpenDialog(this);
        if (result == JFileChooser.APPROVE_OPTION) {
            loadImageFile(fc.getSelectedFile());
        }
    }

    private void setupDragAndDrop(JPanel dropZone) {
        new DropTarget(dropZone, DnDConstants.ACTION_COPY,
                new DropTargetAdapter() {
                    @Override
                    public void dragEnter(DropTargetDragEvent e) {
                        dropZone.setBackground(new Color(210, 230, 255));
                        dropZone.repaint();
                    }

                    @Override
                    public void dragExit(DropTargetEvent e) {
                        dropZone.setBackground(new Color(240, 248, 255));
                        dropZone.repaint();
                    }

                    @Override
                    @SuppressWarnings("unchecked")
                    public void drop(DropTargetDropEvent e) {
                        dropZone.setBackground(new Color(240, 248, 255));
                        try {
                            e.acceptDrop(DnDConstants.ACTION_COPY);
                            java.util.List<File> files = (java.util.List<File>)
                                    e.getTransferable().getTransferData(DataFlavor.javaFileListFlavor);

                            if (!files.isEmpty()) {
                                File file = files.get(0);
                                String name = file.getName().toLowerCase();
                                if (name.endsWith(".png") || name.endsWith(".jpg") || name.endsWith(".jpeg")) {
                                    loadImageFile(file);
                                } else {
                                    JOptionPane.showMessageDialog(ImportPanel.this,
                                            "Chỉ hỗ trợ file PNG, JPG, JPEG!", "Lỗi định dạng", JOptionPane.ERROR_MESSAGE);
                                }
                            }
                            e.dropComplete(true);
                        } catch (Exception ex) {
                            e.dropComplete(false);
                            System.err.println("[ImportPanel] Lỗi kéo thả: " + ex.getMessage());
                        }
                    }
                }, true
        );
    }

    private void loadImageFile(File file) {
        try {
            selectedImageBytes = Files.readAllBytes(file.toPath());
            String fileName = file.getName().toLowerCase();
            selectedMimeType = (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) ? "image/jpeg" : "image/png";
            long sizeKb = file.length() / 1024;

            renderImagePreview(selectedImageBytes, file.getName() + " (" + sizeKb + " KB)");
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Không thể đọc file ảnh: " + e.getMessage(), "Lỗi", JOptionPane.ERROR_MESSAGE);
            selectedImageBytes = null;
        }
    }

    private void renderImagePreview(byte[] bytes, String labelText) {
        try {
            BufferedImage img = ImageIO.read(new ByteArrayInputStream(bytes));
            if (img != null) {
                Image scaled = img.getScaledInstance(400, -1, Image.SCALE_SMOOTH);
                if (scaled.getHeight(null) > 300) {
                    scaled = img.getScaledInstance(-1, 300, Image.SCALE_SMOOTH);
                }
                lblImagePreview.setIcon(new ImageIcon(scaled));
                lblImagePreview.setText(null);
            }
            lblImageName.setText(labelText);
            lblImageName.setForeground(new Color(40, 167, 69));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void clearImage() {
        selectedImageBytes = null;
        lblImagePreview.setIcon(null);
        lblImagePreview.setText("<html><center>📂 Kéo thả ảnh vào đây<br><small>(PNG, JPG, JPEG)</small></center></html>");
        lblImageName.setText("Chưa chọn ảnh");
        lblImageName.setForeground(Color.GRAY);
    }
}