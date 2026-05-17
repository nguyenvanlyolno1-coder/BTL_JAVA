package ui;

import javax.swing.*;
import java.awt.*;

public class MainFrame extends JFrame {

    private JTabbedPane tabbedPane;
    private ImportPanel importPanel;


    public MainFrame() {
        setTitle("Hệ Thống Sinh Testcase Tự Động (AI-Powered)");
        setSize(1024, 768); // Kích thước cửa sổ
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initComponents();
    }

    private void initComponents() {
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Arial", Font.BOLD, 14));


        importPanel = new ImportPanel();
        tabbedPane.addTab("1. Nhập Đề & Phân Tích", importPanel);
        TestcasePanel testcasePanel = new TestcasePanel();
        tabbedPane.addTab("2. Quản Lý Testcase", testcasePanel);


        JudgePanel judgePanel = new JudgePanel();
        tabbedPane.addTab("3. Chạy Code & Đánh Giá", judgePanel);

     ReportPanel reportPanel = new ReportPanel();
         tabbedPane.addTab("4. Báo Cáo Kết Quả", reportPanel);

        this.add(tabbedPane, BorderLayout.CENTER);
    }
}