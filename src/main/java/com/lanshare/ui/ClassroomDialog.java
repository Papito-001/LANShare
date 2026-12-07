package com.lanshare.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.HashMap;
import java.util.Map;

public final class ClassroomDialog extends JDialog {

    private final JTextField name =
            AppTheme.textField("e.g. Java Programming - Batch 12");
    private final JTextArea description = new JTextArea(3, 20);
    private final JLabel error =
            AppTheme.label(" ", 12, Font.PLAIN, AppTheme.DANGER);

    private Map<String, Object> result;

    private ClassroomDialog(Window owner) {
        super(owner, "New classroom", ModalityType.APPLICATION_MODAL);

        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        description.setFont(AppTheme.font(14, Font.PLAIN));
        description.setMargin(new Insets(8, 10, 8, 10));

        JScrollPane descriptionScroll = new JScrollPane(description);
        descriptionScroll.setBorder(
                BorderFactory.createLineBorder(AppTheme.BORDER));
        descriptionScroll.setPreferredSize(new Dimension(260, 96));
        descriptionScroll.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 96));

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(26, 28, 22, 28));
        body.setPreferredSize(new Dimension(440, 400));

        JLabel title = AppTheme.label(
                "Create a classroom", 20, Font.BOLD, AppTheme.TEXT);
        JLabel subtitle = AppTheme.label(
                "A join code is generated for your students.",
                13, Font.PLAIN, AppTheme.MUTED);

        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel nameRow = AppTheme.labelled("Classroom name", name);
        JPanel descriptionRow =
                AppTheme.labelled("Description (optional)", descriptionScroll);
        nameRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        descriptionRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        error.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(title);
        body.add(Box.createVerticalStrut(4));
        body.add(subtitle);
        body.add(Box.createVerticalStrut(22));
        body.add(nameRow);
        body.add(Box.createVerticalStrut(14));
        body.add(descriptionRow);
        body.add(Box.createVerticalStrut(12));
        body.add(error);
        body.add(Box.createVerticalGlue());

        JButton cancel = AppTheme.secondaryButton("Cancel");
        JButton create = AppTheme.primaryButton("Create classroom");

        cancel.addActionListener(e -> dispose());
        create.addActionListener(e -> submit());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setAlignmentX(Component.LEFT_ALIGNMENT);
        buttons.add(cancel);
        buttons.add(create);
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
        String classroomName = name.getText().trim();

        if (classroomName.isEmpty()) {
            error.setText("Give the classroom a name.");
            return;
        }

        Map<String, Object> data = new HashMap<>();
        data.put("name", classroomName);
        data.put("description", description.getText().trim());

        result = data;
        dispose();
    }

    // Returns the form data, or null if the user cancelled.
    public static Map<String, Object> show(Component parent) {
        ClassroomDialog dialog = new ClassroomDialog(
                SwingUtilities.getWindowAncestor(parent));
        dialog.setVisible(true);
        return dialog.result;
    }
}