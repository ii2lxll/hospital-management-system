package gui;

import javax.swing.*;

public class Main {
    public static void main(String[] args) {
        Thread.setDefaultUncaughtExceptionHandler((thread, error) -> {
            error.printStackTrace();
            SwingUtilities.invokeLater(() -> JOptionPane.showMessageDialog(null,
                    "The operation failed: " + error.getMessage(), "HMS", JOptionPane.ERROR_MESSAGE));
        });
        SwingUtilities.invokeLater(() -> new LoginFrame());
    }
}
