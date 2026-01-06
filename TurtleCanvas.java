import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Line2D;
import java.util.List;

public class TurtleCanvas extends JPanel {

    private DrawingModel model;

    // View transform
    private double zoom = 1.0;
    private double panX = 0.0;
    private double panY = 0.0;

    private Point lastDrag;

    public TurtleCanvas() {
        setBackground(new Color(18, 18, 20));
        setOpaque(true);

        // Mouse drag to pan
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                lastDrag = e.getPoint();
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                lastDrag = null;
            }
        });

        addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (lastDrag != null) {
                    int dx = e.getX() - lastDrag.x;
                    int dy = e.getY() - lastDrag.y;
                    panX += dx;
                    panY += dy;
                    lastDrag = e.getPoint();
                    repaint();
                }
            }
        });

        // Wheel zoom
        addMouseWheelListener(e -> {
            double factor = Math.pow(1.12, -e.getPreciseWheelRotation());
            zoom *= factor;
            zoom = clamp(zoom, 0.08, 10.0);
            repaint();
        });
    }

    public void setModel(DrawingModel model) {
        this.model = model;
    }

    public void fitToContent() {
        if (model == null)
            return;
        var bounds = model.bounds();
        if (bounds == null)
            return;

        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0)
            return;

        double pad = 40;
        double bw = bounds[2] - bounds[0];
        double bh = bounds[3] - bounds[1];
        if (bw < 1e-9 || bh < 1e-9)
            return;

        double zx = (w - pad) / bw;
        double zy = (h - pad) / bh;
        zoom = clamp(Math.min(zx, zy), 0.08, 10.0);

        // Center bounds
        double cx = (bounds[0] + bounds[2]) / 2.0;
        double cy = (bounds[1] + bounds[3]) / 2.0;

        panX = w / 2.0 - cx * zoom;
        panY = h / 2.0 + cy * zoom; // note: y inverted in screen mapping
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        if (model == null)
            return;

        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            drawGrid(g2);
            drawAxes(g2);

            List<Segment> segs = model.snapshot();
            for (Segment s : segs) {
                g2.setColor(s.color());
                g2.setStroke(new BasicStroke((float) Math.max(1.0, s.width() * zoom), BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));

                double x1 = worldToScreenX(s.x1());
                double y1 = worldToScreenY(s.y1());
                double x2 = worldToScreenX(s.x2());
                double y2 = worldToScreenY(s.y2());

                g2.draw(new Line2D.Double(x1, y1, x2, y2));
            }

        } finally {
            g2.dispose();
        }
    }

    private void drawAxes(Graphics2D g2) {
        g2.setColor(new Color(255, 255, 255, 40));
        g2.setStroke(new BasicStroke(1f));

        double x0 = worldToScreenX(0);
        double y0 = worldToScreenY(0);

        g2.draw(new Line2D.Double(0, y0, getWidth(), y0));
        g2.draw(new Line2D.Double(x0, 0, x0, getHeight()));
    }

    private void drawGrid(Graphics2D g2) {
        g2.setColor(new Color(255, 255, 255, 18));
        g2.setStroke(new BasicStroke(1f));

        double step = 50 * zoom;
        if (step < 18)
            return;

        for (double x = panX % step; x < getWidth(); x += step) {
            g2.draw(new Line2D.Double(x, 0, x, getHeight()));
        }
        for (double y = panY % step; y < getHeight(); y += step) {
            g2.draw(new Line2D.Double(0, y, getWidth(), y));
        }
    }

    private double worldToScreenX(double x) {
        return x * zoom + panX;
    }

    private double worldToScreenY(double y) {
        // world y up; screen y down
        return -y * zoom + panY;
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
