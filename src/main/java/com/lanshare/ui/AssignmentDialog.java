package com.lanshare.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public final class AssignmentDialog extends JDialog {

    private final boolean creating;

    private final JTextField title = AppTheme.textField("e.g. Lab 3 - Linked Lists");
    private final JTextArea instructions = new JTextArea(4, 20);
    private final JSpinner dateSpinner;
    private final JSpinner timeSpinner;
    private final JSpinner sizeSpinner =
            new JSpinner(new SpinnerNumberModel(10, 1, 20, 1));
    private final JLabel error =
            AppTheme.label(" ", 12, Font.PLAIN, AppTheme.DANGER);

    private Map<String, Object> result;

    private AssignmentDialog(Window owner, boolean creating,
                             String currentTitle, String currentInstructions,
                             Instant currentDeadline, long currentMaxBytes) {

        super(owner, creating ? "New assignment" : "Edit assignment",
                ModalityType.APPLICATION_MODAL);

        this.creating = creating;

        Instant defaultDeadline = currentDeadline != null
                ? currentDeadline
                : Instant.now().plusSeconds(7L * 24 * 3600);

        Calendar cal = Calendar.getInstance();
        cal.setTime(Date.from(defaultDeadline));

        dateSpinner = new JSpinner(new SpinnerDateModel(cal.getTime(), null, null, Calendar.DAY_OF_MONTH));
        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));

        timeSpinner = new JSpinner(new SpinnerDateModel(cal.getTime(), null, null, Calendar.MINUTE));
        timeSpinner.setEditor(new JSpinner.DateEditor(timeSpinner, "HH:mm"));

        title.setText(currentTitle);
        instructions.setText(currentInstructions);
        instructions.setLineWrap(true);
        instructions.setWrapStyleWord(true);
        instructions.setFont(AppTheme.font(14, Font.PLAIN));
        instructions.setMargin(new Insets(8, 10, 8, 10));

        if (currentMaxBytes > 0) {
            int mb = (int) Math.min(20, Math.max(1, currentMaxBytes / (1024 * 1024)));
            sizeSpinner.setValue(mb);
        }

        JScrollPane instructionsScroll = new JScrollPane(instructions);
        instructionsScroll.setBorder(BorderFactory.createLineBorder(AppTheme.BORDER));
        instructionsScroll.setPreferredSize(new Dimension(300, 100));
        instructionsScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(new EmptyBorder(26, 28, 22, 28));
        body.setPreferredSize(new Dimension(460, 520));

        JLabel heading = AppTheme.label(
                creating ? "Create an assignment" : "Edit assignment",
                20, Font.BOLD, AppTheme.TEXT);
        JLabel subtitle = AppTheme.label(
                "Students will see this once you publish it.",
                13, Font.PLAIN, AppTheme.MUTED);

        heading.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel deadlineRow = new JPanel(new GridLayout(1, 2, 10, 0));
        deadlineRow.setOpaque(false);
        deadlineRow.add(AppTheme.labelled("Deadline date", dateSpinner));
        deadlineRow.add(AppTheme.labelled("Deadline time", timeSpinner));
        deadlineRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        deadlineRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        JPanel sizeRow = AppTheme.labelled("Max submission size (MB)", sizeSpinner);
        sizeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        sizeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        body.add(heading);
        body.add(Box.createVerticalStrut(4));
        body.add(subtitle);
        body.add(Box.createVerticalStrut(20));
        body.add(left(AppTheme.labelled("Title", title)));
        body.add(Box.createVerticalStrut(14));
        body.add(left(AppTheme.labelled("Instructions", instructionsScroll)));
        body.add(Box.createVerticalStrut(14));
        body.add(deadlineRow);
        body.add(Box.createVerticalStrut(14));
        body.add(sizeRow);
        body.add(Box.createVerticalStrut(10));
        error.setAlignmentX(Component.LEFT_ALIGNMENT);
        body.add(error);
        body.add(Box.createVerticalGlue());

        JButton cancel = AppTheme.secondaryButton("Cancel");
        JButton save = AppTheme.primaryButton(
                creating ? "Create assignment" : "Save changes");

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
        String titleText = title.getText().trim();
        String instructionsText = instructions.getText().trim();

        if (titleText.isEmpty() || instructionsText.isEmpty()) {
            error.setText("Title and instructions are required.");
            return;
        }

        Calendar datePart = Calendar.getInstance();
        datePart.setTime((Date) dateSpinner.getValue());

        Calendar timePart = Calendar.getInstance();
        timePart.setTime((Date) timeSpinner.getValue());

        LocalDate date = LocalDate.of(
                datePart.get(Calendar.YEAR),
                datePart.get(Calendar.MONTH) + 1,
                datePart.get(Calendar.DAY_OF_MONTH));

        LocalTime time = LocalTime.of(
                timePart.get(Calendar.HOUR_OF_DAY),
                timePart.get(Calendar.MINUTE));

        Instant deadline = LocalDateTime.of(date, time)
                .atZone(ZoneId.systemDefault())
                .toInstant();

        if (!deadline.isAfter(Instant.now())) {
            error.setText("The deadline must be in the future.");
            return;
        }

        int mb = (int) sizeSpinner.getValue();

        Map<String, Object> data = new HashMap<>();
        data.put("title", titleText);
        data.put("instructions", instructionsText);
        data.put("deadline", deadline.toString());
        data.put("maxSubmissionSize", (long) mb * 1024 * 1024);

        result = data;
        dispose();
    }

    public static Map<String, Object> showCreate(Component parent) {
        AssignmentDialog dialog = new AssignmentDialog(
                SwingUtilities.getWindowAncestor(parent),
                true, "", "", null, 0);
        dialog.setVisible(true);
        return dialog.result;
    }

    public static Map<String, Object> showEdit(
            Component parent, String title, String instructions,
            Instant deadline, long maxBytes) {

        AssignmentDialog dialog = new AssignmentDialog(
                SwingUtilities.getWindowAncestor(parent),
                false, title, instructions, deadline, maxBytes);
        dialog.setVisible(true);
        return dialog.result;
    }
}