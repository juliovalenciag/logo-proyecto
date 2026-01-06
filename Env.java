import java.util.*;

public class Env {

    // Stack de scopes para variables
    private final Deque<Map<String, Double>> vars = new ArrayDeque<>();

    // Procedimientos globales
    private final Map<String, Ast.ProcDef> procs = new HashMap<>();

    public Env() {
        vars.push(new HashMap<>());
    }

    public void defineProc(String name, Ast.ProcDef def) {
        procs.put(name.toUpperCase(), def);
    }

    public Ast.ProcDef getProc(String name) {
        return procs.get(name.toUpperCase());
    }

    public void pushScope() {
        vars.push(new HashMap<>());
    }

    public void popScope() {
        if (vars.size() <= 1) return;
        vars.pop();
    }

    public void setVar(String name, double value) {
        vars.peek().put(name.toUpperCase(), value);
    }

    public double getVar(String name) {
        String k = name.toUpperCase();
        for (Map<String, Double> scope : vars) {
            if (scope.containsKey(k)) return scope.get(k);
        }
        throw new RuntimeException("Variable no definida: :" + name);
    }
}
