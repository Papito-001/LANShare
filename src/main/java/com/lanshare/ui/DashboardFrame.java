package com.lanshare.ui;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.ArrayList;
import java.util.List;

public final class DashboardFrame extends JFrame {

    private record Page(String nav, String title, String subtitle,
                        JComponent view, Icons.Kind icon) { }

    private static final Color NAV_ICON = new Color(0xC9D3E6);

    private static final String NAV_BASE =
            "arc: 12; borderWidth: 0; focusWidth: 0; margin: 11,16,11,16; ";

    private static final String NAV_NORMAL = NAV_BASE
            + "background: #111A2E; foreground: #C9D3E6; "
            + "hoverBackground: #1B2742; pressedBackground: #223152";

    private static final String NAV_SELECTED = NAV_BASE
            + "background: #3B5BDB; foreground: #FFFFFF; "
            + "hoverBackground: #3B5BDB; pressedBackground: #3B5BDB";

    private static final String SIDEBAR_BUTTON =
            "arc: 12; borderWidth: 1; focusWidth: 0; margin: 9,14,9,14; "
                    + "background: #111A2E; foreground: #C9D3E6; "
                    + "borderColor: #2B3A5C; hoverBorderColor: #3A4C75; "
                    + "hoverBackground: #1B2742; pressedBackground: #223152";

    private final AppSession session;
    private final List<Page> pages;
    private final List<JButton> navButtons = new ArrayList<>();

    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final JPanel header = new JPanel();
    private final JLabel pageTitle =
            AppTheme.label(" ", 24, Font.BOLD, AppTheme.TEXT);
    private final JLabel pageSubtitle =
            AppTheme.label(" ", 13, Font.PLAIN, AppTheme.MUTED);

    private OverviewPanel overview;
    private AdminPanel adminPanel;
    private ClassroomsPanel classroomsPanel;
    private StudentClassroomsPanel studentPanel;
    private MainFrame lanShareWindow;

    public DashboardFrame(AppSession session) {
        super("LANShare");
        this.session = session;
        this.pages = buildPages();

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1000, 680));
        setSize(1200, 780);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        content.setOpaque(false);
        for (Page page : pages) {
            content.add(page.view(), page.nav());
        }

        add(buildSidebar(), BorderLayout.WEST);
        add(buildMain(), BorderLayout.CENTER);

        select(0);

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                session.disconnectQuietly();
            }
        });
    }

    // ---------------------------------------------------------
    // Pages
    // ---------------------------------------------------------

    private List<Page> buildPages() {
        List<OverviewPanel.QuickAction> actions = new ArrayList<>();
        List<Page> list = new ArrayList<>();

        OverviewPanel.QuickAction lan = new OverviewPanel.QuickAction(
                Icons.Kind.SHARE, "LAN file sharing",
                "Send files to nearby devices", AppTheme.TEAL,
                this::openLanSharing);

        switch (session.getRole()) {

            case ADMIN -> {
                adminPanel = new AdminPanel(session);

                actions.add(new OverviewPanel.QuickAction(
                        Icons.Kind.PLUS, "Create a user",
                        "Add an instructor, student or admin", AppTheme.PRIMARY,
                        () -> {
                            select(1);
                            adminPanel.promptCreateUser();
                        }));
                actions.add(new OverviewPanel.QuickAction(
                        Icons.Kind.USERS, "Manage users",
                        "Edit, reset passwords, control access", AppTheme.PURPLE,
                        () -> select(1)));
                actions.add(lan);

                overview = new OverviewPanel(session, actions);

                list.add(new Page("Overview", "Overview", "",
                        overview, Icons.Kind.DASHBOARD));
                list.add(new Page("Users", "User management",
                        "Create accounts, reset passwords and control access.",
                        adminPanel, Icons.Kind.USERS));
            }

            case INSTRUCTOR -> {
                classroomsPanel = new ClassroomsPanel(session);

                actions.add(new OverviewPanel.QuickAction(
                        Icons.Kind.PLUS, "New classroom",
                        "Create a class and get a join code", AppTheme.PRIMARY,
                        () -> {
                            select(1);
                            classroomsPanel.promptCreateClassroom();
                        }));
                actions.add(new OverviewPanel.QuickAction(
                        Icons.Kind.BOOK, "My classrooms",
                        "Classes, sessions and assignments", AppTheme.PURPLE,
                        () -> select(1)));
                actions.add(lan);

                overview = new OverviewPanel(session, actions);

                list.add(new Page("Overview", "Overview", "",
                        overview, Icons.Kind.DASHBOARD));
                list.add(new Page("Classrooms", "Classrooms",
                        "Create classes and share join codes with your students.",
                        classroomsPanel, Icons.Kind.BOOK));
            }

            case STUDENT -> {
                studentPanel = new StudentClassroomsPanel(session);

                actions.add(new OverviewPanel.QuickAction(
                        Icons.Kind.PLUS, "Join a classroom",
                        "Enter the code from your instructor", AppTheme.PRIMARY,
                        () -> {
                            select(1);
                            studentPanel.promptJoin();
                        }));
                actions.add(new OverviewPanel.QuickAction(
                        Icons.Kind.CAP, "My classrooms",
                        "See the classes you're enrolled in", AppTheme.PURPLE,
                        () -> select(1)));
                actions.add(lan);

                overview = new OverviewPanel(session, actions);

                list.add(new Page("Overview", "Overview", "",
                        overview, Icons.Kind.DASHBOARD));
                list.add(new Page("My classrooms", "My classrooms",
                        "Join classes with a code and see everything you're enrolled in.",
                        studentPanel, Icons.Kind.CAP));
            }
        }

        return list;
    }

    // ---------------------------------------------------------
    // Layout
    // ---------------------------------------------------------

    private JPanel buildMain() {
        JPanel main = new JPanel(new BorderLayout(0, 20));
        main.setBackground(AppTheme.BACKGROUND);
        main.setBorder(new EmptyBorder(26, 30, 26, 30));

        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        pageTitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        pageSubtitle.setAlignmentX(Component.LEFT_ALIGNMENT);
        header.add(pageTitle);
        header.add(Box.createVerticalStrut(4));
        header.add(pageSubtitle);

        main.add(header, BorderLayout.NORTH);
        main.add(content, BorderLayout.CENTER);

        return main;
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(AppTheme.SIDEBAR);
        sidebar.setPreferredSize(new Dimension(250, 0));
        sidebar.setBorder(new EmptyBorder(26, 18, 22, 18));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));

        JPanel brand = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brand.setOpaque(false);
        brand.add(new AppTheme.Avatar("L", 38, AppTheme.PRIMARY, Color.WHITE));
        brand.add(AppTheme.label("LANShare", 20, Font.BOLD, Color.WHITE));
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel menu = AppTheme.label("MENU", 11, Font.BOLD, new Color(0x7F8BA5));
        menu.setBorder(new EmptyBorder(0, 6, 0, 0));
        menu.setAlignmentX(Component.LEFT_ALIGNMENT);

        top.add(brand);
        top.add(Box.createVerticalStrut(32));
        top.add(menu);
        top.add(Box.createVerticalStrut(10));

        for (int i = 0; i < pages.size(); i++) {
            JButton nav = navButton(i);
            navButtons.add(nav);
            top.add(nav);
            top.add(Box.createVerticalStrut(6));
        }

        sidebar.add(top, BorderLayout.NORTH);
        sidebar.add(buildSidebarFooter(), BorderLayout.SOUTH);

        return sidebar;
    }

    private JButton navButton(int index) {
        JButton button = new JButton(pages.get(index).nav());
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setIconTextGap(12);
        button.setFont(AppTheme.font(14, Font.PLAIN));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        button.putClientProperty("FlatLaf.style", NAV_NORMAL);
        button.setIcon(Icons.of(pages.get(index).icon(), 18, NAV_ICON));
        button.addActionListener(e -> select(index));
        return button;
    }

    private JPanel buildSidebarFooter() {
        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setLayout(new BoxLayout(footer, BoxLayout.Y_AXIS));

        JButton lan = sidebarButton("LAN file sharing", Icons.Kind.SHARE);
        lan.addActionListener(e -> openLanSharing());

        JButton logout = sidebarButton("Log out", Icons.Kind.LOGOUT);
        logout.addActionListener(e -> logout());

        JPanel user = new JPanel(new BorderLayout(12, 0));
        user.setOpaque(false);
        user.setBorder(new EmptyBorder(14, 4, 14, 4));
        user.setAlignmentX(Component.LEFT_ALIGNMENT);

        user.add(new AppTheme.Avatar(
                        AppTheme.initials(session.getFullName()), 40,
                        AppTheme.avatarColor(session.getUserId()), Color.WHITE),
                BorderLayout.WEST);

        String role = session.getRole().name();

        JPanel who = new JPanel();
        who.setOpaque(false);
        who.setLayout(new BoxLayout(who, BoxLayout.Y_AXIS));
        who.add(AppTheme.label(session.getFullName(), 13, Font.BOLD, Color.WHITE));
        who.add(AppTheme.label(
                role.charAt(0) + role.substring(1).toLowerCase(),
                12, Font.PLAIN, new Color(0x9AA6BF)));
        user.add(who, BorderLayout.CENTER);

        footer.add(lan);
        footer.add(Box.createVerticalStrut(8));
        footer.add(logout);
        footer.add(Box.createVerticalStrut(10));
        footer.add(user);

        return footer;
    }

    private JButton sidebarButton(String text, Icons.Kind icon) {
        JButton button = new JButton(text);
        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setIconTextGap(10);
        button.setIcon(Icons.of(icon, 17, NAV_ICON));
        button.setFont(AppTheme.font(13, Font.BOLD));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        button.putClientProperty("FlatLaf.style", SIDEBAR_BUTTON);
        return button;
    }

    // ---------------------------------------------------------
    // Behaviour
    // ---------------------------------------------------------

    private void select(int index) {
        Page page = pages.get(index);

        cards.show(content, page.nav());

        // The overview has its own greeting banner instead of a header.
        header.setVisible(index != 0);
        pageTitle.setText(page.title());
        pageSubtitle.setText(page.subtitle());

        for (int i = 0; i < navButtons.size(); i++) {
            boolean selected = i == index;
            JButton button = navButtons.get(i);

            button.putClientProperty("FlatLaf.style",
                    selected ? NAV_SELECTED : NAV_NORMAL);
            button.setIcon(Icons.of(pages.get(i).icon(), 18,
                    selected ? Color.WHITE : NAV_ICON));
        }

        if (index == 0 && overview != null) {
            overview.refresh();
        }
    }

    private void openLanSharing() {
        if (lanShareWindow == null || !lanShareWindow.isDisplayable()) {
            lanShareWindow = new MainFrame();
            lanShareWindow.setVisible(true);
        } else {
            lanShareWindow.toFront();
        }
    }

    private void logout() {
        if (lanShareWindow != null && lanShareWindow.isDisplayable()) {
            lanShareWindow.dispatchEvent(new WindowEvent(
                    lanShareWindow, WindowEvent.WINDOW_CLOSING));
        }

        Async.run(
                () -> {
                    session.close();
                    return null;
                },
                ignored -> backToLogin(),
                ignored -> backToLogin()
        );
    }

    private void backToLogin() {
        new LoginFrame().setVisible(true);
        dispose();
    }
}