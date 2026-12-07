package com.lanshare.ui;

import com.lanshare.services.MaterialsSender;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.Map;

public final class StudentClassroomDetailPanel extends JPanel {

    public StudentClassroomDetailPanel(AppSession session,
                                       Map<String, Object> classroom,
                                       Runnable onBack) {

        super(new BorderLayout(0, 16));
        setOpaque(false);

        String classroomId = String.valueOf(classroom.get("classroomId"));
        String name = String.valueOf(classroom.get("name"));

        JButton back = AppTheme.linkButton("\u2190  Back to my classrooms");
        back.addActionListener(e -> onBack.run());

        JPanel backRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        backRow.setOpaque(false);
        backRow.add(back);

        JLabel title = AppTheme.label(name, 22, Font.BOLD, AppTheme.TEXT);
        title.setBorder(new EmptyBorder(4, 0, 0, 0));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        backRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(backRow);
        header.add(title);

        add(header, BorderLayout.NORTH);
        JTabbedPane tabs = new JTabbedPane();
        tabs.addTab("Assignments", new StudentAssignmentsPanel(session, classroomId));
        MaterialsPanelFactory.addStudentTab(tabs, new MaterialsSender(session.getRequestService()), classroomId);
        add(tabs, BorderLayout.CENTER);
    }
}