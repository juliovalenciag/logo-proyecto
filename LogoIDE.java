import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyEvent;

public class LogoIDE extends JFrame {

    private final JTextArea editor = new JTextArea();
    private final JTextArea console = new JTextArea();
    private final TurtleCanvas canvas = new TurtleCanvas();
    private final DrawingModel model = new DrawingModel();

    private final DefaultListModel<Template> templatesModel = new DefaultListModel<>();
    private final JList<Template> templatesList = new JList<>(templatesModel);
    private final JTextField templateSearch = new JTextField();

    private final JLabel statusLeft = new JLabel("Listo");
    private final JLabel statusRight = new JLabel(" ");

    private SwingWorker<Void, Void> worker;
    private final Timer debounceTimer;

    private final JCheckBox liveChk = new JCheckBox("Live", true);

    public LogoIDE() {
        super("Mini-LOGO PRO — IDE (byaccj) | Turtle + Recursión + Templates");
        setupLookAndFeel();

        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setSize(1320, 780);
        setLocationRelativeTo(null);

        canvas.setModel(model);

        // ==== Editor ====
        editor.setFont(new Font("Consolas", Font.PLAIN, 14));
        editor.setBackground(new Color(14, 14, 16));
        editor.setForeground(new Color(235, 235, 235));
        editor.setCaretColor(new Color(235, 235, 235));
        editor.setTabSize(2);

        // ==== Console ====
        console.setEditable(false);
        console.setFont(new Font("Consolas", Font.PLAIN, 13));
        console.setBackground(new Color(12, 12, 14));
        console.setForeground(new Color(220, 220, 220));
        console.setCaretColor(new Color(220, 220, 220));

        // ==== Templates ====
        templatesList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        templatesList.setBackground(new Color(16, 16, 18));
        templatesList.setForeground(new Color(235, 235, 235));
        templatesList.setSelectionBackground(new Color(60, 90, 160));
        templatesList.setSelectionForeground(Color.WHITE);

        loadTemplates();
        applyTemplateFilter("");

        templatesList.addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                Template t = templatesList.getSelectedValue();
                if (t != null) {
                    editor.setText(t.code());
                    runProgram(false);
                }
            }
        });

        templateSearch.setBackground(new Color(18, 18, 20));
        templateSearch.setForeground(new Color(235, 235, 235));
        templateSearch.setCaretColor(new Color(235, 235, 235));
        templateSearch.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255, 255, 255, 20)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        templateSearch.getDocument().addDocumentListener(new DocumentListener() {
            private void update() { applyTemplateFilter(templateSearch.getText()); }
            @Override public void insertUpdate(DocumentEvent e) { update(); }
            @Override public void removeUpdate(DocumentEvent e) { update(); }
            @Override public void changedUpdate(DocumentEvent e) { update(); }
        });

        // ==== Toolbar ====
        JToolBar toolbar = new JToolBar();
        toolbar.setFloatable(false);
        toolbar.setBackground(new Color(18, 18, 20));
        toolbar.setBorder(BorderFactory.createMatteBorder(0,0,1,0,new Color(255,255,255,18)));

        JButton runBtn = toolButton("▶ Run", "Ctrl+Enter", this::runExplicit);
        JButton stopBtn = toolButton("■ Stop", "Esc", this::stopProgram);
        JButton clearBtn = toolButton("🧹 Clear", "", () -> {
            stopProgram();
            model.clear();
            canvas.repaint();
            log("Canvas cleared.");
            updateStatus();
        });
        JButton fitBtn = toolButton("⤢ Fit", "", () -> {
            canvas.fitToContent();
            canvas.repaint();
            updateStatus();
        });

        liveChk.setForeground(new Color(235, 235, 235));
        liveChk.setBackground(new Color(18, 18, 20));

        toolbar.add(runBtn);
        toolbar.add(stopBtn);
        toolbar.add(clearBtn);
        toolbar.add(fitBtn);
        toolbar.addSeparator(new Dimension(12, 0));
        toolbar.add(liveChk);

        // ==== Split layout ====
        JScrollPane editorScroll = new JScrollPane(editor);
        editorScroll.setBorder(BorderFactory.createLineBorder(new Color(255,255,255,18)));
        editorScroll.setRowHeaderView(new LineNumberView(editor));

        JScrollPane consoleScroll = new JScrollPane(console);
        consoleScroll.setBorder(BorderFactory.createLineBorder(new Color(255,255,255,18)));

        JPanel editorCard = card("Código", editorScroll);
        JPanel consoleCard = card("Consola / Errores", consoleScroll);

        JPanel leftBottom = new JPanel(new BorderLayout(10,10));
        leftBottom.setOpaque(false);
        JSplitPane leftSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT, editorCard, consoleCard);
        leftSplit.setResizeWeight(0.72);
        leftSplit.setBorder(null);

        // Sidebar templates
        JScrollPane templateScroll = new JScrollPane(templatesList);
        templateScroll.setBorder(BorderFactory.createLineBorder(new Color(255,255,255,18)));

        JPanel templatesCard = new JPanel(new BorderLayout(10,10));
        templatesCard.setOpaque(false);
        templatesCard.add(cardHeader("Templates (LOGO)"), BorderLayout.NORTH);

        JPanel searchWrap = new JPanel(new BorderLayout());
        searchWrap.setOpaque(false);
        searchWrap.add(templateSearch, BorderLayout.CENTER);

        JPanel topTemplates = new JPanel(new BorderLayout(8,8));
        topTemplates.setOpaque(false);
        topTemplates.add(searchWrap, BorderLayout.NORTH);
        topTemplates.add(templateScroll, BorderLayout.CENTER);

        templatesCard.add(topTemplates, BorderLayout.CENTER);

        // Left side layout
        JPanel left = new JPanel(new BorderLayout(10,10));
        left.setBackground(new Color(12, 12, 14));
        left.setBorder(BorderFactory.createEmptyBorder(10,10,10,10));

        JSplitPane leftMain = new JSplitPane(JSplitPane.VERTICAL_SPLIT, templatesCard, leftSplit);
        leftMain.setResizeWeight(0.30);
        leftMain.setBorder(null);

        left.add(leftMain, BorderLayout.CENTER);

        // Right (Canvas) card
        JPanel canvasCard = new JPanel(new BorderLayout());
        canvasCard.setBackground(new Color(12, 12, 14));
        canvasCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(10,10,10,10),
                BorderFactory.createLineBorder(new Color(255,255,255,18))
        ));
        canvasCard.add(canvas, BorderLayout.CENTER);

        // Main Split
        JSplitPane mainSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, canvasCard);
        mainSplit.setResizeWeight(0.45);
        mainSplit.setBorder(null);

        // Status bar
        JPanel status = new JPanel(new BorderLayout());
        status.setBackground(new Color(18,18,20));
        status.setBorder(BorderFactory.createMatteBorder(1,0,0,0,new Color(255,255,255,18)));
        statusLeft.setForeground(new Color(220,220,220));
        statusRight.setForeground(new Color(160,160,160));
        statusLeft.setBorder(BorderFactory.createEmptyBorder(6,10,6,10));
        statusRight.setBorder(BorderFactory.createEmptyBorder(6,10,6,10));
        status.add(statusLeft, BorderLayout.WEST);
        status.add(statusRight, BorderLayout.EAST);

        // Root
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(new Color(12, 12, 14));
        root.add(toolbar, BorderLayout.NORTH);
        root.add(mainSplit, BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);

        setContentPane(root);

        // ==== Debounce for live preview ====
        debounceTimer = new Timer(350, e -> runProgram(false));
        debounceTimer.setRepeats(false);

        editor.getDocument().addDocumentListener(new DocumentListener() {
            private void changed() {
                updateStatus();
                if (!liveChk.isSelected()) return;
                debounceTimer.restart();
            }
            @Override public void insertUpdate(DocumentEvent e) { changed(); }
            @Override public void removeUpdate(DocumentEvent e) { changed(); }
            @Override public void changedUpdate(DocumentEvent e) { changed(); }
        });

        editor.addCaretListener(e -> updateStatus());

        // Shortcuts
        addShortcut("RUN", KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()), this::runExplicit);
        addShortcut("STOP", KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), this::stopProgram);

        // Load first template
        if (!templatesModel.isEmpty()) {
            templatesList.setSelectedIndex(0);
        }
        updateStatus();
    }

    private void runExplicit() {
        runProgram(true);
    }

    private void runProgram(boolean explicit) {
        stopProgram();

        String src = editor.getText();
        if (src.trim().isEmpty()) {
            if (explicit) log("Editor vacío.");
            return;
        }

        if (explicit) console.setText("");

        worker = new SwingWorker<>() {
            @Override protected Void doInBackground() {
                try {
                    Parser parser = new Parser();
                    Ast.Program program = parser.parse(src);

                    model.clear();

                    ExecGuard guard = new ExecGuard(
                            400_000,   // maxSteps (subimos para fractales)
                            450,       // maxCallDepth (Hilbert/Koch fuerte)
                            5000       // timeoutMs
                    );

                    LogoRuntime runtime = new LogoRuntime(model, guard);
                    runtime.execute(program);

                    SwingUtilities.invokeLater(() -> {
                        canvas.fitToContent();
                        canvas.repaint();
                        statusLeft.setText("OK ✅");
                        updateStatus();
                    });

                } catch (ParseException pe) {
                    SwingUtilities.invokeLater(() -> {
                        statusLeft.setText("Parse error ❌");
                        log("Parse error: " + pe.getMessage());
                        updateStatus();
                    });
                } catch (RuntimeException re) {
                    SwingUtilities.invokeLater(() -> {
                        statusLeft.setText("Runtime error ❌");
                        log("Runtime error: " + re.getMessage());
                        updateStatus();
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        statusLeft.setText("Error ❌");
                        log("Error: " + ex.getMessage());
                        updateStatus();
                    });
                }
                return null;
            }
        };

        worker.execute();
    }

    private void stopProgram() {
        if (worker != null && !worker.isDone()) {
            worker.cancel(true);
            log("Stop requested.");
            statusLeft.setText("Stop ⏹");
            updateStatus();
        }
    }

    private void log(String msg) {
        console.append(msg + "\n");
        console.setCaretPosition(console.getDocument().getLength());
    }

    private void updateStatus() {
        int caret = editor.getCaretPosition();
        int line=1, col=1;
        try {
            int offs = caret;
            line = editor.getLineOfOffset(offs) + 1;
            col = offs - editor.getLineStartOffset(line-1) + 1;
        } catch (Exception ignored) {}

        int segs = model.snapshot().size();
        statusRight.setText("L" + line + ":" + col + "   |   Segments: " + segs);
    }

    private void applyTemplateFilter(String q) {
        String query = q == null ? "" : q.trim().toLowerCase();
        DefaultListModel<Template> filtered = new DefaultListModel<>();
        for (int i=0; i<templatesModel.size(); i++) {
            Template t = templatesModel.get(i);
            if (query.isEmpty() || t.name().toLowerCase().contains(query)) {
                filtered.addElement(t);
            }
        }
        templatesList.setModel(filtered);
        if (!filtered.isEmpty() && templatesList.getSelectedIndex() == -1) {
            templatesList.setSelectedIndex(0);
        }
    }

    private void loadTemplates() {
        templatesModel.addElement(new Template("Polígono (m lados)", """
CS
HOME
PENCOLOR 40 160 255
PENWIDTH 2

TO POLY :M :L
  REPEAT :M [ FD :L RT 360/:M ]
END

POLY 7 80
"""));

        templatesModel.addElement(new Template("Estrella (regular/estrellada)", """
CS
HOME
PENCOLOR 255 210 60
PENWIDTH 2

TO STAR :M :L
  REPEAT :M [ FD :L RT 360*2/:M ]
END

STAR 5 140
"""));

        templatesModel.addElement(new Template("Espiral cuadrada", """
CS
HOME
PENCOLOR 180 180 255
PENWIDTH 2

MAKE "step 8
MAKE "len 10

REPEAT 80 [
  FD :len
  RT 90
  MAKE "len (:len + :step)
]
"""));

        templatesModel.addElement(new Template("Koch (nivel N)", """
CS
HOME
PENCOLOR 255 255 255
PENWIDTH 2
PU
SETXY -220 0
PD

TO KOCH :N :L
  IF :N = 0 [ FD :L ] ELSE [
    KOCH :N-1 :L/3
    LT 60
    KOCH :N-1 :L/3
    RT 120
    KOCH :N-1 :L/3
    LT 60
    KOCH :N-1 :L/3
  ]
END

KOCH 4 440
"""));

        templatesModel.addElement(new Template("Árbol fractal (nivel N)", """
CS
HOME
PENCOLOR 120 255 120
PENWIDTH 2
PU
SETXY 0 -220
PD
LT 90

TO TREE :N :L
  IF :N = 0 [ FD :L BK :L ] ELSE [
    FD :L
    PUSH
      LT 25
      TREE :N-1 :L*0.70
    POP
    PUSH
      RT 25
      TREE :N-1 :L*0.70
    POP
    BK :L
  ]
END

TREE 8 90
"""));

        templatesModel.addElement(new Template("Hilbert (nivel N)", """
CS
HOME
PENCOLOR 240 240 240
PENWIDTH 2
PU
SETXY -220 -220
PD

TO HILBERT :N :STEP
  IF :N = 0 [ ] ELSE [
    RT 90
    HILBERT :N-1 :STEP
    FD :STEP
    LT 90
    HILBERT :N-1 :STEP
    FD :STEP
    HILBERT :N-1 :STEP
    LT 90
    FD :STEP
    HILBERT :N-1 :STEP
    RT 90
  ]
END

HILBERT 4 24
"""));

        templatesModel.addElement(new Template("Espirografo #1 (hipotrocoide)", """
CS
HOME
PENCOLOR 255 120 120
PENWIDTH 2

TO SPIRO1 :R :r :d :STEP
  CS
  HOME

  MAKE "t 0
  MAKE "TMAX 3600
  MAKE "k (:R-:r)/:r

  MAKE "x0 ((:R-:r)*COS(:t) + :d*COS(:k*:t))
  MAKE "y0 ((:R-:r)*SIN(:t) - :d*SIN(:k*:t))
  PU
  MOVETO :x0 :y0
  PD

  REPEAT (:TMAX/:STEP) [
    MAKE "t (:t + :STEP)
    MAKE "x ((:R-:r)*COS(:t) + :d*COS(:k*:t))
    MAKE "y ((:R-:r)*SIN(:t) - :d*SIN(:k*:t))
    LINETO :x :y
  ]
END

SPIRO1 140 55 85 2
"""));
    }

    // ===== UI helpers =====
    private static JPanel card(String title, JComponent content) {
        JPanel p = new JPanel(new BorderLayout(10,10));
        p.setOpaque(false);
        p.add(cardHeader(title), BorderLayout.NORTH);

        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(new Color(12,12,14));
        wrap.setBorder(BorderFactory.createLineBorder(new Color(255,255,255,18)));
        wrap.add(content, BorderLayout.CENTER);

        p.add(wrap, BorderLayout.CENTER);
        return p;
    }

    private static JLabel cardHeader(String title) {
        JLabel l = new JLabel(title);
        l.setForeground(new Color(230,230,230));
        l.setBorder(BorderFactory.createEmptyBorder(0,2,6,2));
        l.setFont(l.getFont().deriveFont(Font.BOLD, 13f));
        return l;
    }

    private static JButton toolButton(String text, String hint, Runnable action) {
        JButton b = new JButton(text);
        b.setFocusPainted(false);
        b.setBackground(new Color(26, 26, 30));
        b.setForeground(new Color(235, 235, 235));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(255,255,255,18)),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        if (!hint.isEmpty()) b.setToolTipText(hint);
        b.addActionListener(e -> action.run());
        return b;
    }

    private void addShortcut(String name, KeyStroke ks, Runnable r) {
        JRootPane root = getRootPane();
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(ks, name);
        root.getActionMap().put(name, new AbstractAction() {
            @Override public void actionPerformed(java.awt.event.ActionEvent e) { r.run(); }
        });
    }

    private void setupLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            // Ajustes suaves a UI
            UIManager.put("SplitPane.background", new Color(12,12,14));
            UIManager.put("Panel.background", new Color(12,12,14));
        } catch (Exception ignored) {}
    }

    private static class Template {
        private final String name;
        private final String code;
        Template(String name, String code) { this.name = name; this.code = code; }
        public String name() { return name; }
        public String code() { return code; }
        @Override public String toString() { return name; }
    }
}
