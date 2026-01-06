public class ExecGuard {
    private final long maxSteps;
    private final int maxCallDepth;
    private final long timeoutMs;

    private long steps = 0;
    private final long startMs = System.currentTimeMillis();

    private int callDepth = 0;

    public ExecGuard(long maxSteps, int maxCallDepth, long timeoutMs) {
        this.maxSteps = maxSteps;
        this.maxCallDepth = maxCallDepth;
        this.timeoutMs = timeoutMs;
    }

    public void step() {
        steps++;
        if (Thread.currentThread().isInterrupted()) {
            throw new RuntimeException("Ejecución cancelada (Stop).");
        }
        if (steps > maxSteps) {
            throw new RuntimeException("Se excedió maxSteps=" + maxSteps + " (posible loop/recursión infinita).");
        }
        long now = System.currentTimeMillis();
        if (now - startMs > timeoutMs) {
            throw new RuntimeException("Timeout (" + timeoutMs + "ms). Programa demasiado pesado.");
        }
    }

    public void enterCall() {
        callDepth++;
        if (callDepth > maxCallDepth) {
            throw new RuntimeException("Se excedió maxCallDepth=" + maxCallDepth + " (recursión demasiado profunda).");
        }
    }

    public void exitCall() {
        callDepth--;
        if (callDepth < 0) callDepth = 0;
    }
}
