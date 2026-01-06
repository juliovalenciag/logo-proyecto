import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class DrawingModel {

    private final List<Segment> segments = new ArrayList<>();

    private Double minX = null, minY = null, maxX = null, maxY = null;

    public synchronized void clear() {
        segments.clear();
        minX = minY = maxX = maxY = null;
    }

    public synchronized void add(Segment s) {
        segments.add(s);
        expandBounds(s.x1(), s.y1());
        expandBounds(s.x2(), s.y2());
    }

    public synchronized List<Segment> snapshot() {
        return Collections.unmodifiableList(new ArrayList<>(segments));
    }

    public synchronized double[] bounds() {
        if (minX == null) return null;
        return new double[]{minX, minY, maxX, maxY};
    }

    private void expandBounds(double x, double y) {
        if (minX == null) {
            minX = maxX = x;
            minY = maxY = y;
            return;
        }
        if (x < minX) minX = x;
        if (x > maxX) maxX = x;
        if (y < minY) minY = y;
        if (y > maxY) maxY = y;
    }
}
