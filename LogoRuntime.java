import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class LogoRuntime {

    private final DrawingModel model;
    private final ExecGuard guard;

    private final Env env = new Env();
    private final TurtleState turtle = new TurtleState();

    private final Deque<TurtleState> turtleStack = new ArrayDeque<>();

    public LogoRuntime(DrawingModel model, ExecGuard guard) {
        this.model = model;
        this.guard = guard;

        // Variables y defaults útiles
        env.setVar("TRUE", 1);
        env.setVar("FALSE", 0);
    }

    public void execute(Ast.Program program) {
        // 1) Primer pasada: registrar procedimientos (TO ...)
        for (Ast.Stmt s : program.statements) {
            if (s instanceof Ast.ProcDef pd) {
                env.defineProc(pd.name, pd);
            }
        }

        // 2) Ejecutar todo lo que no sea definición
        for (Ast.Stmt s : program.statements) {
            if (!(s instanceof Ast.ProcDef)) {
                execStmt(s);
            }
        }
    }

    private void execBlock(List<Ast.Stmt> block) {
        for (Ast.Stmt s : block) execStmt(s);
    }

    private void execStmt(Ast.Stmt s) {
        guard.step();

        if (s instanceof Ast.Forward st) {
            forward(st.dist.eval(env));
        } else if (s instanceof Ast.Back st) {
            forward(-st.dist.eval(env));
        } else if (s instanceof Ast.Right st) {
            turtle.headingDeg -= st.deg.eval(env);
        } else if (s instanceof Ast.Left st) {
            turtle.headingDeg += st.deg.eval(env);
        } else if (s instanceof Ast.PenUp) {
            turtle.penDown = false;
        } else if (s instanceof Ast.PenDown) {
            turtle.penDown = true;
        } else if (s instanceof Ast.Home) {
            moveTo(0, 0, false);
            turtle.headingDeg = 0;
        } else if (s instanceof Ast.Clear) {
            model.clear();
        } else if (s instanceof Ast.SetXY st) {
            moveTo(st.x.eval(env), st.y.eval(env), false);
        } else if (s instanceof Ast.MoveTo st) {
            moveTo(st.x.eval(env), st.y.eval(env), false);
        } else if (s instanceof Ast.LineTo st) {
            moveTo(st.x.eval(env), st.y.eval(env), true);
        } else if (s instanceof Ast.PenColor st) {
            int r = clamp255(st.r.eval(env));
            int g = clamp255(st.g.eval(env));
            int b = clamp255(st.b.eval(env));
            turtle.color = new Color(r, g, b);
        } else if (s instanceof Ast.PenWidth st) {
            turtle.penWidth = Math.max(1.0, st.w.eval(env));
        } else if (s instanceof Ast.Repeat st) {
            int n = (int)Math.floor(st.times.eval(env));
            if (n < 0) n = 0;
            for (int i=0; i<n; i++) {
                execBlock(st.block);
            }
        } else if (s instanceof Ast.If st) {
            if (st.cond.eval(env)) execBlock(st.thenBlock);
            else if (st.elseBlock != null) execBlock(st.elseBlock);
        } else if (s instanceof Ast.Make st) {
            env.setVar(st.name, st.value.eval(env));
        } else if (s instanceof Ast.Push) {
            turtleStack.push(turtle.copy());
        } else if (s instanceof Ast.Pop) {
            if (turtleStack.isEmpty()) throw new RuntimeException("POP sin PUSH.");
            TurtleState prev = turtleStack.pop();
            turtle.x = prev.x;
            turtle.y = prev.y;
            turtle.headingDeg = prev.headingDeg;
            turtle.penDown = prev.penDown;
            turtle.color = prev.color;
            turtle.penWidth = prev.penWidth;
        } else if (s instanceof Ast.Call st) {
            callProc(st.name, st.args);
        } else if (s instanceof Ast.ProcDef) {
            // ya registrada
        } else {
            throw new RuntimeException("Stmt no soportado: " + s.getClass().getSimpleName());
        }
    }

    private void callProc(String name, List<Ast.Expr> args) {
        Ast.ProcDef proc = env.getProc(name);
        if (proc == null) throw new RuntimeException("Procedimiento no definido: " + name);

        if (args.size() != proc.params.size()) {
            throw new RuntimeException("Call " + name + ": args=" + args.size() + " pero params=" + proc.params.size());
        }

        guard.enterCall();
        env.pushScope();
        try {
            for (int i=0; i<proc.params.size(); i++) {
                String p = proc.params.get(i);
                double v = args.get(i).eval(env);
                env.setVar(p, v);
            }
            execBlock(proc.body);
        } finally {
            env.popScope();
            guard.exitCall();
        }
    }

    private void forward(double dist) {
        double rad = Math.toRadians(turtle.headingDeg);
        double nx = turtle.x + dist * Math.cos(rad);
        double ny = turtle.y + dist * Math.sin(rad);
        moveTo(nx, ny, true);
    }

    private void moveTo(double nx, double ny, boolean drawIfPen) {
        if (turtle.penDown && drawIfPen) {
            model.add(new Segment(turtle.x, turtle.y, nx, ny, turtle.color, turtle.penWidth));
        }
        turtle.x = nx;
        turtle.y = ny;
    }

    private static int clamp255(double v) {
        int x = (int)Math.round(v);
        if (x < 0) x = 0;
        if (x > 255) x = 255;
        return x;
    }
}
