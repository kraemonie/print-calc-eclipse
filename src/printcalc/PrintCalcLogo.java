package printcalc;

import java.awt.*;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import javax.swing.Icon;

/** PrintCalc's folded-page mark, drawn at any size without loading external assets. */
public final class PrintCalcLogo implements Icon {
    private final int size;

    public PrintCalcLogo(int size) {
        if (size < 1) throw new IllegalArgumentException("Logo size must be positive");
        this.size = size;
    }

    public int getIconWidth() { return size; }
    public int getIconHeight() { return size; }

    public void paintIcon(Component component, Graphics graphics, int x, int y) {
        Graphics2D g = (Graphics2D) graphics.create();
        g.translate(x, y);
        g.scale(size / 64.0, size / 64.0);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(37, 99, 235));
        g.fillRoundRect(0, 0, 64, 64, 16, 16);

        Path2D page = new Path2D.Double();
        page.moveTo(21, 11);
        page.lineTo(37, 11);
        page.lineTo(47, 21);
        page.lineTo(47, 49);
        page.quadTo(47, 53, 43, 53);
        page.lineTo(21, 53);
        page.quadTo(17, 53, 17, 49);
        page.lineTo(17, 15);
        page.quadTo(17, 11, 21, 11);
        g.setColor(Color.WHITE);
        g.fill(page);

        Path2D fold = new Path2D.Double();
        fold.moveTo(37, 11);
        fold.lineTo(47, 21);
        fold.lineTo(40, 21);
        fold.quadTo(37, 21, 37, 18);
        fold.closePath();
        g.setColor(new Color(182, 215, 255));
        g.fill(fold);
        g.setColor(new Color(37, 99, 235));
        g.fillRoundRect(23, 27, 18, 3, 3, 3);
        g.fillRoundRect(23, 33, 12, 3, 3, 3);
        for (int dx : new int[] {23, 33}) {
            for (int dy : new int[] {40, 46}) g.fillRoundRect(dx, dy, 7, 4, 2, 2);
        }
        g.dispose();
    }

    public static BufferedImage image(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        new PrintCalcLogo(size).paintIcon(null, g, 0, 0);
        g.dispose();
        return image;
    }
}
