package edu.sustech.xiangqi.view;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.*;
import javax.imageio.ImageIO;

final class InkBurst {
    private static final BufferedImage sheet = load();
    private static final Color GOLD = new Color(255, 193, 56);
    private static final Color INK = new Color(29, 14, 12);

    private static BufferedImage load() {
        try {
            var resource = InkBurst.class.getResource("ink.png");
            Path file = Path.of("src/main/java/edu/sustech/xiangqi/view/ink.png");
            if (!Files.exists(file)) file = Path.of("XiangQi").resolve(file);
            BufferedImage source = resource == null ? ImageIO.read(file.toFile()) : ImageIO.read(resource);
            if (source == null) return null;
            BufferedImage result = new BufferedImage(200, 100, BufferedImage.TYPE_INT_ARGB);
            for (int row = 0; row < 100; row++) {
                for (int col = 0; col < 200; col++) {
                    Color color = new Color(source.getRGB(col, row));
                    int white = Math.min(color.getRed(), Math.min(color.getGreen(), color.getBlue()));
                    int alpha = 255 - white;
                    if (alpha < 20) continue;
                    result.setRGB(col, row, new Color((color.getRed() - white) * 255 / alpha,
                            (color.getGreen() - white) * 255 / alpha,
                            (color.getBlue() - white) * 255 / alpha, alpha).getRGB());
                }
            }
            return result;
        } catch (IOException error) {
            return null;
        }
    }

    static boolean ready() { return sheet != null; }

    static void paint(Graphics2D target, int width, int height, int hitX, int hitY,
                      boolean capture, boolean check, long elapsed, int delay) {
        if ((!capture || elapsed >= 420) && (!check || elapsed < delay || elapsed >= delay + 700)) return;
        Graphics2D layer = (Graphics2D) target.create();
        layer.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        layer.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        if (capture && elapsed < 420) {
            double progress = elapsed / 420.0;
            double force = 1 - Math.pow(1 - progress, 3);
            layer.setComposite(AlphaComposite.SrcOver.derive((float) (1 - progress * progress)));
            layer.setColor(new Color(58, 19, 5, 65));
            layer.fillRect(0, 0, width, height);
            int radius = (int) (32 + 94 * force);
            layer.drawImage(sheet, hitX-radius, hitY-radius, hitX+radius, hitY+radius, 0,0,100,100,null);
            layer.setColor(new Color(255,218,115,155));
            layer.setStroke(new BasicStroke(3));
            int wave = (int) (24 + force * width * .48);
            layer.drawOval(hitX-wave, hitY-wave, wave*2, wave*2);
            for (int index = 0; index < 82; index++) {
                double angle = index * 2.39996;
                double distance = 28 + force * (80 + index * 173 % width);
                double length = 4 + (1 - progress) * (index * 13 % 85);
                double cosine = Math.cos(angle), sine = Math.sin(angle);
                layer.setColor(index % 3 == 0 ? INK : GOLD);
                layer.setStroke(new BasicStroke(1 + index % 4));
                layer.drawLine(hitX + (int)(distance*cosine), hitY + (int)(distance*sine),
                        hitX + (int)((distance+length)*cosine), hitY + (int)((distance+length)*sine));
            }
        }
        if (check && elapsed >= delay && elapsed < delay + 700) {
            double phase = (elapsed-delay)/700.0;
            layer.setComposite(AlphaComposite.SrcOver.derive((float)Math.min(1, (1-phase)*3)));
            layer.setColor(new Color(31, 7, 4, 112));
            layer.fillRect(0, 0, width, height);
            layer.translate(width/2, height/2);
            layer.rotate(-.065);
            int sweep = (int)(width * 1.2 * Math.min(1, phase * 9));
            for (int index = 0; index < 90; index++) {
                int offset = (index-45)*3;
                int start = -width*3/5 + index*71%95;
                layer.setColor(index % 11 == 0 ? GOLD : INK);
                layer.setStroke(new BasicStroke(2 + index%6));
                layer.drawLine(start,offset,start+sweep-index*41%110,offset-index%12);
            }
            double scale = 1 + .65*Math.pow(Math.max(0,1-phase*6),2);
            int size = (int)(Math.min(width*.48,height*.62)*scale);
            layer.scale(size/460.0,size/460.0);
            layer.setColor(new Color(255,224,158));
            for (int index=0; index<55; index++) {
                int offset = (index-27)*4;
                layer.fillRect(-256+index*53%29,offset,480+index*29%40,5);
            }
            layer.drawImage(sheet,-208,-208,208,208,100,0,200,100,null);
        }
        layer.dispose();
    }
}
