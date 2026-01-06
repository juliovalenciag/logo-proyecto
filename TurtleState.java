import java.awt.*;

public class TurtleState {
    public double x = 0;
    public double y = 0;
    public double headingDeg = 0; // 0 = hacia la derecha; + = CCW
    public boolean penDown = true;
    public Color color = Color.WHITE;
    public double penWidth = 2.0;

    public TurtleState copy() {
        TurtleState t = new TurtleState();
        t.x = x; t.y = y; t.headingDeg = headingDeg;
        t.penDown = penDown; t.color = color; t.penWidth = penWidth;
        return t;
    }
}
