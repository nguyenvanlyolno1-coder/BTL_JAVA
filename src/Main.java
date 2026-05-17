import ui.MainFrame;
import dao.DatabaseConnection;
import javax.swing.SwingUtilities;

public class Main {
    public static void main(String[] args) {
        if (!DatabaseConnection.testConnection()) {
            System.err.println("Không thể kết nối CSDL. Chương trình sẽ vẫn mở nhưng không lưu được dữ liệu.");
        }

        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                MainFrame app = new MainFrame();
                app.setVisible(true);
            }
        });
    }
}