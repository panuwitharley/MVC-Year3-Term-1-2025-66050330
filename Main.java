import app.view.MainFrame;

// entry point
// - ใช้ SwingUtilities.invokeLater เพื่อให้สร้าง UI บน EDT (Event Dispatch Thread)
// - เปิดหน้าต่างหลัก MainFrame และตั้งให้มองเห็นได้

public class Main {
    public static void main(String[] args) {
        javax.swing.SwingUtilities.invokeLater(() -> new MainFrame().setVisible(true));
    }
}