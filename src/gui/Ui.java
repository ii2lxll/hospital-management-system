package gui;

import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import service.Validator;

// Small helpers for the layout and validation shared by the screens.
public class Ui {
    public static void require(boolean condition, String message) {
        if (!condition) throw new IllegalArgumentException(message);
    }

    public static String text(JTextField field) {
        String value = field.getText().trim();
        require(Validator.hasNoDelimiter(value), "Text cannot contain the | character.");
        return value;
    }

    public static String required(JTextField field, String label) {
        String value = text(field);
        require(!value.isEmpty(), label + " is required.");
        return value;
    }

    public static double number(JTextField field, String label, double minimum, double maximum) {
        String value = required(field, label);
        require(Validator.isDouble(value), label + " must be a finite number.");
        double number = Double.parseDouble(value);
        require(number >= minimum && number <= maximum, label + " must be between " + minimum + " and " + maximum + ".");
        return number;
    }

    public static int whole(JTextField field, String label, int minimum, int maximum) {
        String value = required(field, label);
        require(Validator.isInteger(value), label + " must be a whole number.");
        int number = Integer.parseInt(value);
        require(number >= minimum && number <= maximum, label + " is outside its allowed range.");
        return number;
    }

    public static String date(JTextField field) {
        String value = text(field);
        require(Validator.isValidDate(value), "Enter a real date as yyyy-MM-dd.");
        return value;
    }

    public static String selected(JComboBox<String> box) {
        require(box.getSelectedItem() != null, "There are no available choices.");
        return (String) box.getSelectedItem();
    }

    public static String id(JComboBox<String> box) {
        String value = selected(box);
        if (value.equals("(none)")) return "";
        return value.split(" - ", 2)[0];
    }

    public static void selectID(JComboBox<String> box, String id) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (box.getItemAt(i).equals(id) || box.getItemAt(i).startsWith(id + " - ")) {
                box.setSelectedIndex(i);
                return;
            }
        }
    }

    public static boolean confirm(Component owner, String question) {
        return JOptionPane.showConfirmDialog(owner, question, "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION;
    }

    public static void showText(Component owner, String title, String text) {
        JTextArea area = new JTextArea(text, 22, 65);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(owner, new JScrollPane(area), title, JOptionPane.PLAIN_MESSAGE);
    }

    public static JButton button(String label, Runnable action) {
        JButton button = new JButton(label);
        button.addActionListener(event -> {
            try { action.run(); }
            catch (RuntimeException error) {
                JOptionPane.showMessageDialog(button, error.getMessage(), "Please check", JOptionPane.ERROR_MESSAGE);
            }
        });
        return button;
    }

    public static void open(JFrame frame, String title, JComponent content) {
        frame.setTitle(title);
        frame.setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        frame.add(content);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    // A read-only table and its action buttons. Each screen supplies its own rows.
    public static class Table extends JPanel {
        public final DefaultTableModel rows;
        public final JTable table;
        private JPanel buttons = new JPanel(new FlowLayout());
        public Runnable reload;

        public Table(String... columns) {
            super(new BorderLayout(8, 8));
            setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            rows = new DefaultTableModel(columns, 0) {
                @Override public boolean isCellEditable(int row, int column) { return false; }
            };
            table = new JTable(rows);
            table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
            table.setPreferredScrollableViewportSize(new Dimension(820, 300));
            add(new JScrollPane(table), BorderLayout.CENTER);
            add(buttons, BorderLayout.SOUTH);
        }

        public void action(String label, Runnable action) { buttons.add(button(label, action)); }
        public void row(Object... values) { rows.addRow(values); }
        public void refresh() { rows.setRowCount(0); reload.run(); }
        public String selectedID() {
            require(table.getSelectedRow() >= 0, "Select a row first.");
            return String.valueOf(rows.getValueAt(table.getSelectedRow(), 0));
        }
    }

    // The dialog stays open if validation fails, so the user can correct a value.
    public static class Form extends JPanel {
        public Form() { super(new GridLayout(0, 2, 8, 8)); }
        public JTextField field(String label, String value) {
            JTextField field = new JTextField(value, 24);
            add(new JLabel(label)); add(field); return field;
        }
        public JPasswordField password(String label) {
            JPasswordField field = new JPasswordField(24);
            add(new JLabel(label)); add(field); return field;
        }
        public JComboBox<String> choice(String label, String... values) {
            JComboBox<String> box = new JComboBox<>(values);
            add(new JLabel(label)); add(box); return box;
        }
        public boolean save(Component owner, String title, Runnable save) {
            while (JOptionPane.showConfirmDialog(owner, this, title, JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
                try { save.run(); return true; }
                catch (RuntimeException error) {
                    JOptionPane.showMessageDialog(owner, error.getMessage(), "Please check", JOptionPane.ERROR_MESSAGE);
                }
            }
            return false;
        }
    }
}
