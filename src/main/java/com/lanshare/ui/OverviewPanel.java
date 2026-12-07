package com.lanshare.ui;

import com.lanshare.models.UserRole;
import com.lanshare.network.MessageType;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

public final class OverviewPanel extends JPanel {

    public record QuickAction(Icons.Kind icon, String title,
                              String description, Color accent,
                              Runnable action) { }

    private final AppSession session;
    private final boolean admin;

    private final AppTheme.StatCard totalCard = new AppTheme.StatCard(
            "TOTAL USERS", "All registered accounts",
            AppTheme.PRIMARY, Icons.Kind.USERS);
    private final AppTheme.StatCard instructorCard = new AppTheme.StatCard(
            "INSTRUCTORS", "Can run classrooms",
            AppTheme.PURPLE, Icons.Kind.BOOK);
    private final AppTheme.StatCard studentCard = new AppTheme.StatCard(
            "STUDENTS", "Enrolled learners",
            AppTheme.TEAL, Icons.Kind.CAP);
    private final AppTheme.StatCard inactiveCard = new AppTheme.StatCard(
            "DEACTIVATED", "Cannot log in",
            AppTheme.DANGER, Icons.Kind.BAN);

    private final DistributionBar distribution = new DistributionBar();
    private final JLabel adminCount =
            AppTheme.label("0", 13, Font.BOLD, AppTheme.TEXT);
    private final JLabel instructorCount =
            AppTheme.label("0", 13, Font.BOLD, AppTheme.TEXT);
    private final JLabel studentCount =
            AppTheme.label("0", 13, Font.BOLD, AppTheme.TEXT);

    public OverviewPanel(AppSession session, List<QuickAction> actions) {
        super(new BorderLayout(0, 20));
        this.session = session;
        this.admin = session.getRole() == UserRole.ADMIN;
        setOpaque(false);

        add(buildHero(), BorderLayout.NORTH);
        add(admin ? buildAdminBody(actions) : buildSimpleBody(actions),
                BorderLayout.CENTER);
    }

    // ---------------------------------------------------------
    // Layout
    // ---------------------------------------------------------

    private JPanel buildHero() {
        String first = session.getFullName().trim();

        String date = LocalDate.now().format(
                DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH));

        String subtitle = switch (session.getRole()) {
            case ADMIN -> "Here is a quick look at the people on your network.";
            case INSTRUCTOR -> "Your classrooms and students are one click away.";
            case STUDENT -> "Your classes and assignments are ready when you are.";
        };

        return new AppTheme.HeroBanner(date, greeting() + ", " + first, subtitle);
    }

    private static String greeting() {
        int hour = LocalTime.now().getHour();

        if (hour < 12) {
            return "Good morning";
        }

        return hour < 17 ? "Good afternoon" : "Good evening";
    }

    private JPanel buildAdminBody(List<QuickAction> actions) {
        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);

        JPanel stats = new JPanel(new GridLayout(1, 4, 12, 0));
        stats.setOpaque(false);
        stats.add(totalCard);
        stats.add(instructorCard);
        stats.add(studentCard);
        stats.add(inactiveCard);

        JPanel lower = new JPanel(new GridLayout(1, 2, 16, 0));
        lower.setOpaque(false);
        lower.add(buildDistributionCard());
        lower.add(buildActionColumn(actions));

        body.add(stats, BorderLayout.NORTH);
        body.add(lower, BorderLayout.CENTER);

        return body;
    }

    private JPanel buildSimpleBody(List<QuickAction> actions) {
        JPanel tiles = new JPanel(new GridLayout(1, Math.max(1, actions.size()), 16, 0));
        tiles.setOpaque(false);

        for (QuickAction action : actions) {
            tiles.add(tile(action));
        }

        JPanel body = new JPanel(new BorderLayout(0, 20));
        body.setOpaque(false);
        body.add(tiles, BorderLayout.NORTH);
        body.add(AppTheme.emptyState(
                        "Nothing here yet",
                        "Your recent activity will show up here once classrooms and assignments are set up."),
                BorderLayout.CENTER);

        return body;
    }

    private JPanel buildActionColumn(List<QuickAction> actions) {
        JPanel column = new JPanel(new GridLayout(0, 1, 0, 8));
        column.setOpaque(false);

        for (QuickAction action : actions) {
            column.add(tile(action));
        }

        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.setOpaque(false);
        wrapper.add(AppTheme.label("Quick actions", 16, Font.BOLD, AppTheme.TEXT),
                BorderLayout.NORTH);
        wrapper.add(column, BorderLayout.CENTER);

        return wrapper;
    }

    private static AppTheme.ActionTile tile(QuickAction action) {
        return new AppTheme.ActionTile(action.icon(), action.title(),
                action.description(), action.accent(), action.action());
    }

    private JPanel buildDistributionCard() {
        AppTheme.RoundedPanel card = new AppTheme.RoundedPanel(
                new BorderLayout(0, 16), 16, AppTheme.SURFACE, AppTheme.BORDER);
        card.setBorder(new EmptyBorder(18, 20, 18, 20));

        card.add(AppTheme.label("People on LANShare", 16, Font.BOLD, AppTheme.TEXT),
                BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setOpaque(false);
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));

        distribution.setAlignmentX(Component.LEFT_ALIGNMENT);
        center.add(distribution);
        center.add(Box.createVerticalStrut(18));
        center.add(legendRow("Admins", DistributionBar.COLORS[0], adminCount));
        center.add(Box.createVerticalStrut(10));
        center.add(legendRow("Instructors", DistributionBar.COLORS[1], instructorCount));
        center.add(Box.createVerticalStrut(10));
        center.add(legendRow("Students", DistributionBar.COLORS[2], studentCount));

        card.add(center, BorderLayout.CENTER);

        return card;
    }

    private static JPanel legendRow(String name, Color color, JLabel count) {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);
        left.add(new Dot(color));
        left.add(AppTheme.label(name, 13, Font.PLAIN, AppTheme.MUTED));

        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 26));
        row.add(left, BorderLayout.WEST);
        row.add(count, BorderLayout.EAST);

        return row;
    }

    // ---------------------------------------------------------
    // Data
    // ---------------------------------------------------------

    public void refresh() {
        if (!admin) {
            return;
        }

        session.request(this, MessageType.GET_USERS, new HashMap<>(), response -> {

            int total = 0;
            int admins = 0;
            int instructors = 0;
            int students = 0;
            int inactive = 0;

            if (response.get("users") instanceof List<?> items) {
                for (Object item : items) {
                    if (item instanceof Map<?, ?> user) {
                        total++;

                        switch (String.valueOf(user.get("role"))) {
                            case "ADMIN" -> admins++;
                            case "INSTRUCTOR" -> instructors++;
                            case "STUDENT" -> students++;
                            default -> { }
                        }

                        if (!Boolean.TRUE.equals(user.get("active"))) {
                            inactive++;
                        }
                    }
                }
            }

            totalCard.setValue(String.valueOf(total));
            instructorCard.setValue(String.valueOf(instructors));
            studentCard.setValue(String.valueOf(students));
            inactiveCard.setValue(String.valueOf(inactive));

            adminCount.setText(String.valueOf(admins));
            instructorCount.setText(String.valueOf(instructors));
            studentCount.setText(String.valueOf(students));

            distribution.setCounts(admins, instructors, students);
        });
    }

    // ---------------------------------------------------------
    // Small custom components
    // ---------------------------------------------------------

    private static final class Dot extends JComponent {

        private final Color color;

        Dot(Color color) {
            this.color = color;
            setPreferredSize(new Dimension(10, 10));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.fillOval(0, 0, 10, 10);
            g2.dispose();
        }
    }

    private static final class DistributionBar extends JComponent {

        static final Color[] COLORS = {
                AppTheme.PURPLE, AppTheme.PRIMARY, AppTheme.TEAL
        };

        private final int[] counts = new int[3];

        DistributionBar() {
            setPreferredSize(new Dimension(100, 14));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 14));
        }

        void setCounts(int admins, int instructors, int students) {
            counts[0] = admins;
            counts[1] = instructors;
            counts[2] = students;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int total = counts[0] + counts[1] + counts[2];
            int h = getHeight();

            if (total == 0) {
                g2.setColor(AppTheme.BORDER);
                g2.fillRoundRect(0, 0, getWidth(), h, h, h);
                g2.dispose();
                return;
            }

            int segments = 0;
            for (int count : counts) {
                if (count > 0) {
                    segments++;
                }
            }

            int gap = 4;
            double usable = getWidth() - (segments - 1) * gap;
            double x = 0;

            for (int i = 0; i < counts.length; i++) {
                if (counts[i] == 0) {
                    continue;
                }

                double width = usable * counts[i] / total;
                g2.setColor(COLORS[i]);
                g2.fillRoundRect((int) Math.round(x), 0,
                        (int) Math.round(width), h, h, h);
                x += width + gap;
            }

            g2.dispose();
        }
    }
}