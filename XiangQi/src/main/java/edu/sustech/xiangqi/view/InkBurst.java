package edu.sustech.xiangqi.view;

import java.awt.*;
import java.awt.font.TextLayout;
import java.awt.geom.*;

final class InkBurst {
    static final int IMPACT = 165;
    static final int DURATION = 760;
    private static final Color GOLD = new Color(255, 207, 104);
    private static final Color DARK = new Color(57, 9, 10);

    static void paint(Graphics2D target, int width, int height, boolean check, long ms) {
        if (ms < 0 || ms >= DURATION || width <= 0 || height <= 0) return;
        Graphics2D g = (Graphics2D) target.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        double fade = Math.min(1, (DURATION - ms) / 185.0);
        fade = fade * fade * (3 - 2 * fade);
        double enter = Math.min(1, ms / (double) IMPACT);
        g.setComposite(AlphaComposite.SrcOver.derive((float) fade));
        g.setColor(new Color(27, 7, 6, (int)(65 * enter)));
        g.fillRect(0, 0, width, height);
        g.translate(width / 2.0, height / 2.0);
        double unit = Math.min(width / 1000.0, height / 560.0);
        g.scale(unit, unit);
        double edge = width / (2 * unit) + 12;
        double tip = edge * Math.cos(enter * Math.PI / 2) - 40 * enter + edge * (1 - fade);
        double wave = 32 * Math.sin(ms * .016) * (1 - .75 * enter);
        for (int side : new int[]{1, -1}) {
            Graphics2D wing = (Graphics2D) g.create();
            wing.scale(side, side);
            ribbon(wing, edge, tip, wave, check);
            wing.dispose();
        }
        if (ms >= IMPACT) impact(g, check, ms - IMPACT);
        g.dispose();
    }

    private static void ribbon(Graphics2D g, double edge, double tip, double wave, boolean check) {
        double span = edge - tip;
        double a = tip + span * .35, b = tip + span * .72;
        Path2D silk = new Path2D.Double();
        silk.moveTo(tip, 0);
        silk.lineTo(tip + 38, -60);
        silk.curveTo(a, -90 + wave, b, 12 - wave, edge, -80);
        silk.lineTo(edge, 23);
        silk.curveTo(b, 108 - wave, a, 38 + wave, tip + 38, 60);
        silk.closePath();
        Color bright = check ? new Color(239, 51, 25) : new Color(230, 98, 20);
        g.setPaint(new LinearGradientPaint(0, -88, 0, 82,
                new float[]{0, .22f, .54f, .85f, 1},
                new Color[]{DARK, bright, new Color(115, 12, 15), bright, DARK}));
        g.fill(silk);
        g.setColor(GOLD);
        g.setStroke(new BasicStroke(3));
        g.draw(silk);
        g.setStroke(new BasicStroke(1.4f));
        for (int offset : new int[]{-9, 8, 14}) {
            g.draw(new CubicCurve2D.Double(tip + 38, -60 + offset, a, -90 + wave + offset,
                    b, 12 - wave + offset, edge, -80 + offset));
        }
    }

    private static void impact(Graphics2D g, boolean check, long age) {
        double burst = Math.min(1, age / 350.0);
        if (burst < 1) {
            g.setColor(new Color(255, 224, 143, (int)(240 * (1 - burst))));
            g.setStroke(new BasicStroke(3));
            for (int i = 0; i < 32; i++) {
                double angle = i * 2.4;
                double r = Math.sqrt(burst) * (110 + i % 7 * 22);
                double end = r + 45 * (1 - burst);
                double x = Math.cos(angle) * 1.5, y = Math.sin(angle);
                g.draw(new Line2D.Double(x*r, y*r, x*end, y*end));
            }
        }
        double t = Math.min(1, age / 165.0) - 1;
        double scale = 1 + 4*t*t*t + 3*t*t;
        if (scale <= 0) return;
        g.scale(scale, scale);
        g.rotate(-.07);
        TextLayout text = new TextLayout(check ? "将军！" : "吃！",
                new Font(Font.SERIF, Font.BOLD, 108), g.getFontRenderContext());
        Rectangle2D box = text.getBounds();
        Shape glyph = text.getOutline(AffineTransform.getTranslateInstance(-box.getCenterX(), -box.getCenterY()));
        g.setStroke(new BasicStroke(10, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(DARK);
        g.draw(glyph);
        g.setPaint(new GradientPaint(0, -42, Color.WHITE, 0, 47, GOLD));
        g.fill(glyph);
    }
}
