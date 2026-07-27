package parser.lexer;

import java.util.HashMap;
import java.util.Map;

public class Lexer implements TokenSource {
    private final String source;
    private int pos;
    private int line = 1;
    private int column = 1;

    private static final Map<String, TokenType> KEYWORDS = new HashMap<>();

    static {
        KEYWORDS.put("class", TokenType.CLASS);
        KEYWORDS.put("interface", TokenType.INTERFACE);
        KEYWORDS.put("extends", TokenType.EXTENDS);
        KEYWORDS.put("implements", TokenType.IMPLEMENTS);
        KEYWORDS.put("new", TokenType.NEW);
        KEYWORDS.put("this", TokenType.THIS);
        KEYWORDS.put("super", TokenType.SUPER);
        KEYWORDS.put("public", TokenType.PUBLIC);
        KEYWORDS.put("private", TokenType.PRIVATE);
        KEYWORDS.put("protected", TokenType.PROTECTED);
        KEYWORDS.put("static", TokenType.STATIC);
        KEYWORDS.put("final", TokenType.FINAL);
        KEYWORDS.put("abstract", TokenType.ABSTRACT);
        KEYWORDS.put("void", TokenType.VOID);
        KEYWORDS.put("int", TokenType.INT);
        KEYWORDS.put("float", TokenType.FLOAT);
        KEYWORDS.put("double", TokenType.DOUBLE);
        KEYWORDS.put("long", TokenType.LONG);
        KEYWORDS.put("short", TokenType.SHORT);
        KEYWORDS.put("char", TokenType.CHAR);
        KEYWORDS.put("boolean", TokenType.BOOLEAN);
        KEYWORDS.put("byte", TokenType.BYTE);
        KEYWORDS.put("if", TokenType.IF);
        KEYWORDS.put("else", TokenType.ELSE);
        KEYWORDS.put("while", TokenType.WHILE);
        KEYWORDS.put("for", TokenType.FOR);
        KEYWORDS.put("do", TokenType.DO);
        KEYWORDS.put("return", TokenType.RETURN);
        KEYWORDS.put("break", TokenType.BREAK);
        KEYWORDS.put("continue", TokenType.CONTINUE);
        KEYWORDS.put("switch", TokenType.SWITCH);
        KEYWORDS.put("case", TokenType.CASE);
        KEYWORDS.put("default", TokenType.DEFAULT);
        KEYWORDS.put("try", TokenType.TRY);
        KEYWORDS.put("catch", TokenType.CATCH);
        KEYWORDS.put("finally", TokenType.FINALLY);
        KEYWORDS.put("throw", TokenType.THROW);
        KEYWORDS.put("throws", TokenType.THROWS);
        KEYWORDS.put("import", TokenType.IMPORT);
        KEYWORDS.put("package", TokenType.PACKAGE);
        KEYWORDS.put("instanceof", TokenType.INSTANCEOF);
        KEYWORDS.put("null", TokenType.NULL_LITERAL);
        KEYWORDS.put("true", TokenType.BOOLEAN_LITERAL);
        KEYWORDS.put("false", TokenType.BOOLEAN_LITERAL);
        KEYWORDS.put("enum", TokenType.ENUM);
        KEYWORDS.put("record", TokenType.RECORD);
        KEYWORDS.put("sealed", TokenType.SEALED);
        KEYWORDS.put("permits", TokenType.PERMITS);
        KEYWORDS.put("synchronized", TokenType.SYNCHRONIZED);
        KEYWORDS.put("native", TokenType.NATIVE);
        KEYWORDS.put("transient", TokenType.TRANSIENT);
        KEYWORDS.put("volatile", TokenType.VOLATILE);
        KEYWORDS.put("strictfp", TokenType.STRICTFP);
    }

    public Lexer(String source) {
        this.source = source == null ? "" : source;
    }

    public Token nextToken() {
        skipWhitespaceAndComments();
        int startLine = line;
        int startCol = column;
        if (isAtEnd()) return new Token(TokenType.EOF, "EOF", startLine, startCol);

        char c = advance();
        if (Character.isJavaIdentifierStart(c)) return identifier(c, startLine, startCol);
        if (Character.isDigit(c)) return number(c, startLine, startCol);

        switch (c) {
            case '"':
                if (match('"') && match('"')) return textBlock(startLine, startCol);
                return string(startLine, startCol);
            case '\'': return character(startLine, startCol);
            case '+': return token(match('+') ? TokenType.PLUS_PLUS : match('=') ? TokenType.PLUS_ASSIGN : TokenType.PLUS, startLine, startCol);
            case '-': return token(match('-') ? TokenType.MINUS_MINUS : match('>') ? TokenType.ARROW : match('=') ? TokenType.MINUS_ASSIGN : TokenType.MINUS, startLine, startCol);
            case '*': return token(match('=') ? TokenType.STAR_ASSIGN : TokenType.STAR, startLine, startCol);
            case '/': return token(match('=') ? TokenType.SLASH_ASSIGN : TokenType.SLASH, startLine, startCol);
            case '%': return token(match('=') ? TokenType.PERCENT_ASSIGN : TokenType.PERCENT, startLine, startCol);
            case '=': return token(match('=') ? TokenType.EQ : TokenType.ASSIGN, startLine, startCol);
            case '!': return token(match('=') ? TokenType.NEQ : TokenType.NOT, startLine, startCol);
            case '<': return token(match('<') ? (match('=') ? TokenType.LSHIFT_ASSIGN : TokenType.LSHIFT) : match('=') ? TokenType.LEQ : TokenType.LT, startLine, startCol);
            case '>':
                if (match('>')) {
                    if (match('>')) return token(match('=') ? TokenType.URSHIFT_ASSIGN : TokenType.URSHIFT, startLine, startCol);
                    return token(match('=') ? TokenType.RSHIFT_ASSIGN : TokenType.RSHIFT, startLine, startCol);
                }
                return token(match('=') ? TokenType.GEQ : TokenType.GT, startLine, startCol);
            case '&': return token(match('&') ? TokenType.AND : match('=') ? TokenType.AMP_ASSIGN : TokenType.AMP, startLine, startCol);
            case '|': return token(match('|') ? TokenType.OR : match('=') ? TokenType.PIPE_ASSIGN : TokenType.PIPE, startLine, startCol);
            case '^': return token(match('=') ? TokenType.CARET_ASSIGN : TokenType.CARET, startLine, startCol);
            case '~': return token(TokenType.TILDE, startLine, startCol);
            case '.':
                if (match('.') && match('.')) return token(TokenType.ELLIPSIS, startLine, startCol);
                return token(TokenType.DOT, startLine, startCol);
            case ':': return token(match(':') ? TokenType.DOUBLE_COLON : TokenType.COLON, startLine, startCol);
            case '?': return token(TokenType.QUESTION, startLine, startCol);
            case '(': return token(TokenType.LPAREN, startLine, startCol);
            case ')': return token(TokenType.RPAREN, startLine, startCol);
            case '{': return token(TokenType.LBRACE, startLine, startCol);
            case '}': return token(TokenType.RBRACE, startLine, startCol);
            case '[': return token(TokenType.LBRACKET, startLine, startCol);
            case ']': return token(TokenType.RBRACKET, startLine, startCol);
            case ';': return token(TokenType.SEMICOLON, startLine, startCol);
            case ',': return token(TokenType.COMMA, startLine, startCol);
            case '@': return token(TokenType.AT, startLine, startCol);
            default: return new Token(TokenType.ERROR, String.valueOf(c), startLine, startCol);
        }
    }

    private void skipWhitespaceAndComments() {
        boolean again;
        do {
            again = false;
            while (!isAtEnd() && Character.isWhitespace(peek())) advance();
            if (peek() == '/' && peekNext() == '/') {
                while (!isAtEnd() && peek() != '\n') advance();
                again = true;
            } else if (peek() == '/' && peekNext() == '*') {
                advance();
                advance();
                while (!isAtEnd() && !(peek() == '*' && peekNext() == '/')) advance();
                if (!isAtEnd()) {
                    advance();
                    advance();
                }
                again = true;
            }
        } while (again);
    }

    private Token identifier(char first, int startLine, int startCol) {
        StringBuilder sb = new StringBuilder();
        sb.append(first);
        while (!isAtEnd() && Character.isJavaIdentifierPart(peek())) sb.append(advance());
        String text = sb.toString();
        TokenType type = KEYWORDS.getOrDefault(text, TokenType.IDENTIFIER);
        return new Token(type, text, startLine, startCol);
    }

    private Token number(char first, int startLine, int startCol) {
        StringBuilder sb = new StringBuilder();
        sb.append(first);
        boolean real = false;
        if (first == '0' && (peek() == 'x' || peek() == 'X' || peek() == 'b' || peek() == 'B')) {
            sb.append(advance());
            while (isDigitLike(peek())) sb.append(advance());
        } else {
            while (isDigitLike(peek())) sb.append(advance());
            if (peek() == '.' && Character.isDigit(peekNext())) {
                real = true;
                sb.append(advance());
                while (isDigitLike(peek())) sb.append(advance());
            }
            if (peek() == 'e' || peek() == 'E') {
                real = true;
                sb.append(advance());
                if (peek() == '+' || peek() == '-') sb.append(advance());
                while (isDigitLike(peek())) sb.append(advance());
            }
        }
        if (peek() == 'l' || peek() == 'L') {
            sb.append(advance());
            return new Token(TokenType.LONG_LITERAL, sb.toString(), startLine, startCol);
        }
        if (peek() == 'f' || peek() == 'F') {
            sb.append(advance());
            return new Token(TokenType.FLOAT_LITERAL, sb.toString(), startLine, startCol);
        }
        if (peek() == 'd' || peek() == 'D') {
            sb.append(advance());
            return new Token(TokenType.DOUBLE_LITERAL, sb.toString(), startLine, startCol);
        }
        return new Token(real ? TokenType.DOUBLE_LITERAL : TokenType.INT_LITERAL, sb.toString(), startLine, startCol);
    }

    private Token string(int startLine, int startCol) {
        StringBuilder sb = new StringBuilder("\"");
        while (!isAtEnd() && peek() != '"' && peek() != '\n') {
            char c = advance();
            sb.append(c);
            if (c == '\\' && !isAtEnd()) sb.append(advance());
        }
        if (match('"')) {
            sb.append('"');
            return new Token(TokenType.STRING_LITERAL, sb.toString(), startLine, startCol);
        }
        return new Token(TokenType.ERROR, sb.toString(), startLine, startCol);
    }

    private Token textBlock(int startLine, int startCol) {
        StringBuilder sb = new StringBuilder("\"\"\"");
        while (!isAtEnd()) {
            char c = advance();
            sb.append(c);
            if (c == '"' && peek() == '"' && peekNext() == '"') {
                sb.append(advance());
                sb.append(advance());
                return new Token(TokenType.TEXT_BLOCK, sb.toString(), startLine, startCol);
            }
        }
        return new Token(TokenType.ERROR, sb.toString(), startLine, startCol);
    }

    private Token character(int startLine, int startCol) {
        StringBuilder sb = new StringBuilder("'");
        while (!isAtEnd() && peek() != '\n') {
            char c = advance();
            sb.append(c);
            if (c == '\\' && !isAtEnd()) sb.append(advance());
            if (peek() == '\'') {
                sb.append(advance());
                return new Token(TokenType.CHAR_LITERAL, sb.toString(), startLine, startCol);
            }
        }
        return new Token(TokenType.ERROR, sb.toString(), startLine, startCol);
    }

    private Token token(TokenType type, int startLine, int startCol) {
        return new Token(type, type.name(), startLine, startCol);
    }

    private boolean isDigitLike(char c) {
        return Character.isLetterOrDigit(c) || c == '_';
    }

    private boolean isAtEnd() {
        return pos >= source.length();
    }

    private char peek() {
        return isAtEnd() ? '\0' : source.charAt(pos);
    }

    private char peekNext() {
        return pos + 1 >= source.length() ? '\0' : source.charAt(pos + 1);
    }

    private boolean match(char expected) {
        if (peek() != expected) return false;
        advance();
        return true;
    }

    private char advance() {
        char c = source.charAt(pos++);
        if (c == '\n') {
            line++;
            column = 1;
        } else {
            column++;
        }
        return c;
    }
}
