package com.lanshare.ui;

import com.lanshare.network.ClientSessionManager;
import com.lanshare.services.ClientRequestService;
import com.lanshare.services.LoginService;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Point2D;
import java.io.IOException;
import java.util.Arrays;

public final class LoginFrame extends JFrame {

    private record Attempt(
            ClientSessionManager manager,
            ClientRequestService requests,
            LoginService.LoginResult result) { }

    private final JTextField hostField = AppTheme.textField("Server address");
    private final JTextField portField = AppTheme.textField("Port");
    private final JTextField usernameField =
            AppTheme.textField("Enter your username");
    private final JPasswordField passwordField =
            AppTheme.passwordField("Enter your password");
    private final JButton loginButton = AppTheme.primaryButton("Log in");
    private final JLabel status =
            AppTheme.label(" ", 12, Font.PLAIN, AppTheme.DANGER);
    private final JPanel serverPanel = new JPanel();
    private final JButton serverToggle =
            AppTheme.linkButton("Server settings");

    public LoginFrame() {
        super("LANShare");
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        hostField.setText("localhost");
        portField.setText("5003");

        JPanel root = new JPanel(new BorderLayout());
        root.add(new BrandPanel(), BorderLayout.WEST);
        root.add(buildFormSide(), BorderLayout.CENTER);

        setContentPane(root);
        setSize(900, 580);
        setResizable(false);
        setLocationRelativeTo(null);

        loginButton.addActionListener(e -> attemptLogin());
        usernameField.addActionListener(e -> passwordField.requestFocusInWindow());
        passwordField.addActionListener(e -> attemptLogin());

        serverToggle.addActionListener(e -> {
            boolean show = !serverPanel.isVisible();
            serverPanel.setVisible(show);
            serverToggle.setText(show ? "Hide server settings" : "Server settings");
            serverPanel.getParent().revalidate();
        });
    }

    private JPanel buildFormSide() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setBackground(Color.WHITE);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(340, 420));

        JLabel title = AppTheme.label("Welcome back", 26, Font.BOLD, AppTheme.TEXT);
        JLabel subtitle = AppTheme.label(
                "Sign in to continue to your classroom.",
                13, Font.PLAIN, AppTheme.MUTED);

        JPanel usernameRow = AppTheme.labelled("Username", usernameField);
        JPanel passwordRow = AppTheme.labelled("Password", passwordField);

        serverPanel.setOpaque(false);
        serverPanel.setLayout(new GridLayout(1, 2, 10, 0));
        serverPanel.add(AppTheme.labelled("Server", hostField));
        serverPanel.add(AppTheme.labelled("Port", portField));
        serverPanel.setVisible(false);
        serverPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, 70));

        loginButton.setPreferredSize(new Dimension(340, 46));
        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));

        for (JComponent c : new JComponent[]{
                title, subtitle, usernameRow, passwordRow,
                serverToggle, serverPanel, status, loginButton}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }

        form.add(title);
        form.add(Box.createVerticalStrut(6));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(28));
        form.add(usernameRow);
        form.add(Box.createVerticalStrut(16));
        form.add(passwordRow);
        form.add(Box.createVerticalStrut(8));
        form.add(serverToggle);
        form.add(Box.createVerticalStrut(8));
        form.add(serverPanel);
        form.add(Box.createVerticalStrut(12));
        form.add(status);
        form.add(Box.createVerticalStrut(8));
        form.add(loginButton);

        side.add(form);

        return side;
    }

    private void attemptLogin() {

        String host = hostField.getText().trim();
        String username = usernameField.getText().trim();
        char[] password = passwordField.getPassword();

        int parsedPort;

        try {
            parsedPort = Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            Arrays.fill(password, '\0');
            showStatus("Port must be a number.");
            return;
        }

        if (host.isEmpty() || username.isEmpty() || password.length == 0) {
            Arrays.fill(password, '\0');
            showStatus("Enter your username and password.");
            return;
        }

        final int port = parsedPort;

        setBusy(true);

        Async.run(
                () -> {
                    ClientSessionManager manager =
                            new ClientSessionManager(host, port);
                    manager.connect();

                    try {
                        ClientRequestService requests =
                                new ClientRequestService(manager);

                        LoginService.LoginResult result =
                                new LoginService(requests)
                                        .login(username, password);

                        if (!result.successful()) {
                            manager.disconnect();
                        }

                        return new Attempt(manager, requests, result);

                    } catch (IOException e) {
                        manager.disconnect();
                        throw e;
                    }
                },
                attempt -> {
                    setBusy(false);
                    passwordField.setText("");

                    if (attempt.result().successful()) {
                        new DashboardFrame(new AppSession(
                                attempt.manager(),
                                attempt.requests(),
                                attempt.result()
                        )).setVisible(true);

                        dispose();
                    } else {
                        showStatus(attempt.result().message());
                    }
                },
                error -> {
                    setBusy(false);
                    passwordField.setText("");
                    showStatus("Could not reach the server. Check the address and port.");
                }
        );
    }

    private void setBusy(boolean busy) {
        loginButton.setEnabled(!busy);
        loginButton.setText(busy ? "Connecting..." : "Log in");
        if (busy) {
            status.setText(" ");
        }
    }

    private void showStatus(String message) {
        status.setText(message);
    }

    // Left-hand gradient panel with softly drifting light orbs.
    private static final class BrandPanel extends JPanel {

        private double phase;

        private final Timer timer = new Timer(33, e -> {
            phase += 0.012;
            repaint();
        });

        BrandPanel() {
            setPreferredSize(new Dimension(400, 0));
            setBorder(new EmptyBorder(48, 44, 48, 44));
            setLayout(new BorderLayout());

            JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
            top.setOpaque(false);
            top.add(new AppTheme.Avatar("L", 42, Color.WHITE, AppTheme.PRIMARY));
            top.add(AppTheme.label("LANShare", 24, Font.BOLD, Color.WHITE));

            JPanel bottom = new JPanel();
            bottom.setOpaque(false);
            bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));

            JLabel headline = AppTheme.label(
                    "<html><div style='width:300px'>Your classroom,<br>on your own network.</div></html>",
                    28, Font.BOLD, Color.WHITE);

            Color soft = new Color(255, 255, 255, 215);

            JLabel one = AppTheme.label(
                    "Classrooms, sessions and assignments", 14, Font.PLAIN, soft);
            JLabel two = AppTheme.label(
                    "Share materials and collect submissions", 14, Font.PLAIN, soft);
            JLabel three = AppTheme.label(
                    "Send files to nearby devices instantly", 14, Font.PLAIN, soft);

            headline.setAlignmentX(Component.LEFT_ALIGNMENT);
            one.setAlignmentX(Component.LEFT_ALIGNMENT);
            two.setAlignmentX(Component.LEFT_ALIGNMENT);
            three.setAlignmentX(Component.LEFT_ALIGNMENT);

            bottom.add(headline);
            bottom.add(Box.createVerticalStrut(22));
            bottom.add(one);
            bottom.add(Box.createVerticalStrut(10));
            bottom.add(two);
            bottom.add(Box.createVerticalStrut(10));
            bottom.add(three);

            add(top, BorderLayout.NORTH);
            add(bottom, BorderLayout.SOUTH);
        }

        @Override
        public void addNotify() {
            super.addNotify();
            timer.start();
        }

        @Override
        public void removeNotify() {
            timer.stop();
            super.removeNotify();
        }

        private static void orb(Graphics2D g2, double cx, double cy,
                                float radius, int alpha) {
            g2.setPaint(new RadialGradientPaint(
                    new Point2D.Double(cx, cy), radius,
                    new float[]{0f, 1f},
                    new Color[]{
                            new Color(255, 255, 255, alpha),
                            new Color(255, 255, 255, 0)}));
            g2.fill(new Ellipse2D.Double(
                    cx - radius, cy - radius, radius * 2, radius * 2));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            double w = getWidth();
            double h = getHeight();

            g2.setPaint(new GradientPaint(
                    0, 0, new Color(0x16224A),
                    getWidth(), getHeight(), new Color(0x3B5BDB)));
            g2.fillRect(0, 0, getWidth(), getHeight());

            orb(g2, w * 0.15 + Math.sin(phase) * 40,
                    h * 0.80 + Math.cos(phase * 0.8) * 30, 170, 60);
            orb(g2, w * 0.85 + Math.cos(phase * 0.9) * 35,
                    h * 0.18 + Math.sin(phase * 1.1) * 40, 140, 50);
            orb(g2, w * 0.55 + Math.sin(phase * 0.7) * 50,
                    h * 0.50 + Math.cos(phase) * 45, 90, 38);

            g2.dispose();
        }
    }
}