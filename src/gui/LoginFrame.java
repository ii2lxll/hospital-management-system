package gui;

import javax.swing.*;
import java.awt.BorderLayout;
import model.User;
import service.UserManager;

public class LoginFrame extends JFrame {
    public LoginFrame() {
        Ui.Form form = new Ui.Form();
        JTextField username = form.field("Username", "");
        JPasswordField password = form.password("Password");
        JPanel panel = new JPanel(new BorderLayout(10, 10));
        panel.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        panel.add(form, BorderLayout.CENTER);
        JPanel buttons = new JPanel();
        buttons.add(Ui.button("Login", () -> {
            User user = new UserManager().login(Ui.text(username), new String(password.getPassword()));
            Ui.require(user != null, "Incorrect login details or inactive account.");
            new Dashboard(user);
            dispose();
        }));
        buttons.add(Ui.button("Register as Patient", () -> AccountWindow.register(this)));
        panel.add(buttons, BorderLayout.SOUTH);
        Ui.open(this, "APU Medical Centre - Login", panel);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
    }
}
