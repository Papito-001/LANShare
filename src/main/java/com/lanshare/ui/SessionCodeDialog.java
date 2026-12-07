package com.lanshare.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;

public final class SessionCodeDialog extends JDialog {

    private final JTextField code = AppTheme.textField("e.g. K7M2QX");
    private final JLabel error =
            AppTheme.label(" ", 12, Font.PLAIN, AppTheme.DANGER);

    private String result;

    private SessionCodeDialog(Window owner, String classroomName) {
        super(owner, "Join live session", ModalityType.APPLICATION_MODAL);

        code.setFont(AppTheme.font(20, Font.BOLD));
        code.setHorizontalAlignment(SwingConstants.CENTER);
        code.setPreferredSize(new Dimension(220, 52));
        code.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(26, 28, 22, 28));
        body.setPreferredSize(new Dimension(400, 280));

        JLabel title = AppTheme.label(
                "Join live session", 20, Font.BOLD, AppTheme.TEXT);
        JLabel subtitle = AppTheme.label(
                "Enter the 6-character code your instructor shared for "
                        + classroomName + ".",
                13, Font.PLAIN, AppTheme.MUTED);

        JPanel codeRow = AppTheme.labelled("Session code", code);

        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        codeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        error.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(title);
        body.add(Box.createVerticalStrut(4));
        body.add(subtitle);
        body.add(Box.createVerticalStrut(22));
        body.add(codeRow);
        body.add(Box.createVerticalStrut(12));
        body.add(error);
        body.add(Box.createVerticalGlue());

        JButton cancel = AppTheme.secondaryButton("Cancel");
        JButton join = AppTheme.primaryButton("Join session");

        cancel.addActionListener(e -> dispose());
        join.addActionListener(e -> submit());
        code.addActionListener(e -> submit());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(cancel);
        buttons.add(join);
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

    private void submit() {
        String value = code.getText().replaceAll("\\s+", "").toUpperCase();

        if (value.length() != 6) {
            error.setText("Session codes are 6 characters long.");
            return;
        }

        result = value;
        dispose();
    }

    // Returns the cleaned code, or null if the user cancelled.
    public static String show(Component parent, String classroomName) {
        SessionCodeDialog dialog = new SessionCodeDialog(
                SwingUtilities.getWindowAncestor(parent), classroomName);
        dialog.setVisible(true);
        return dialog.result;
    }
}