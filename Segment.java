import java.awt.*;

public class Segment {
    private final double x1, y1, x2, y2;
    private final Color color;
    private final double width;

    public Segment(double x1, double y1, double x2, double y2, Color color, double width) {
        this.x1 = x1; this.y1 = y1; this.x2 = x2; this.y2 = y2;
        this.color = color;
        this.width = width;
    }

    public double x1() { return x1; }
    public double y1() { return y1; }
    public double x2() { return x2; }
    public double y2() { return y2; }
    public Color color() { return color; }
    public double width() { return width; }
}
