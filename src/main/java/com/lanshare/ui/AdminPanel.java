package com.lanshare.ui;

import com.lanshare.network.MessageType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class AdminPanel extends JPanel {

    private final AppSession session;

    private final DefaultTableModel model = new DefaultTableModel(
            new String[]{"User", "Role", "Status"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };

    private final JTable table = new JTable(model);
    private final JTextField search =
            AppTheme.textField("Search by name or username");
    private final JComboBox<String> roleFilter = new JComboBox<>(
            new String[]{"All roles", "Admin", "Instructor", "Student"});
    private final JLabel countLabel =
            AppTheme.label(" ", 12, Font.PLAIN, AppTheme.MUTED);

    private final JButton editButton = AppTheme.secondaryButton("Edit");
    private final JButton resetButton = AppTheme.secondaryButton("Reset password");
    private final JButton toggleButton = AppTheme.dangerButton("Deactivate");

    private List<Map<String, Object>> allUsers = List.of();
    private final List<Map<String, Object>> visible = new ArrayList<>();

    public AdminPanel(AppSession session) {
        super(new BorderLayout());
        this.session = session;
        setOpaque(false);

        add(buildTableCard(), BorderLayout.CENTER);

        configureTable();
        wireEvents();
        updateActions();
        loadUsers();
    }

    // Lets the overview's quick action open the dialog directly.
    public void promptCreateUser() {
        createUser();
    }

    // ---------------------------------------------------------
    // Layout
    // ---------------------------------------------------------

    private JPanel buildTableCard() {
        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(16, 16, 12, 16));

        search.putClientProperty("JTextField.showClearButton", true);
        search.putClientProperty("JTextField.leadingIcon",
                Icons.of(Icons.Kind.SEARCH, 16, AppTheme.MUTED));
        search.setPreferredSize(new Dimension(320, 42));
        roleFilter.setPreferredSize(new Dimension(150, 42));

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        filters.setOpaque(false);
        filters.add(search);
        filters.add(roleFilter);

        JButton refresh = AppTheme.secondaryButton("Refresh");
        JButton create = AppTheme.primaryButton("Create user");
        create.setIcon(Icons.of(Icons.Kind.PLUS, 16, Color.WHITE));
        create.setIconTextGap(8);
        refresh.addActionListener(e -> loadUsers());
        create.addActionListener(e -> createUser());

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(refresh);
        actions.add(create);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.setBorder(new EmptyBorder(0, 0, 14, 0));
        toolbar.add(filters, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(AppTheme.BORDER));
        scroll.getViewport().setBackground(Color.WHITE);

        JPanel rowActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rowActions.setOpaque(false);
        rowActions.add(editButton);
        rowActions.add(resetButton);
        rowActions.add(toggleButton);

        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(14, 0, 0, 0));
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(rowActions, BorderLayout.EAST);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(scroll, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);

        return card;
    }

    private void configureTable() {
        table.setRowHeight(62);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(true);
        table.setGridColor(AppTheme.BORDER);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionBackground(AppTheme.SELECTION);
        table.setSelectionForeground(AppTheme.TEXT);
        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setDefaultRenderer(new HeaderRenderer());
        table.getTableHeader().setPreferredSize(new Dimension(0, 42));

        table.getColumnModel().getColumn(0).setCellRenderer(new UserRenderer());
        table.getColumnModel().getColumn(1).setCellRenderer(new PillRenderer());
        table.getColumnModel().getColumn(2).setCellRenderer(new PillRenderer());

        table.getColumnModel().getColumn(0).setPreferredWidth(400);
        table.getColumnModel().getColumn(1).setPreferredWidth(160);
        table.getColumnModel().getColumn(2).setPreferredWidth(160);
    }

    private void wireEvents() {
        AppTheme.onChange(search, this::applyFilter);
        roleFilter.addActionListener(e -> applyFilter());

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updateActions();
            }
        });

        editButton.addActionListener(e -> editUser());
        resetButton.addActionListener(e -> resetPassword());
        toggleButton.addActionListener(e -> toggleStatus());
    }

    // ---------------------------------------------------------
    // Data
    // ---------------------------------------------------------

    private void loadUsers() {
        session.request(this, MessageType.GET_USERS, new HashMap<>(), response -> {

            List<Map<String, Object>> loaded = new ArrayList<>();

            if (response.get("users") instanceof List<?> items) {
                for (Object item : items) {
                    if (item instanceof Map<?, ?> map) {
                        Map<String, Object> row = new HashMap<>();
                        map.forEach((k, v) -> row.put(String.valueOf(k), v));
                        loaded.add(row);
                    }
                }
            }

            allUsers = loaded;
            applyFilter();
        });
    }

    private void applyFilter() {
        String query = search.getText().trim().toLowerCase();
        int roleIndex = roleFilter.getSelectedIndex();
        String role = roleIndex <= 0
                ? null : ((String) roleFilter.getSelectedItem()).toUpperCase();

        visible.clear();
        model.setRowCount(0);

        for (Map<String, Object> user : allUsers) {
            String name = str(user.get("fullName"));
            String username = str(user.get("username"));

            if (role != null && !role.equals(str(user.get("role")))) {
                continue;
            }

            if (!query.isEmpty()
                    && !name.toLowerCase().contains(query)
                    && !username.toLowerCase().contains(query)) {
                continue;
            }

            visible.add(user);
            model.addRow(new Object[]{
                    user,
                    str(user.get("role")),
                    Boolean.TRUE.equals(user.get("active"))
                            ? "Active" : "Deactivated"
            });
        }

        countLabel.setText("Showing " + visible.size()
                + " of " + allUsers.size() + " users");
        updateActions();
    }

    private void updateActions() {
        Map<String, Object> user = selectedUser();
        boolean selected = user != null;

        editButton.setEnabled(selected);
        resetButton.setEnabled(selected);
        toggleButton.setEnabled(selected);

        toggleButton.setText(selected && !Boolean.TRUE.equals(user.get("active"))
                ? "Activate" : "Deactivate");
    }

    private Map<String, Object> selectedUser() {
        int row = table.getSelectedRow();
        return row < 0 || row >= visible.size() ? null : visible.get(row);
    }

    // ---------------------------------------------------------
    // Actions
    // ---------------------------------------------------------

    private void createUser() {
        Map<String, Object> data = UserDialog.showCreate(this);

        if (data != null) {
            session.request(this, MessageType.CREATE_USER, data,
                    response -> loadUsers());
        }
    }

    private void editUser() {
        Map<String, Object> user = selectedUser();
        if (user == null) {
            return;
        }

        Map<String, Object> data = UserDialog.showEdit(
                this, str(user.get("fullName")), str(user.get("username")));

        if (data != null) {
            data.put("userId", user.get("userId"));
            session.request(this, MessageType.UPDATE_USER, data,
                    response -> loadUsers());
        }
    }

    private void resetPassword() {
        Map<String, Object> user = selectedUser();
        if (user == null) {
            return;
        }

        JPasswordField password = AppTheme.passwordField("At least 8 characters");
        password.setPreferredSize(new Dimension(320, 42));

        int choice = JOptionPane.showConfirmDialog(
                this,
                AppTheme.labelled("New password", password),
                "Reset password for " + user.get("username"),
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE);

        if (choice != JOptionPane.OK_OPTION) {
            return;
        }

        String newPassword = new String(password.getPassword());

        if (newPassword.length() < 8) {
            JOptionPane.showMessageDialog(this,
                    "The password must be at least 8 characters.");
            return;
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", user.get("userId"));
        payload.put("newPassword", newPassword);

        session.request(this, MessageType.RESET_PASSWORD, payload,
                response -> JOptionPane.showMessageDialog(
                        this, "Password has been reset."));
    }

    private void toggleStatus() {
        Map<String, Object> user = selectedUser();
        if (user == null) {
            return;
        }

        boolean active = Boolean.TRUE.equals(user.get("active"));

        if (active && session.getUserId().equals(user.get("userId"))) {
            JOptionPane.showMessageDialog(this,
                    "You cannot deactivate your own account.");
            return;
        }

        if (active) {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "Deactivate " + user.get("fullName")
                            + "? They will no longer be able to log in.",
                    "Deactivate account",
                    JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.WARNING_MESSAGE);

            if (choice != JOptionPane.OK_OPTION) {
                return;
            }
        }

        Map<String, Object> payload = new HashMap<>();
        payload.put("userId", user.get("userId"));
        payload.put("active", !active);

        session.request(this, MessageType.SET_USER_STATUS, payload,
                response -> loadUsers());
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static String capitalize(String text) {
        return text.isEmpty() ? text
                : text.charAt(0) + text.substring(1).toLowerCase();
    }

    // ---------------------------------------------------------
    // Table renderers
    // ---------------------------------------------------------

    private static final class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            super.getTableCellRendererComponent(
                    table, value, false, false, row, column);

            setOpaque(true);
            setBackground(AppTheme.BACKGROUND);
            setForeground(AppTheme.MUTED);
            setFont(AppTheme.font(12, Font.BOLD));
            setHorizontalAlignment(SwingConstants.LEFT);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, AppTheme.BORDER),
                    new EmptyBorder(0, 14, 0, 14)));

            return this;
        }
    }

    // Avatar, full name and @username in one cell.
    private static final class UserRenderer implements TableCellRenderer {

        private final JPanel panel = new JPanel(new BorderLayout(12, 0));
        private final AppTheme.Avatar avatar =
                new AppTheme.Avatar("?", 38, AppTheme.PRIMARY, Color.WHITE);
        private final JLabel name =
                AppTheme.label(" ", 13, Font.BOLD, AppTheme.TEXT);
        private final JLabel handle =
                AppTheme.label(" ", 12, Font.PLAIN, AppTheme.MUTED);

        UserRenderer() {
            panel.setBorder(new EmptyBorder(0, 14, 0, 14));

            JPanel avatarHolder = new JPanel(new GridBagLayout());
            avatarHolder.setOpaque(false);
            avatarHolder.add(avatar);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(name);
            text.add(handle);

            JPanel textHolder = new JPanel(new GridBagLayout());
            textHolder.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.anchor = GridBagConstraints.WEST;
            c.weightx = 1;
            textHolder.add(text, c);

            panel.add(avatarHolder, BorderLayout.WEST);
            panel.add(textHolder, BorderLayout.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            Map<?, ?> user = value instanceof Map<?, ?> map ? map : Map.of();

            String fullName = str(user.get("fullName"));
            String username = str(user.get("username"));
            String key = str(user.get("userId"));

            avatar.setIdentity(AppTheme.initials(fullName),
                    AppTheme.avatarColor(key.isEmpty() ? username : key));
            name.setText(fullName);
            handle.setText("@" + username);

            panel.setBackground(isSelected ? AppTheme.SELECTION
                    : (row % 2 == 0 ? Color.WHITE : AppTheme.STRIPE));

            return panel;
        }
    }

    private static final class PillRenderer implements TableCellRenderer {

        private final JPanel panel = new JPanel(new GridBagLayout());
        private final AppTheme.Pill pill = new AppTheme.Pill();

        PillRenderer() {
            GridBagConstraints c = new GridBagConstraints();
            c.anchor = GridBagConstraints.WEST;
            c.weightx = 1;
            c.insets = new Insets(0, 14, 0, 0);
            panel.add(pill, c);
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table, Object value, boolean isSelected,
                boolean hasFocus, int row, int column) {

            String text = String.valueOf(value);

            switch (text) {
                case "ADMIN" -> pill.setPill("Admin",
                        new Color(0x5B3FC4), new Color(0xEDE7FF));
                case "INSTRUCTOR" -> pill.setPill("Instructor",
                        new Color(0x2F4AB8), new Color(0xE3EAFF));
                case "STUDENT" -> pill.setPill("Student",
                        new Color(0x19786F), new Color(0xDDF3F1));
                case "Active" -> pill.setPill("Active",
                        AppTheme.SUCCESS, AppTheme.SUCCESS_BG);
                default -> pill.setPill(capitalize(text),
                        AppTheme.DANGER, AppTheme.DANGER_BG);
            }

            panel.setBackground(isSelected ? AppTheme.SELECTION
                    : (row % 2 == 0 ? Color.WHITE : AppTheme.STRIPE));

            return panel;
        }
    }
}