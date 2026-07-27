package parser.lexer;

import compilador.EntradaTabela;
import compilador.TokenTipo;

import java.util.ArrayList;
import java.util.List;

public class LegacyLexerAdapter implements TokenSource {
    private final List<Token> tokens = new ArrayList<>();
    private int index;

    public LegacyLexerAdapter(List<EntradaTabela> legacyTokens) {
        for (int i = 0; i < legacyTokens.size(); i++) {
            EntradaTabela current = legacyTokens.get(i);
            if (current.getToken() == TokenTipo.COM_LINHA || current.getToken() == TokenTipo.COM_BLOCO) continue;

            EntradaTabela next = nextVisible(legacyTokens, i + 1);
            Token combined = combine(current, next);
            if (combined != null) {
                tokens.add(combined);
                i = indexOf(legacyTokens, next);
                continue;
            }

            tokens.add(map(current));
        }
    }

    @Override
    public Token nextToken() {
        if (index >= tokens.size()) {
            Token last = tokens.isEmpty() ? new Token(TokenType.EOF, "EOF", 1, 1) : tokens.get(tokens.size() - 1);
            return new Token(TokenType.EOF, "EOF", last.line, last.column);
        }
        return tokens.get(index++);
    }

    private Token combine(EntradaTabela first, EntradaTabela second) {
        if (second == null) return null;
        String a = first.getLexema();
        String b = second.getLexema();
        String pair = a + b;
        switch (pair) {
            case "+=": return token(TokenType.PLUS_ASSIGN, pair, first);
            case "-=": return token(TokenType.MINUS_ASSIGN, pair, first);
            case "*=": return token(TokenType.STAR_ASSIGN, pair, first);
            case "/=": return token(TokenType.SLASH_ASSIGN, pair, first);
            case "%=": return token(TokenType.PERCENT_ASSIGN, pair, first);
            case "++": return token(TokenType.PLUS_PLUS, pair, first);
            case "--": return token(TokenType.MINUS_MINUS, pair, first);
            case "<<": return token(TokenType.LSHIFT, pair, first);
            case ">>": return token(TokenType.RSHIFT, pair, first);
            case "->": return token(TokenType.ARROW, pair, first);
            case "::": return token(TokenType.DOUBLE_COLON, pair, first);
            default: return null;
        }
    }

    private Token map(EntradaTabela entry) {
        String lexeme = entry.getLexema();
        TokenType byKeyword = keyword(lexeme);
        if (byKeyword != null) return token(byKeyword, lexeme, entry);

        switch (entry.getToken()) {
            case TokenTipo.IDENTIFICADOR: return token(TokenType.IDENTIFIER, lexeme, entry);
            case TokenTipo.NUMERO_INT:
                if (lexeme.endsWith("L") || lexeme.endsWith("l")) return token(TokenType.LONG_LITERAL, lexeme, entry);
                return token(TokenType.INT_LITERAL, lexeme, entry);
            case TokenTipo.NUMERO_REAL:
                if (lexeme.endsWith("F") || lexeme.endsWith("f")) return token(TokenType.FLOAT_LITERAL, lexeme, entry);
                return token(TokenType.DOUBLE_LITERAL, lexeme, entry);
            case TokenTipo.STRING_LIT: return token(TokenType.STRING_LITERAL, lexeme, entry);
            case TokenTipo.CHAR_LIT: return token(TokenType.CHAR_LITERAL, lexeme, entry);
            case TokenTipo.PR_WHILE: return token(TokenType.WHILE, lexeme, entry);
            case TokenTipo.PR_IF: return token(TokenType.IF, lexeme, entry);
            case TokenTipo.PR_ELSE: return token(TokenType.ELSE, lexeme, entry);
            case TokenTipo.PR_FOR: return token(TokenType.FOR, lexeme, entry);
            case TokenTipo.PR_DO: return token(TokenType.DO, lexeme, entry);
            case TokenTipo.PR_RETURN: return token(TokenType.RETURN, lexeme, entry);
            case TokenTipo.PR_INT: return token(TokenType.INT, lexeme, entry);
            case TokenTipo.PR_FLOAT: return token(TokenType.FLOAT, lexeme, entry);
            case TokenTipo.PR_DOUBLE: return token(TokenType.DOUBLE, lexeme, entry);
            case TokenTipo.PR_BOOLEAN: return token(TokenType.BOOLEAN, lexeme, entry);
            case TokenTipo.PR_CHAR: return token(TokenType.CHAR, lexeme, entry);
            case TokenTipo.PR_STRING: return token(TokenType.IDENTIFIER, lexeme, entry);
            case TokenTipo.PR_VOID: return token(TokenType.VOID, lexeme, entry);
            case TokenTipo.PR_CLASS: return token(TokenType.CLASS, lexeme, entry);
            case TokenTipo.PR_PUBLIC: return token(TokenType.PUBLIC, lexeme, entry);
            case TokenTipo.PR_PRIVATE: return token(TokenType.PRIVATE, lexeme, entry);
            case TokenTipo.PR_STATIC: return token(TokenType.STATIC, lexeme, entry);
            case TokenTipo.PR_NEW: return token(TokenType.NEW, lexeme, entry);
            case TokenTipo.PR_TRUE:
            case TokenTipo.PR_FALSE: return token(TokenType.BOOLEAN_LITERAL, lexeme, entry);
            case TokenTipo.PR_NULL: return token(TokenType.NULL_LITERAL, lexeme, entry);
            case TokenTipo.PR_IMPORT: return token(TokenType.IMPORT, lexeme, entry);
            case TokenTipo.PR_PACKAGE: return token(TokenType.PACKAGE, lexeme, entry);
            case TokenTipo.MAIS: return token(TokenType.PLUS, lexeme, entry);
            case TokenTipo.MENOS: return token(TokenType.MINUS, lexeme, entry);
            case TokenTipo.MULT: return token(TokenType.STAR, lexeme, entry);
            case TokenTipo.DIV: return token(TokenType.SLASH, lexeme, entry);
            case TokenTipo.MOD: return token(TokenType.PERCENT, lexeme, entry);
            case TokenTipo.ATRIB: return token(TokenType.ASSIGN, lexeme, entry);
            case TokenTipo.IGUAL: return token(TokenType.EQ, lexeme, entry);
            case TokenTipo.DIFERENTE: return token(TokenType.NEQ, lexeme, entry);
            case TokenTipo.MENOR: return token(TokenType.LT, lexeme, entry);
            case TokenTipo.MENOR_IGUAL: return token(TokenType.LEQ, lexeme, entry);
            case TokenTipo.MAIOR: return token(TokenType.GT, lexeme, entry);
            case TokenTipo.MAIOR_IGUAL: return token(TokenType.GEQ, lexeme, entry);
            case TokenTipo.E_LOGICO: return token(TokenType.AND, lexeme, entry);
            case TokenTipo.OU_LOGICO: return token(TokenType.OR, lexeme, entry);
            case TokenTipo.NEGACAO: return token(TokenType.NOT, lexeme, entry);
            case TokenTipo.ABRE_PAR: return token(TokenType.LPAREN, lexeme, entry);
            case TokenTipo.FECHA_PAR: return token(TokenType.RPAREN, lexeme, entry);
            case TokenTipo.ABRE_CHAVE: return token(TokenType.LBRACE, lexeme, entry);
            case TokenTipo.FECHA_CHAVE: return token(TokenType.RBRACE, lexeme, entry);
            case TokenTipo.ABRE_COL: return token(TokenType.LBRACKET, lexeme, entry);
            case TokenTipo.FECHA_COL: return token(TokenType.RBRACKET, lexeme, entry);
            case TokenTipo.PONTO_VIRGULA: return token(TokenType.SEMICOLON, lexeme, entry);
            case TokenTipo.VIRGULA: return token(TokenType.COMMA, lexeme, entry);
            case TokenTipo.DOIS_PONTOS: return token(TokenType.COLON, lexeme, entry);
            case TokenTipo.PONTO: return token(TokenType.DOT, lexeme, entry);
            case TokenTipo.ANOTACAO: return token(TokenType.AT, lexeme, entry);
            case TokenTipo.EOF: return token(TokenType.EOF, lexeme, entry);
            default:
                if ("&".equals(lexeme)) return token(TokenType.AMP, lexeme, entry);
                if ("|".equals(lexeme)) return token(TokenType.PIPE, lexeme, entry);
                if ("^".equals(lexeme)) return token(TokenType.CARET, lexeme, entry);
                if ("~".equals(lexeme)) return token(TokenType.TILDE, lexeme, entry);
                return token(TokenType.ERROR, lexeme, entry);
        }
    }

    private TokenType keyword(String lexeme) {
        switch (lexeme) {
            case "protected": return TokenType.PROTECTED;
            case "final": return TokenType.FINAL;
            case "abstract": return TokenType.ABSTRACT;
            case "extends": return TokenType.EXTENDS;
            case "implements": return TokenType.IMPLEMENTS;
            case "interface": return TokenType.INTERFACE;
            case "enum": return TokenType.ENUM;
            case "record": return TokenType.RECORD;
            case "break": return TokenType.BREAK;
            case "continue": return TokenType.CONTINUE;
            case "switch": return TokenType.SWITCH;
            case "case": return TokenType.CASE;
            case "default": return TokenType.DEFAULT;
            case "try": return TokenType.TRY;
            case "catch": return TokenType.CATCH;
            case "finally": return TokenType.FINALLY;
            case "throw": return TokenType.THROW;
            case "throws": return TokenType.THROWS;
            case "this": return TokenType.THIS;
            case "super": return TokenType.SUPER;
            case "instanceof": return TokenType.INSTANCEOF;
            case "synchronized": return TokenType.SYNCHRONIZED;
            case "native": return TokenType.NATIVE;
            case "transient": return TokenType.TRANSIENT;
            case "volatile": return TokenType.VOLATILE;
            case "strictfp": return TokenType.STRICTFP;
            case "byte": return TokenType.BYTE;
            case "short": return TokenType.SHORT;
            case "long": return TokenType.LONG;
            default: return null;
        }
    }

    private EntradaTabela nextVisible(List<EntradaTabela> entries, int start) {
        for (int i = start; i < entries.size(); i++) {
            EntradaTabela entry = entries.get(i);
            if (entry.getToken() != TokenTipo.COM_LINHA && entry.getToken() != TokenTipo.COM_BLOCO) return entry;
        }
        return null;
    }

    private int indexOf(List<EntradaTabela> entries, EntradaTabela target) {
        for (int i = 0; i < entries.size(); i++) if (entries.get(i) == target) return i;
        return -1;
    }

    private Token token(TokenType type, String lexeme, EntradaTabela entry) {
        return new Token(type, lexeme, entry.getLinha(), 1);
    }
}
