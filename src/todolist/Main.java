package todolist;

import todolist.gui.TodoGUI;
import todolist.manager.TaskManager;

import javax.swing.*;
import java.util.Scanner;

public class Main {
    public static void main(String[] args) {
        // Default: launch GUI with system look & feel
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) { }
            TodoGUI gui = new TodoGUI();
            gui.setVisible(true);
        });
    }
}
