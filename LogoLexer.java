import java.util.*;

public class LogoLexer {

    public static class Lex {
        public final Kind kind;
        public final String text;
        public final double number;
        public final int line;
        public final int col;
        public final char ch;

        Lex(Kind kind, String text, double number, int line, int col, char ch) {
            this.kind = kind;
            this.text = text;
            this.number = number;
            this.line = line;
            this.col = col;
            this.ch = ch;
        }

        static Lex eof(int line, int col){ return new Lex(Kind.EOF, "", 0, line, col, '\0'); }
        static Lex sep(int line, int col){ return new Lex(Kind.SEP, "", 0, line, col, '\0'); }
        static Lex num(double n, int line, int col){ return new Lex(Kind.NUMBER, "", n, line, col, '\0'); }
        static Lex ident(String s, int line, int col){ return new Lex(Kind.IDENT, s, 0, line, col, '\0'); }
        static Lex kw(String s, int line, int col){ return new Lex(Kind.KW, s, 0, line, col, '\0'); }
        static Lex op(String s, int line, int col){ return new Lex(Kind.OP, s, 0, line, col, '\0'); }
        static Lex str(String s, int line, int col){ return new Lex(Kind.STRING, s, 0, line, col, '\0'); }
        static Lex chr(char c, int line, int col){ return new Lex(Kind.CHAR, "", 0, line, col, c); }
    }

    public enum Kind { EOF, SEP, NUMBER, IDENT, KW, OP, STRING, CHAR }

    private final String src;
    private int i = 0;
    private int line = 1;
    private int col = 1;

    private static final Map<String, String> ALIASES = new HashMap<>();
    private static final Set<String> KEYWORDS = new HashSet<>();

    static {
        // Canonical keywords
        String[] kws = {
                "FD","BK","RT","LT","PU","PD","HOME","CS",
                "SETXY","PENCOLOR","PENWIDTH",
                "REPEAT","IF","ELSE","TO","END",
                "MOVETO","LINETO",
                "MAKE","PUSH","POP",
                "SIN","COS","TAN","ABS","SQRT","RAND","PI"
        };
        KEYWORDS.addAll(Arrays.asList(kws));

        // Abreviaciones / aliases PRO (los que te están tronando)
        ALIASES.put("PEN", "PENCOLOR");
        ALIASES.put("PENC", "PENCOLOR");
        ALIASES.put("PENCO", "PENCOLOR");
        ALIASES.put("PENCOL", "PENCOLOR");
        ALIASES.put("PENCOLOR", "PENCOLOR");

        // cualquier prefijo razonable para PENWIDTH
        for (String a : new String[]{"PENW","PENWI","PENWID","PENWIDT","PENWIDTH","PENWIDTH"}) {
            ALIASES.put(a, "PENWIDTH");
        }

        // extras cómodos (opcionales, pero ayudan)
        ALIASES.put("FORWARD","FD");
        ALIASES.put("BACK","BK");
        ALIASES.put("RIGHT","RT");
        ALIASES.put("LEFT","LT");
        ALIASES.put("CLEAR","CS");
    }

    public LogoLexer(String src) {
        this.src = src == null ? "" : src;
    }

    public Lex next() {
        skipSpacesAndComments();

        if (i >= src.length()) return Lex.eof(line, col);

        char c = src.charAt(i);

        // Separadores
        if (c == '\n') {
            int l=line, cc=col;
            consumeChar();
            return Lex.sep(l, cc);
        }

        // IMPORTANTÍSIMO: ; como SEP (estilo práctica anterior)
        if (c == ';') {
            int l=line, cc=col;
            consumeChar();
            return Lex.sep(l, cc);
        }

        // STRING estilo LOGO: "t, "N, "foo
        if (c == '"') {
            int l=line, cc=col;
            consumeChar(); // "
            StringBuilder sb = new StringBuilder();
            while (i < src.length()) {
                char t = src.charAt(i);
                if (Character.isLetterOrDigit(t) || t=='_') {
                    sb.append(t);
                    consumeChar();
                } else break;
            }
            if (sb.length() == 0) throw new ParseException("Se esperaba nombre después de '\"' en L" + l + " C" + cc);
            return Lex.str(sb.toString(), l, cc);
        }

        // Multi-char ops
        if (c == '<') {
            int l=line, cc=col;
            consumeChar();
            if (peek('=')) { consumeChar(); return Lex.op("<=", l, cc); }
            if (peek('>')) { consumeChar(); return Lex.op("<>", l, cc); }
            return Lex.chr('<', l, cc);
        }
        if (c == '>') {
            int l=line, cc=col;
            consumeChar();
            if (peek('=')) { consumeChar(); return Lex.op(">=", l, cc); }
            return Lex.chr('>', l, cc);
        }

        // Single-char tokens
        if ("+-*/()[]=:,".indexOf(c) >= 0) {
            int l=line, cc=col;
            consumeChar();
            return Lex.chr(c, l, cc);
        }

        // Number
        if (Character.isDigit(c) || (c=='.' && (i+1<src.length() && Character.isDigit(src.charAt(i+1))))) {
            int l=line, cc=col;
            StringBuilder sb = new StringBuilder();
            boolean dot=false;
            while (i < src.length()) {
                char t = src.charAt(i);
                if (Character.isDigit(t)) { sb.append(t); consumeChar(); continue; }
                if (t=='.' && !dot) { dot=true; sb.append(t); consumeChar(); continue; }
                break;
            }
            return Lex.num(Double.parseDouble(sb.toString()), l, cc);
        }

        // Ident / Keyword / Alias
        if (Character.isLetter(c) || c=='_') {
            int l=line, cc=col;
            StringBuilder sb = new StringBuilder();
            while (i < src.length()) {
                char t = src.charAt(i);
                if (Character.isLetterOrDigit(t) || t=='_') { sb.append(t); consumeChar(); }
                else break;
            }

            String word = sb.toString();
            String up = word.toUpperCase(Locale.ROOT);

            // Alias exactos primero
            if (ALIASES.containsKey(up)) {
                return Lex.kw(ALIASES.get(up), l, cc);
            }

            // Keyword canonical
            if (KEYWORDS.contains(up)) return Lex.kw(up, l, cc);

            // Ident normal
            return Lex.ident(word, l, cc);
        }

        throw new ParseException("Carácter ilegal '" + c + "' en L" + line + " C" + col);
    }

    /**
     * Comentarios PRO:
     *  - ";;" hasta fin de línea (LOGO style)
     *  - "#" hasta fin de línea
     *  - "//" hasta fin de línea
     *
     * Nota: ';' simple ya NO es comentario, es separador.
     */
    private void skipSpacesAndComments() {
        while (i < src.length()) {
            char c = src.charAt(i);

            if (c == ' ' || c == '\t' || c == '\r') { consumeChar(); continue; }

            // ";;" comment
            if (c == ';' && (i+1 < src.length()) && src.charAt(i+1) == ';') {
                while (i < src.length() && src.charAt(i) != '\n') consumeChar();
                continue;
            }

            // "#" comment
            if (c == '#') {
                while (i < src.length() && src.charAt(i) != '\n') consumeChar();
                continue;
            }

            // "//" comment
            if (c == '/' && (i+1 < src.length()) && src.charAt(i+1) == '/') {
                while (i < src.length() && src.charAt(i) != '\n') consumeChar();
                continue;
            }

            break;
        }
    }

    private boolean peek(char ch) {
        return i < src.length() && src.charAt(i) == ch;
    }

    private void consumeChar() {
        char c = src.charAt(i++);
        if (c == '\n') { line++; col = 1; }
        else col++;
    }
}
