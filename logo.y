%{
import java.util.*;
%}

%token NUMBER IDENT STRING
%token FD BK RT LT PU PD HOME CS SETXY PENCOLOR PENWIDTH REPEAT IF ELSE TO END MOVETO LINETO
%token MAKE PUSH POP
%token SIN COS TAN ABS SQRT RAND PI
%token LE GE NE
%token SEP

%left '+' '-'
%left '*' '/'
%right UMINUS

%start program

%%

program
  : seps stmt_list seps
    {
      program = new Ast.Program((List<Ast.Stmt>)$2.obj);
    }
  ;

seps
  : /* empty */
  | seps SEP
  ;

stmt_list
  : /* empty */ { $$ = new ParserVal(new ArrayList<Ast.Stmt>()); }
  | stmt_list stmt seps
    {
      ((List<Ast.Stmt>)$1.obj).add((Ast.Stmt)$2.obj);
      $$ = $1;
    }
  ;

stmt
  : FD expr            { $$ = new ParserVal(new Ast.Forward((Ast.Expr)$2.obj)); }
  | BK expr            { $$ = new ParserVal(new Ast.Back((Ast.Expr)$2.obj)); }
  | RT expr            { $$ = new ParserVal(new Ast.Right((Ast.Expr)$2.obj)); }
  | LT expr            { $$ = new ParserVal(new Ast.Left((Ast.Expr)$2.obj)); }

  | PU                 { $$ = new ParserVal(new Ast.PenUp()); }
  | PD                 { $$ = new ParserVal(new Ast.PenDown()); }
  | HOME               { $$ = new ParserVal(new Ast.Home()); }
  | CS                 { $$ = new ParserVal(new Ast.Clear()); }

  | SETXY expr expr    { $$ = new ParserVal(new Ast.SetXY((Ast.Expr)$2.obj, (Ast.Expr)$3.obj)); }
  | MOVETO expr expr   { $$ = new ParserVal(new Ast.MoveTo((Ast.Expr)$2.obj, (Ast.Expr)$3.obj)); }
  | LINETO expr expr   { $$ = new ParserVal(new Ast.LineTo((Ast.Expr)$2.obj, (Ast.Expr)$3.obj)); }

  | PENCOLOR expr expr expr { $$ = new ParserVal(new Ast.PenColor((Ast.Expr)$2.obj,(Ast.Expr)$3.obj,(Ast.Expr)$4.obj)); }
  | PENWIDTH expr      { $$ = new ParserVal(new Ast.PenWidth((Ast.Expr)$2.obj)); }

  | REPEAT expr '[' seps stmt_list ']'
    { $$ = new ParserVal(new Ast.Repeat((Ast.Expr)$2.obj, (List<Ast.Stmt>)$5.obj)); }

  | IF cond '[' seps stmt_list ']' else_part
    { $$ = new ParserVal(new Ast.If((Ast.Cond)$2.obj, (List<Ast.Stmt>)$5.obj, (List<Ast.Stmt>)$7.obj)); }

  | TO IDENT param_defs seps stmt_list END
    { $$ = new ParserVal(new Ast.ProcDef((String)$2.obj, (List<String>)$3.obj, (List<Ast.Stmt>)$5.obj)); }

  | IDENT arg_list
    { $$ = new ParserVal(new Ast.Call((String)$1.obj, (List<Ast.Expr>)$2.obj)); }

  | MAKE STRING expr
    { $$ = new ParserVal(new Ast.Make((String)$2.obj, (Ast.Expr)$3.obj)); }

  | PUSH { $$ = new ParserVal(new Ast.Push()); }
  | POP  { $$ = new ParserVal(new Ast.Pop()); }
  ;

else_part
  : /* empty */ { $$ = new ParserVal((Object)null); }
  | ELSE '[' seps stmt_list ']'
    { $$ = new ParserVal((List<Ast.Stmt>)$4.obj); }
  ;

param_defs
  : /* empty */ { $$ = new ParserVal(new ArrayList<String>()); }
  | param_defs ':' IDENT
    {
      ((List<String>)$1.obj).add((String)$3.obj);
      $$ = $1;
    }
  ;

arg_list
  : /* empty */ { $$ = new ParserVal(new ArrayList<Ast.Expr>()); }
  | arg_list expr
    {
      ((List<Ast.Expr>)$1.obj).add((Ast.Expr)$2.obj);
      $$ = $1;
    }
  ;

cond
  : expr '=' expr   { $$ = new ParserVal(new Ast.Cond((Ast.Expr)$1.obj,"=",(Ast.Expr)$3.obj)); }
  | expr '<' expr   { $$ = new ParserVal(new Ast.Cond((Ast.Expr)$1.obj,"<",(Ast.Expr)$3.obj)); }
  | expr '>' expr   { $$ = new ParserVal(new Ast.Cond((Ast.Expr)$1.obj,">",(Ast.Expr)$3.obj)); }
  | expr LE expr    { $$ = new ParserVal(new Ast.Cond((Ast.Expr)$1.obj,"<=",(Ast.Expr)$3.obj)); }
  | expr GE expr    { $$ = new ParserVal(new Ast.Cond((Ast.Expr)$1.obj,">=",(Ast.Expr)$3.obj)); }
  | expr NE expr    { $$ = new ParserVal(new Ast.Cond((Ast.Expr)$1.obj,"<>",(Ast.Expr)$3.obj)); }
  ;

expr
  : NUMBER { $$ = new ParserVal(new Ast.Num(((Double)$1.obj).doubleValue())); }
  | ':' IDENT { $$ = new ParserVal(new Ast.Var((String)$2.obj)); }
  | '(' expr ')' { $$ = $2; }
  | expr '+' expr { $$ = new ParserVal(new Ast.Bin("+",(Ast.Expr)$1.obj,(Ast.Expr)$3.obj)); }
  | expr '-' expr { $$ = new ParserVal(new Ast.Bin("-",(Ast.Expr)$1.obj,(Ast.Expr)$3.obj)); }
  | expr '*' expr { $$ = new ParserVal(new Ast.Bin("*",(Ast.Expr)$1.obj,(Ast.Expr)$3.obj)); }
  | expr '/' expr { $$ = new ParserVal(new Ast.Bin("/",(Ast.Expr)$1.obj,(Ast.Expr)$3.obj)); }
  | '-' expr %prec UMINUS { $$ = new ParserVal(new Ast.Neg((Ast.Expr)$2.obj)); }
  | func_call { $$ = $1; }
  ;

func_call
  : SIN '(' expr ')' { $$ = new ParserVal(new Ast.Func("SIN", Arrays.asList((Ast.Expr)$3.obj))); }
  | COS '(' expr ')' { $$ = new ParserVal(new Ast.Func("COS", Arrays.asList((Ast.Expr)$3.obj))); }
  | TAN '(' expr ')' { $$ = new ParserVal(new Ast.Func("TAN", Arrays.asList((Ast.Expr)$3.obj))); }
  | ABS '(' expr ')' { $$ = new ParserVal(new Ast.Func("ABS", Arrays.asList((Ast.Expr)$3.obj))); }
  | SQRT '(' expr ')' { $$ = new ParserVal(new Ast.Func("SQRT", Arrays.asList((Ast.Expr)$3.obj))); }
  | RAND '(' ')'      { $$ = new ParserVal(new Ast.Func("RAND", new ArrayList<Ast.Expr>())); }
  | RAND '(' expr ')' { $$ = new ParserVal(new Ast.Func("RAND", Arrays.asList((Ast.Expr)$3.obj))); }
  | PI                { $$ = new ParserVal(new Ast.Func("PI", new ArrayList<Ast.Expr>())); }
  ;

%%

/* ====== Parser glue ====== */

private LogoLexer lexer;
public Ast.Program program;

private int lastLine = 1;
private int lastCol = 1;

public Ast.Program parse(String src) {
  this.lexer = new LogoLexer(src);
  this.program = null;
  yyparse();
  return program;
}

public void yyerror(String s) {
  throw new ParseException(s + " en L" + lastLine + " C" + lastCol);
}

public int yylex() {
  LogoLexer.Lex t = lexer.next();
  lastLine = t.line;
  lastCol = t.col;

  switch (t.kind) {
    case EOF:
      return 0;

    case SEP:
      return SEP;

    case NUMBER:
      yylval = new ParserVal((Object)Double.valueOf(t.number));
      return NUMBER;

    case STRING:
      yylval = new ParserVal((Object)t.text);
      return STRING;

    case IDENT:
      yylval = new ParserVal((Object)t.text);
      return IDENT;

    case OP:
      if (t.text.equals("<=")) return LE;
      if (t.text.equals(">=")) return GE;
      if (t.text.equals("<>")) return NE;
      throw new ParseException("Operador desconocido: " + t.text);

    case KW:
      // keyword token mapping (no dependemos de yylval aquí, pero lo ponemos por consistencia)
      yylval = new ParserVal((Object)t.text);
      return switch (t.text) {
        case "FD" -> FD;
        case "BK" -> BK;
        case "RT" -> RT;
        case "LT" -> LT;
        case "PU" -> PU;
        case "PD" -> PD;
        case "HOME" -> HOME;
        case "CS" -> CS;
        case "SETXY" -> SETXY;
        case "PENCOLOR" -> PENCOLOR;
        case "PENWIDTH" -> PENWIDTH;
        case "REPEAT" -> REPEAT;
        case "IF" -> IF;
        case "ELSE" -> ELSE;
        case "TO" -> TO;
        case "END" -> END;
        case "MOVETO" -> MOVETO;
        case "LINETO" -> LINETO;
        case "MAKE" -> MAKE;
        case "PUSH" -> PUSH;
        case "POP" -> POP;
        case "SIN" -> SIN;
        case "COS" -> COS;
        case "TAN" -> TAN;
        case "ABS" -> ABS;
        case "SQRT" -> SQRT;
        case "RAND" -> RAND;
        case "PI" -> PI;
        default -> throw new ParseException("Keyword desconocido: " + t.text);
      };

    case CHAR:
      return (int)t.ch;

    default:
      throw new ParseException("Token desconocido.");
  }
}
