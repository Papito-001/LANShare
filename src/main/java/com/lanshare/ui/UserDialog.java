package com.lanshare.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

public final class UserDialog extends JDialog {

    private final boolean creating;

    private final JTextField fullName = AppTheme.textField("e.g. Ada Okafor");
    private final JTextField username = AppTheme.textField("e.g. ada.okafor");
    private final JPasswordField password =
            AppTheme.passwordField("At least 8 characters");
    private final JComboBox<String> role =
            new JComboBox<>(new String[]{"Instructor", "Student", "Admin"});
    private final JLabel error =
            AppTheme.label(" ", 12, Font.PLAIN, AppTheme.DANGER);

    private Map<String, Object> result;

    private UserDialog(Window owner, boolean creating,
                       String currentName, String currentUsername) {

        super(owner, creating ? "Create user" : "Edit user",
                ModalityType.APPLICATION_MODAL);

        this.creating = creating;
        fullName.setText(currentName);
        username.setText(currentUsername);
        role.setPreferredSize(new Dimension(260, 42));
        role.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(26, 28, 22, 28));
        body.setPreferredSize(new Dimension(420, creating ? 500 : 340));

        JLabel title = AppTheme.label(
                creating ? "Create a new user" : "Edit user",
                20, Font.BOLD, AppTheme.TEXT);
        JLabel subtitle = AppTheme.label(
                creating ? "They can log in straight away."
                        : "Update the name or username.",
                13, Font.PLAIN, AppTheme.MUTED);

        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(title);
        body.add(Box.createVerticalStrut(4));
        body.add(subtitle);
        body.add(Box.createVerticalStrut(22));
        body.add(left(AppTheme.labelled("Full name", fullName)));
        body.add(Box.createVerticalStrut(14));
        body.add(left(AppTheme.labelled("Username", username)));

        if (creating) {
            body.add(Box.createVerticalStrut(14));
            body.add(left(AppTheme.labelled("Password", password)));
            body.add(Box.createVerticalStrut(14));
            body.add(left(AppTheme.labelled("Role", role)));
        }

        body.add(Box.createVerticalStrut(12));
        error.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(error);
        body.add(Box.createVerticalGlue());

        JButton cancel = AppTheme.secondaryButton("Cancel");
        JButton save = AppTheme.primaryButton(
                creating ? "Create user" : "Save changes");

        cancel.addActionListener(e -> dispose());
        save.addActionListener(e -> submit());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(cancel);
        buttons.add(save);
        body.add(buttons);

        setContentPane(body);
        getRootPane().registerKeyboardAction(
                e -> dispose(),
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);

        pack();
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private static JComponent left(JComponent component) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        return component;
    }

    private void submit() {
        String name = fullName.getText().trim();
        String user = username.getText().trim();
        String pass = new String(password.getPassword());

        if (name.isEmpty() || user.isEmpty()) {
            error.setText("Full name and username are required.");
            return;
        }

        if (creating && pass.length() < 8) {
            error.setText("Password must be at least 8 characters.");
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("fullName", name);
        data.put("username", user);

        if (creating) {
            data.put("password", pass);
            data.put("role", ((String) role.getSelectedItem()).toUpperCase());
        }

        result = data;
        dispose();
    }

    // Returns the form data, or null if the user cancelled.
    public static Map<String, Object> showCreate(Component parent) {
        UserDialog dialog = new UserDialog(
                SwingUtilities.getWindowAncestor(parent), true, "", "");
        dialog.setVisible(true);
        return dialog.result;
    }

    public static Map<String, Object> showEdit(
            Component parent, String fullName, String username) {

        UserDialog dialog = new UserDialog(
                SwingUtilities.getWindowAncestor(parent), false,
                fullName, username);
        dialog.setVisible(true);
        return dialog.result;
    }
}