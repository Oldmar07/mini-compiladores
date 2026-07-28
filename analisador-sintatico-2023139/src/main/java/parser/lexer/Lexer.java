package parser.lexer;

import java.util.HashMap;
import java.util.Map;

public class Lexer implements TokenSource {
    private final String fonte;
    private int posicao;
    private int linha = 1;
    private int coluna = 1;

    private static final Map<String, TokenType> PALAVRAS_CHAVE = new HashMap<>();

    static {
        PALAVRAS_CHAVE.put("class", TokenType.CLASS);
        PALAVRAS_CHAVE.put("interface", TokenType.INTERFACE);
        PALAVRAS_CHAVE.put("extends", TokenType.EXTENDS);
        PALAVRAS_CHAVE.put("implements", TokenType.IMPLEMENTS);
        PALAVRAS_CHAVE.put("new", TokenType.NEW);
        PALAVRAS_CHAVE.put("this", TokenType.THIS);
        PALAVRAS_CHAVE.put("super", TokenType.SUPER);
        PALAVRAS_CHAVE.put("public", TokenType.PUBLIC);
        PALAVRAS_CHAVE.put("private", TokenType.PRIVATE);
        PALAVRAS_CHAVE.put("protected", TokenType.PROTECTED);
        PALAVRAS_CHAVE.put("static", TokenType.STATIC);
        PALAVRAS_CHAVE.put("final", TokenType.FINAL);
        PALAVRAS_CHAVE.put("abstract", TokenType.ABSTRACT);
        PALAVRAS_CHAVE.put("void", TokenType.VOID);
        PALAVRAS_CHAVE.put("int", TokenType.INT);
        PALAVRAS_CHAVE.put("float", TokenType.FLOAT);
        PALAVRAS_CHAVE.put("double", TokenType.DOUBLE);
        PALAVRAS_CHAVE.put("long", TokenType.LONG);
        PALAVRAS_CHAVE.put("short", TokenType.SHORT);
        PALAVRAS_CHAVE.put("char", TokenType.CHAR);
        PALAVRAS_CHAVE.put("boolean", TokenType.BOOLEAN);
        PALAVRAS_CHAVE.put("byte", TokenType.BYTE);
        PALAVRAS_CHAVE.put("if", TokenType.IF);
        PALAVRAS_CHAVE.put("else", TokenType.ELSE);
        PALAVRAS_CHAVE.put("while", TokenType.WHILE);
        PALAVRAS_CHAVE.put("for", TokenType.FOR);
        PALAVRAS_CHAVE.put("do", TokenType.DO);
        PALAVRAS_CHAVE.put("return", TokenType.RETURN);
        PALAVRAS_CHAVE.put("break", TokenType.BREAK);
        PALAVRAS_CHAVE.put("continue", TokenType.CONTINUE);
        PALAVRAS_CHAVE.put("switch", TokenType.SWITCH);
        PALAVRAS_CHAVE.put("case", TokenType.CASE);
        PALAVRAS_CHAVE.put("default", TokenType.DEFAULT);
        PALAVRAS_CHAVE.put("try", TokenType.TRY);
        PALAVRAS_CHAVE.put("catch", TokenType.CATCH);
        PALAVRAS_CHAVE.put("finally", TokenType.FINALLY);
        PALAVRAS_CHAVE.put("throw", TokenType.THROW);
        PALAVRAS_CHAVE.put("throws", TokenType.THROWS);
        PALAVRAS_CHAVE.put("import", TokenType.IMPORT);
        PALAVRAS_CHAVE.put("package", TokenType.PACKAGE);
        PALAVRAS_CHAVE.put("instanceof", TokenType.INSTANCEOF);
        PALAVRAS_CHAVE.put("null", TokenType.NULL_LITERAL);
        PALAVRAS_CHAVE.put("true", TokenType.BOOLEAN_LITERAL);
        PALAVRAS_CHAVE.put("false", TokenType.BOOLEAN_LITERAL);
        PALAVRAS_CHAVE.put("enum", TokenType.ENUM);
        PALAVRAS_CHAVE.put("record", TokenType.RECORD);
        PALAVRAS_CHAVE.put("sealed", TokenType.SEALED);
        PALAVRAS_CHAVE.put("permits", TokenType.PERMITS);
        PALAVRAS_CHAVE.put("synchronized", TokenType.SYNCHRONIZED);
        PALAVRAS_CHAVE.put("native", TokenType.NATIVE);
        PALAVRAS_CHAVE.put("transient", TokenType.TRANSIENT);
        PALAVRAS_CHAVE.put("volatile", TokenType.VOLATILE);
        PALAVRAS_CHAVE.put("strictfp", TokenType.STRICTFP);
    }

    public Lexer(String fonte) {
        this.fonte = fonte == null ? "" : fonte;
    }

    public Token proximoToken() {
        ignorarEspacosComentarios();
        int linhaInicio = linha;
        int colunaInicio = coluna;
        if (estaNoFim()) return new Token(TokenType.EOF, "EOF", linhaInicio, colunaInicio);

        char c = avancar();
        if (Character.isJavaIdentifierStart(c)) return identificador(c, linhaInicio, colunaInicio);
        if (Character.isDigit(c)) return numero(c, linhaInicio, colunaInicio);

        switch (c) {
            case '"':
                if (combinar('"') && combinar('"')) return blocoTexto(linhaInicio, colunaInicio);
                return textoLiteral(linhaInicio, colunaInicio);
            case '\'': return caractereLiteral(linhaInicio, colunaInicio);
            case '+': return criarToken(combinar('+') ? TokenType.PLUS_PLUS : combinar('=') ? TokenType.PLUS_ASSIGN : TokenType.PLUS, linhaInicio, colunaInicio);
            case '-': return criarToken(combinar('-') ? TokenType.MINUS_MINUS : combinar('>') ? TokenType.ARROW : combinar('=') ? TokenType.MINUS_ASSIGN : TokenType.MINUS, linhaInicio, colunaInicio);
            case '*': return criarToken(combinar('=') ? TokenType.STAR_ASSIGN : TokenType.STAR, linhaInicio, colunaInicio);
            case '/': return criarToken(combinar('=') ? TokenType.SLASH_ASSIGN : TokenType.SLASH, linhaInicio, colunaInicio);
            case '%': return criarToken(combinar('=') ? TokenType.PERCENT_ASSIGN : TokenType.PERCENT, linhaInicio, colunaInicio);
            case '=': return criarToken(combinar('=') ? TokenType.EQ : TokenType.ASSIGN, linhaInicio, colunaInicio);
            case '!': return criarToken(combinar('=') ? TokenType.NEQ : TokenType.NOT, linhaInicio, colunaInicio);
            case '<': return criarToken(combinar('<') ? (combinar('=') ? TokenType.LSHIFT_ASSIGN : TokenType.LSHIFT) : combinar('=') ? TokenType.LEQ : TokenType.LT, linhaInicio, colunaInicio);
            case '>':
                if (combinar('>')) {
                    if (combinar('>')) return criarToken(combinar('=') ? TokenType.URSHIFT_ASSIGN : TokenType.URSHIFT, linhaInicio, colunaInicio);
                    return criarToken(combinar('=') ? TokenType.RSHIFT_ASSIGN : TokenType.RSHIFT, linhaInicio, colunaInicio);
                }
                return criarToken(combinar('=') ? TokenType.GEQ : TokenType.GT, linhaInicio, colunaInicio);
            case '&': return criarToken(combinar('&') ? TokenType.AND : combinar('=') ? TokenType.AMP_ASSIGN : TokenType.AMP, linhaInicio, colunaInicio);
            case '|': return criarToken(combinar('|') ? TokenType.OR : combinar('=') ? TokenType.PIPE_ASSIGN : TokenType.PIPE, linhaInicio, colunaInicio);
            case '^': return criarToken(combinar('=') ? TokenType.CARET_ASSIGN : TokenType.CARET, linhaInicio, colunaInicio);
            case '~': return criarToken(TokenType.TILDE, linhaInicio, colunaInicio);
            case '.':
                if (combinar('.') && combinar('.')) return criarToken(TokenType.ELLIPSIS, linhaInicio, colunaInicio);
                return criarToken(TokenType.DOT, linhaInicio, colunaInicio);
            case ':': return criarToken(combinar(':') ? TokenType.DOUBLE_COLON : TokenType.COLON, linhaInicio, colunaInicio);
            case '?': return criarToken(TokenType.QUESTION, linhaInicio, colunaInicio);
            case '(': return criarToken(TokenType.LPAREN, linhaInicio, colunaInicio);
            case ')': return criarToken(TokenType.RPAREN, linhaInicio, colunaInicio);
            case '{': return criarToken(TokenType.LBRACE, linhaInicio, colunaInicio);
            case '}': return criarToken(TokenType.RBRACE, linhaInicio, colunaInicio);
            case '[': return criarToken(TokenType.LBRACKET, linhaInicio, colunaInicio);
            case ']': return criarToken(TokenType.RBRACKET, linhaInicio, colunaInicio);
            case ';': return criarToken(TokenType.SEMICOLON, linhaInicio, colunaInicio);
            case ',': return criarToken(TokenType.COMMA, linhaInicio, colunaInicio);
            case '@': return criarToken(TokenType.AT, linhaInicio, colunaInicio);
            default: return new Token(TokenType.ERROR, String.valueOf(c), linhaInicio, colunaInicio);
        }
    }

    private void ignorarEspacosComentarios() {
        boolean continuar;
        do {
            continuar = false;
            while (!estaNoFim() && Character.isWhitespace(observar())) avancar();
            if (observar() == '/' && observarProximo() == '/') {
                while (!estaNoFim() && observar() != '\n') avancar();
                continuar = true;
            } else if (observar() == '/' && observarProximo() == '*') {
                avancar();
                avancar();
                while (!estaNoFim() && !(observar() == '*' && observarProximo() == '/')) avancar();
                if (!estaNoFim()) {
                    avancar();
                    avancar();
                }
                continuar = true;
            }
        } while (continuar);
    }

    private Token identificador(char primeiro, int linhaInicio, int colunaInicio) {
        StringBuilder sb = new StringBuilder();
        sb.append(primeiro);
        while (!estaNoFim() && Character.isJavaIdentifierPart(observar())) sb.append(avancar());
        String texto = sb.toString();
        TokenType tipo = PALAVRAS_CHAVE.getOrDefault(texto, TokenType.IDENTIFIER);
        return new Token(tipo, texto, linhaInicio, colunaInicio);
    }

    private Token numero(char primeiro, int linhaInicio, int colunaInicio) {
        StringBuilder sb = new StringBuilder();
        sb.append(primeiro);
        boolean real = false;
        if (primeiro == '0' && (observar() == 'x' || observar() == 'X' || observar() == 'b' || observar() == 'B')) {
            sb.append(avancar());
            while (pareceDigito(observar())) sb.append(avancar());
        } else {
            while (pareceDigito(observar())) sb.append(avancar());
            if (observar() == '.' && Character.isDigit(observarProximo())) {
                real = true;
                sb.append(avancar());
                while (pareceDigito(observar())) sb.append(avancar());
            }
            if (observar() == 'e' || observar() == 'E') {
                real = true;
                sb.append(avancar());
                if (observar() == '+' || observar() == '-') sb.append(avancar());
                while (pareceDigito(observar())) sb.append(avancar());
            }
        }
        if (observar() == 'l' || observar() == 'L') {
            sb.append(avancar());
            return new Token(TokenType.LONG_LITERAL, sb.toString(), linhaInicio, colunaInicio);
        }
        if (observar() == 'f' || observar() == 'F') {
            sb.append(avancar());
            return new Token(TokenType.FLOAT_LITERAL, sb.toString(), linhaInicio, colunaInicio);
        }
        if (observar() == 'd' || observar() == 'D') {
            sb.append(avancar());
            return new Token(TokenType.DOUBLE_LITERAL, sb.toString(), linhaInicio, colunaInicio);
        }
        return new Token(real ? TokenType.DOUBLE_LITERAL : TokenType.INT_LITERAL, sb.toString(), linhaInicio, colunaInicio);
    }

    private Token textoLiteral(int linhaInicio, int colunaInicio) {
        StringBuilder sb = new StringBuilder("\"");
        while (!estaNoFim() && observar() != '"' && observar() != '\n') {
            char c = avancar();
            sb.append(c);
            if (c == '\\' && !estaNoFim()) sb.append(avancar());
        }
        if (combinar('"')) {
            sb.append('"');
            return new Token(TokenType.STRING_LITERAL, sb.toString(), linhaInicio, colunaInicio);
        }
        return new Token(TokenType.ERROR, sb.toString(), linhaInicio, colunaInicio);
    }

    private Token blocoTexto(int linhaInicio, int colunaInicio) {
        StringBuilder sb = new StringBuilder("\"\"\"");
        while (!estaNoFim()) {
            char c = avancar();
            sb.append(c);
            if (c == '"' && observar() == '"' && observarProximo() == '"') {
                sb.append(avancar());
                sb.append(avancar());
                return new Token(TokenType.TEXT_BLOCK, sb.toString(), linhaInicio, colunaInicio);
            }
        }
        return new Token(TokenType.ERROR, sb.toString(), linhaInicio, colunaInicio);
    }

    private Token caractereLiteral(int linhaInicio, int colunaInicio) {
        StringBuilder sb = new StringBuilder("'");
        while (!estaNoFim() && observar() != '\n') {
            char c = avancar();
            sb.append(c);
            if (c == '\\' && !estaNoFim()) sb.append(avancar());
            if (observar() == '\'') {
                sb.append(avancar());
                return new Token(TokenType.CHAR_LITERAL, sb.toString(), linhaInicio, colunaInicio);
            }
        }
        return new Token(TokenType.ERROR, sb.toString(), linhaInicio, colunaInicio);
    }

    private Token criarToken(TokenType tipo, int linhaInicio, int colunaInicio) {
        return new Token(tipo, tipo.name(), linhaInicio, colunaInicio);
    }

    private boolean pareceDigito(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private boolean estaNoFim() {
        return posicao >= fonte.length();
    }

    private char observar() {
        return estaNoFim() ? '\0' : fonte.charAt(posicao);
    }

    private char observarProximo() {
        return posicao + 1 >= fonte.length() ? '\0' : fonte.charAt(posicao + 1);
    }

    private boolean combinar(char esperado) {
        if (observar() != esperado) return false;
        avancar();
        return true;
    }

    private char avancar() {
        char c = fonte.charAt(posicao++);
        if (c == '\n') {
            linha++;
            coluna = 1;
        } else {
            coluna++;
        }
        return c;
    }
}
