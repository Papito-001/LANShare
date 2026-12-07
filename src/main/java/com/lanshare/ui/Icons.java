package com.lanshare.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

public final class Icons {

    public enum Kind {
        DASHBOARD, USERS, BOOK, SHARE, LOGOUT, PLUS, CAP, SEARCH, BAN
    }

    private Icons() { }

    public static Icon of(Kind kind, int size, Color color) {
        return new VectorIcon(kind, size, color);
    }

    private static final class VectorIcon implements Icon {

        private final Kind kind;
        private final int size;
        private final Color color;

        VectorIcon(Kind kind, int size, Color color) {
            this.kind = kind;
            this.size = size;
            this.color = color;
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                    RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                    RenderingHints.VALUE_STROKE_PURE);

            g2.translate(x, y);
            double scale = size / 24.0;
            g2.scale(scale, scale);

            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.9f,
                    BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));

            draw(g2, kind);
            g2.dispose();
        }
    }

    // Every icon is drawn on a 24 x 24 grid.
    private static void draw(Graphics2D g2, Kind kind) {
        switch (kind) {

            case DASHBOARD -> {
                g2.draw(new RoundRectangle2D.Double(3, 3, 7, 7, 2, 2));
                g2.draw(new RoundRectangle2D.Double(14, 3, 7, 7, 2, 2));
                g2.draw(new RoundRectangle2D.Double(3, 14, 7, 7, 2, 2));
                g2.draw(new RoundRectangle2D.Double(14, 14, 7, 7, 2, 2));
            }

            case USERS -> {
                g2.draw(new Ellipse2D.Double(5, 4, 8, 8));

                Path2D.Double body = new Path2D.Double();
                body.moveTo(2, 20);
                body.curveTo(2, 15.5, 5, 14, 9, 14);
                body.curveTo(13, 14, 16, 15.5, 16, 20);
                g2.draw(body);

                Path2D.Double second = new Path2D.Double();
                second.moveTo(15.5, 4.4);
                second.curveTo(18.5, 3.9, 20.6, 5.6, 20.6, 8.2);
                second.curveTo(20.6, 10.2, 19.4, 11.7, 17.8, 12.1);
                g2.draw(second);

                Path2D.Double side = new Path2D.Double();
                side.moveTo(18.3, 14.3);
                side.curveTo(20.6, 14.9, 22, 16.8, 22, 20);
                g2.draw(side);
            }

            case BOOK -> {
                g2.draw(new RoundRectangle2D.Double(5, 3, 14, 18, 3, 3));
                g2.draw(new Line2D.Double(9, 8, 15, 8));
                g2.draw(new Line2D.Double(9, 12, 15, 12));
            }

            case SHARE -> {
                Path2D.Double plane = new Path2D.Double();
                plane.moveTo(3, 11);
                plane.lineTo(21, 3);
                plane.lineTo(14, 21);
                plane.lineTo(11, 13);
                plane.closePath();
                g2.draw(plane);
                g2.draw(new Line2D.Double(11, 13, 21, 3));
            }

            case LOGOUT -> {
                Path2D.Double door = new Path2D.Double();
                door.moveTo(10, 4);
                door.lineTo(5, 4);
                door.lineTo(5, 20);
                door.lineTo(10, 20);
                g2.draw(door);

                g2.draw(new Line2D.Double(9, 12, 20, 12));

                Path2D.Double head = new Path2D.Double();
                head.moveTo(16, 8);
                head.lineTo(20, 12);
                head.lineTo(16, 16);
                g2.draw(head);
            }

            case PLUS -> {
                g2.draw(new Line2D.Double(12, 5, 12, 19));
                g2.draw(new Line2D.Double(5, 12, 19, 12));
            }

            case CAP -> {
                Path2D.Double diamond = new Path2D.Double();
                diamond.moveTo(12, 4);
                diamond.lineTo(22, 9);
                diamond.lineTo(12, 14);
                diamond.lineTo(2, 9);
                diamond.closePath();
                g2.draw(diamond);

                Path2D.Double base = new Path2D.Double();
                base.moveTo(6, 11.5);
                base.lineTo(6, 16);
                base.curveTo(8, 19, 16, 19, 18, 16);
                base.lineTo(18, 11.5);
                g2.draw(base);

                g2.draw(new Line2D.Double(22, 9, 22, 15));
            }

            case SEARCH -> {
                g2.draw(new Ellipse2D.Double(4, 4, 12, 12));
                g2.draw(new Line2D.Double(14.5, 14.5, 20, 20));
            }

            case BAN -> {
                g2.draw(new Ellipse2D.Double(3, 3, 18, 18));
                g2.draw(new Line2D.Double(5.6, 5.6, 18.4, 18.4));
            }
        }
    }
}