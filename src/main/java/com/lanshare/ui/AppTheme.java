package com.lanshare.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.FlatLightLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.Map;

public final class AppTheme {

    public static final Color PRIMARY = new Color(0x3B5BDB);
    public static final Color PURPLE = new Color(0x7048E8);
    public static final Color TEAL = new Color(0x0C8599);
    public static final Color SIDEBAR = new Color(0x111A2E);
    public static final Color BACKGROUND = new Color(0xF4F6FB);
    public static final Color SURFACE = Color.WHITE;
    public static final Color STRIPE = new Color(0xF8FAFD);
    public static final Color SELECTION = new Color(0xE6ECFF);
    public static final Color BORDER = new Color(0xE3E8F0);
    public static final Color TEXT = new Color(0x1B2437);
    public static final Color MUTED = new Color(0x6B778C);
    public static final Color SUCCESS = new Color(0x1E8E5A);
    public static final Color SUCCESS_BG = new Color(0xDFF5EA);
    public static final Color DANGER = new Color(0xD64545);
    public static final Color DANGER_BG = new Color(0xFCE8E8);

    private static final Color[] AVATAR_COLORS = {
            new Color(0x3B5BDB), new Color(0x7048E8), new Color(0x0C8599),
            new Color(0xE8590C), new Color(0x2F9E44), new Color(0xD6336C)
    };

    private static final String PRIMARY_STYLE =
            "arc: 12; borderWidth: 0; focusWidth: 0; "
                    + "background: #3B5BDB; foreground: #FFFFFF; "
                    + "hoverBackground: #3050C4; pressedBackground: #2740A0; "
                    + "margin: 9,18,9,18";

    private static final String SECONDARY_STYLE =
            "arc: 12; borderWidth: 1; focusWidth: 0; "
                    + "background: #FFFFFF; foreground: #1B2437; "
                    + "borderColor: #D5DBE7; hoverBorderColor: #B8C2D6; "
                    + "hoverBackground: #F1F4FA; pressedBackground: #E6EBF5; "
                    + "margin: 8,16,8,16";

    private static final String DANGER_STYLE =
            "arc: 12; borderWidth: 1; focusWidth: 0; "
                    + "background: #FFFFFF; foreground: #D64545; "
                    + "borderColor: #F0C6C6; hoverBorderColor: #E4A3A3; "
                    + "hoverBackground: #FDF1F1; pressedBackground: #FBE3E3; "
                    + "margin: 8,16,8,16";

    private AppTheme() { }

    public static void install() {
        FlatInterFont.install();
        FlatLaf.setPreferredFontFamily(FlatInterFont.FAMILY);
        FlatLaf.setPreferredLightFontFamily(FlatInterFont.FAMILY_LIGHT);
        FlatLaf.setPreferredSemiboldFontFamily(FlatInterFont.FAMILY_SEMIBOLD);

        FlatLaf.setGlobalExtraDefaults(Map.of("@accentColor", "#3B5BDB"));
        FlatLightLaf.setup();

        UIManager.put("TextArea.font", UIManager.getFont("defaultFont"));
        UIManager.put("Component.arc", 12);
        UIManager.put("Button.arc", 12);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.thumbInsets", new Insets(2, 2, 2, 2));
        UIManager.put("ScrollBar.width", 12);
    }

    // ---------------------------------------------------------
    // Text and helpers
    // ---------------------------------------------------------

    public static Font font(float size, int style) {
        return UIManager.getFont("Label.font").deriveFont(style, size);
    }

    public static JLabel label(String text, float size, int style, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font(size, style));
        label.setForeground(color);
        return label;
    }

    public static String initials(String name) {
        if (name == null || name.isBlank()) {
            return "?";
        }

        String[] parts = name.trim().split("\\s+");
        String first = parts[0].substring(0, 1);
        String last = parts.length > 1
                ? parts[parts.length - 1].substring(0, 1) : "";

        return (first + last).toUpperCase();
    }

    public static Color avatarColor(String key) {
        return AVATAR_COLORS[Math.floorMod(
                key == null ? 0 : key.hashCode(), AVATAR_COLORS.length)];
    }

    // ---------------------------------------------------------
    // Buttons
    // ---------------------------------------------------------

    private static JButton styledButton(String text, String style) {
        JButton button = new JButton(text);
        button.setFont(font(13, Font.BOLD));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty("FlatLaf.style", style);
        return button;
    }

    public static JButton primaryButton(String text) {
        return styledButton(text, PRIMARY_STYLE);
    }

    public static JButton secondaryButton(String text) {
        return styledButton(text, SECONDARY_STYLE);
    }

    public static JButton dangerButton(String text) {
        return styledButton(text, DANGER_STYLE);
    }

    public static JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setFont(font(12, Font.BOLD));
        button.setForeground(PRIMARY);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        button.putClientProperty("JButton.buttonType", "borderless");
        return button;
    }

    // ---------------------------------------------------------
    // Inputs
    // ---------------------------------------------------------

    public static JTextField textField(String placeholder) {
        JTextField field = new JTextField();
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.setFont(font(14, Font.PLAIN));
        field.setMargin(new Insets(0, 10, 0, 10));
        field.setPreferredSize(new Dimension(260, 42));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return field;
    }

    public static JPasswordField passwordField(String placeholder) {
        JPasswordField field = new JPasswordField();
        field.putClientProperty("JTextField.placeholderText", placeholder);
        field.putClientProperty("JPasswordField.showRevealButton", true);
        field.setFont(font(14, Font.PLAIN));
        field.setMargin(new Insets(0, 10, 0, 10));
        field.setPreferredSize(new Dimension(260, 42));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        return field;
    }

    public static JPanel labelled(String text, JComponent field) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));

        JLabel label = label(text, 12, Font.BOLD, TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setAlignmentX(Component.LEFT_ALIGNMENT);

        panel.add(label);
        panel.add(Box.createVerticalStrut(6));
        panel.add(field);

        return panel;
    }

    public static void onChange(JTextField field, Runnable action) {
        field.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                action.run();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                action.run();
            }
        });
    }

    // ---------------------------------------------------------
    // Components
    // ---------------------------------------------------------

    public static JPanel emptyState(String title, String message) {
        RoundedPanel card = new RoundedPanel(
                new GridBagLayout(), 16, SURFACE, BORDER);

        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));

        JLabel heading = label(title, 20, Font.BOLD, TEXT);
        heading.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel body = label(
                "<html><div style='text-align:center;width:360px'>"
                        + message + "</div></html>",
                13, Font.PLAIN, MUTED);
        body.setAlignmentX(Component.CENTER_ALIGNMENT);

        box.add(heading);
        box.add(Box.createVerticalStrut(8));
        box.add(body);

        card.add(box);

        return card;
    }

    // A white rounded card with a soft shadow.
    public static class RoundedPanel extends JPanel {

        private final int arc;
        private final Color fill;
        private final Color stroke;
        private final boolean shadow;

        public RoundedPanel(LayoutManager layout, int arc,
                            Color fill, Color stroke) {
            this(layout, arc, fill, stroke, true);
        }

        public RoundedPanel(LayoutManager layout, int arc,
                            Color fill, Color stroke, boolean shadow) {
            super(layout);
            this.arc = arc;
            this.fill = fill;
            this.stroke = stroke;
            this.shadow = shadow;
            setOpaque(false);
        }

        // Leave room for the shadow so children don't overlap it.
        @Override
        public Insets getInsets() {
            Insets base = super.getInsets();

            if (!shadow) {
                return base;
            }

            return new Insets(base.top + 3, base.left + 4,
                    base.bottom + 5, base.right + 4);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int x = shadow ? 4 : 0;
            int y = shadow ? 3 : 0;
            int w = shadow ? getWidth() - 8 : getWidth() - 1;
            int h = shadow ? getHeight() - 8 : getHeight() - 1;

            if (shadow) {
                for (int i = 3; i >= 1; i--) {
                    g2.setColor(new Color(16, 28, 64, 9));
                    g2.fillRoundRect(x - i, y - i + 2, w + 2 * i, h + 2 * i,
                            arc + 2 * i, arc + 2 * i);
                }
            }

            g2.setColor(fill);
            g2.fillRoundRect(x, y, w, h, arc, arc);

            if (stroke != null) {
                g2.setColor(stroke);
                g2.drawRoundRect(x, y, w, h, arc, arc);
            }

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Rounded square holding an icon on a tinted background.
    public static final class IconChip extends JComponent {

        private final Icon icon;
        private final Color tint;

        public IconChip(Icon icon, Color tint, int size) {
            this.icon = icon;
            this.tint = tint;

            Dimension dimension = new Dimension(size, size);
            setPreferredSize(dimension);
            setMinimumSize(dimension);
            setMaximumSize(dimension);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(new Color(tint.getRed(), tint.getGreen(),
                    tint.getBlue(), 32));
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 14, 14);

            icon.paintIcon(this, g2,
                    (getWidth() - icon.getIconWidth()) / 2,
                    (getHeight() - icon.getIconHeight()) / 2);

            g2.dispose();
        }
    }

    public static final class StatCard extends RoundedPanel {

        private final JLabel value = label("0", 30, Font.BOLD, TEXT);

        public StatCard(String title, String caption,
                        Color accent, Icons.Kind icon) {

            super(new BorderLayout(14, 0), 16, SURFACE, BORDER);
            setBorder(new EmptyBorder(16, 16, 16, 16));

            value.setForeground(accent);

            JPanel chipHolder = new JPanel(new BorderLayout());
            chipHolder.setOpaque(false);
            chipHolder.add(new IconChip(Icons.of(icon, 22, accent), accent, 46),
                    BorderLayout.NORTH);

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(label(title, 11, Font.BOLD, MUTED));
            text.add(value);
            text.add(label(caption, 12, Font.PLAIN, MUTED));

            add(chipHolder, BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
        }

        public void setValue(String text) {
            value.setText(text);
        }
    }

    // Gradient greeting banner.
    public static final class HeroBanner extends JPanel {

        public HeroBanner(String eyebrow, String title, String subtitle) {
            setOpaque(false);
            setLayout(new BorderLayout());
            setBorder(new EmptyBorder(26, 32, 26, 32));

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));

            text.add(label(eyebrow.toUpperCase(), 11, Font.BOLD,
                    new Color(255, 255, 255, 175)));
            text.add(Box.createVerticalStrut(8));
            text.add(label(title, 28, Font.BOLD, Color.WHITE));
            text.add(Box.createVerticalStrut(6));
            text.add(label(subtitle, 14, Font.PLAIN,
                    new Color(255, 255, 255, 220)));

            add(text, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            int w = getWidth();
            int h = getHeight();

            g2.setPaint(new GradientPaint(0, 0, new Color(0x3B5BDB),
                    w, h, new Color(0x7048E8)));
            g2.fill(new RoundRectangle2D.Double(0, 0, w, h, 24, 24));

            g2.clip(new RoundRectangle2D.Double(0, 0, w, h, 24, 24));
            g2.setColor(new Color(255, 255, 255, 26));
            g2.fill(new Ellipse2D.Double(w - 230, -90, 330, 330));
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fill(new Ellipse2D.Double(w - 400, h - 100, 220, 220));

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // Clickable tile that highlights on hover.
    public static final class ActionTile extends JPanel {

        private boolean hover;

        public ActionTile(Icons.Kind icon, String title, String description,
                          Color accent, Runnable action) {

            super(new BorderLayout(14, 0));
            setOpaque(false);
            setBorder(new EmptyBorder(14, 16, 14, 16));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JPanel chipHolder = new JPanel(new GridBagLayout());
            chipHolder.setOpaque(false);
            chipHolder.add(new IconChip(Icons.of(icon, 20, accent), accent, 44));

            JPanel text = new JPanel();
            text.setOpaque(false);
            text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
            text.add(label(title, 14, Font.BOLD, TEXT));
            text.add(Box.createVerticalStrut(2));
            text.add(label(description, 12, Font.PLAIN, MUTED));

            JPanel textHolder = new JPanel(new GridBagLayout());
            textHolder.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.anchor = GridBagConstraints.WEST;
            c.weightx = 1;
            textHolder.add(text, c);

            add(chipHolder, BorderLayout.WEST);
            add(textHolder, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hover = false;
                    repaint();
                }

                @Override
                public void mouseReleased(MouseEvent e) {
                    if (contains(e.getPoint())) {
                        action.run();
                    }
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(hover ? new Color(0xF3F6FF) : SURFACE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(hover ? new Color(0xBFCBFF) : BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static final class Pill extends JLabel {

        private Color fill = BORDER;

        public Pill() {
            setFont(font(12, Font.BOLD));
            setHorizontalAlignment(SwingConstants.CENTER);
            setBorder(new EmptyBorder(4, 12, 4, 12));
            setOpaque(false);
        }

        public void setPill(String text, Color foreground, Color background) {
            setText(text);
            setForeground(foreground);
            this.fill = background;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(),
                    getHeight(), getHeight());
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static final class Avatar extends JComponent {

        private String text;
        private Color fill;
        private final Color textColor;

        public Avatar(String text, int size, Color fill, Color textColor) {
            this.text = text;
            this.fill = fill;
            this.textColor = textColor;

            Dimension dimension = new Dimension(size, size);
            setPreferredSize(dimension);
            setMinimumSize(dimension);
            setMaximumSize(dimension);
            setFont(font(size * 0.38f, Font.BOLD));
        }

        public void setIdentity(String text, Color fill) {
            this.text = text;
            this.fill = fill;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            g2.setColor(fill);
            g2.fillOval(0, 0, getWidth(), getHeight());

            g2.setColor(textColor);
            g2.setFont(getFont());
            FontMetrics metrics = g2.getFontMetrics();
            int x = (getWidth() - metrics.stringWidth(text)) / 2;
            int y = (getHeight() - metrics.getHeight()) / 2
                    + metrics.getAscent();
            g2.drawString(text, x, y);

            g2.dispose();
        }
    }
}