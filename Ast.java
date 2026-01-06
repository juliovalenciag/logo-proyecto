import java.util.ArrayList;
import java.util.List;

public class Ast {

    public static class Program {
        public final List<Stmt> statements;
        public Program(List<Stmt> statements) { this.statements = statements; }
    }

    // ===== Statements =====
    public interface Stmt {}

    public static class Forward implements Stmt { public final Expr dist; public Forward(Expr dist){ this.dist=dist; } }
    public static class Back implements Stmt { public final Expr dist; public Back(Expr dist){ this.dist=dist; } }
    public static class Right implements Stmt { public final Expr deg; public Right(Expr deg){ this.deg=deg; } }
    public static class Left implements Stmt { public final Expr deg; public Left(Expr deg){ this.deg=deg; } }

    public static class PenUp implements Stmt {}
    public static class PenDown implements Stmt {}
    public static class Home implements Stmt {}
    public static class Clear implements Stmt {}

    public static class SetXY implements Stmt { public final Expr x,y; public SetXY(Expr x, Expr y){ this.x=x; this.y=y; } }
    public static class MoveTo implements Stmt { public final Expr x,y; public MoveTo(Expr x, Expr y){ this.x=x; this.y=y; } }
    public static class LineTo implements Stmt { public final Expr x,y; public LineTo(Expr x, Expr y){ this.x=x; this.y=y; } }

    public static class PenColor implements Stmt { public final Expr r,g,b; public PenColor(Expr r, Expr g, Expr b){ this.r=r; this.g=g; this.b=b; } }
    public static class PenWidth implements Stmt { public final Expr w; public PenWidth(Expr w){ this.w=w; } }

    public static class Repeat implements Stmt { public final Expr times; public final List<Stmt> block; public Repeat(Expr times, List<Stmt> block){ this.times=times; this.block=block; } }

    public static class If implements Stmt {
        public final Cond cond;
        public final List<Stmt> thenBlock;
        public final List<Stmt> elseBlock; // puede ser null
        public If(Cond cond, List<Stmt> thenBlock, List<Stmt> elseBlock){
            this.cond=cond; this.thenBlock=thenBlock; this.elseBlock=elseBlock;
        }
    }

    public static class ProcDef implements Stmt {
        public final String name;
        public final List<String> params;
        public final List<Stmt> body;
        public ProcDef(String name, List<String> params, List<Stmt> body){
            this.name=name; this.params=params; this.body=body;
        }
    }

    public static class Call implements Stmt {
        public final String name;
        public final List<Expr> args;
        public Call(String name, List<Expr> args){ this.name=name; this.args=args; }
    }

    public static class Make implements Stmt {
        public final String name;
        public final Expr value;
        public Make(String name, Expr value){ this.name=name; this.value=value; }
    }

    public static class Push implements Stmt {}
    public static class Pop implements Stmt {}

    // ===== Expressions =====
    public interface Expr { double eval(Env env); }

    public static class Num implements Expr { public final double v; public Num(double v){this.v=v;} public double eval(Env env){ return v; } }

    public static class Var implements Expr { public final String name; public Var(String name){this.name=name;} public double eval(Env env){ return env.getVar(name); } }

    public static class Bin implements Expr {
        public final String op;
        public final Expr a,b;
        public Bin(String op, Expr a, Expr b){ this.op=op; this.a=a; this.b=b; }
        public double eval(Env env){
            double x=a.eval(env), y=b.eval(env);
            return switch(op){
                case "+" -> x+y;
                case "-" -> x-y;
                case "*" -> x*y;
                case "/" -> x/y;
                default -> throw new RuntimeException("Operador no soportado: " + op);
            };
        }
    }

    public static class Neg implements Expr {
        public final Expr e;
        public Neg(Expr e){ this.e=e; }
        public double eval(Env env){ return -e.eval(env); }
    }

    public static class Func implements Expr {
        public final String name;
        public final List<Expr> args;
        public Func(String name, List<Expr> args){ this.name=name.toUpperCase(); this.args=args; }
        public double eval(Env env){
            return switch(name){
                case "SIN" -> Math.sin(Math.toRadians(args.get(0).eval(env)));
                case "COS" -> Math.cos(Math.toRadians(args.get(0).eval(env)));
                case "TAN" -> Math.tan(Math.toRadians(args.get(0).eval(env)));
                case "ABS" -> Math.abs(args.get(0).eval(env));
                case "SQRT" -> Math.sqrt(args.get(0).eval(env));
                case "PI" -> Math.PI;
                case "RAND" -> {
                    if (args.isEmpty()) yield Math.random();
                    double m = args.get(0).eval(env);
                    yield Math.random() * m;
                }
                default -> throw new RuntimeException("Función no soportada: " + name);
            };
        }
    }

    // ===== Condition =====
    public static class Cond {
        public final Expr a,b;
        public final String op; // = < > <= >= <>
        public Cond(Expr a, String op, Expr b){ this.a=a; this.op=op; this.b=b; }
        public boolean eval(Env env){
            double x=a.eval(env), y=b.eval(env);
            return switch(op){
                case "=" -> x==y;
                case "<" -> x<y;
                case ">" -> x>y;
                case "<=" -> x<=y;
                case ">=" -> x>=y;
                case "<>" -> x!=y;
                default -> throw new RuntimeException("Comparación no soportada: " + op);
            };
        }
    }

    // Utils
    public static List<Stmt> copyStmts(List<Stmt> src) { return new ArrayList<>(src); }
}
