package io.huntbox;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

public class HuntBoxNotifier {

    private HuntBoxNotifier() {}

    public static void showError(String title, String message) {
        showDialog(title, message, JOptionPane.ERROR_MESSAGE);
    }

    public static void showWarning(String title, String message) {
        showDialog(title, message, JOptionPane.WARNING_MESSAGE);
    }

    public static void showSuccess(String title, String message) {
        showDialog(title, message, JOptionPane.INFORMATION_MESSAGE);
    }

    public static void showDialog(String title, String message, int messageType) {
        SwingUtilities.invokeLater(() -> {
            JOptionPane optionPane = new JOptionPane(message, messageType);
            JDialog dialog = optionPane.createDialog(null, title);
            dialog.setAlwaysOnTop(true);
            dialog.setVisible(true);
            dialog.dispose();
        });
    }

}