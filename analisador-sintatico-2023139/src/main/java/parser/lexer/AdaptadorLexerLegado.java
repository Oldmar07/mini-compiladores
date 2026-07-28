package parser.lexer;

import compilador.EntradaTabela;
import compilador.TokenTipo;

import java.util.ArrayList;
import java.util.List;

public class AdaptadorLexerLegado implements TokenSource {
    private final List<Token> tokens = new ArrayList<>();
    private int indice;

    public AdaptadorLexerLegado(List<EntradaTabela> tokensLegado) {
        for (int i = 0; i < tokensLegado.size(); i++) {
            EntradaTabela atual = tokensLegado.get(i);
            if (atual.getToken() == TokenTipo.COM_LINHA || atual.getToken() == TokenTipo.COM_BLOCO) continue;

            EntradaTabela proximo = proximoVisivel(tokensLegado, i + 1);
            Token combinado = combinar(atual, proximo);
            if (combinado != null) {
                tokens.add(combinado);
                i = indiceDe(tokensLegado, proximo);
                continue;
            }

            tokens.add(mapear(atual));
        }
    }

    @Override
    public Token proximoToken() {
        if (indice >= tokens.size()) {
            Token ultimo = tokens.isEmpty() ? new Token(TokenType.EOF, "EOF", 1, 1) : tokens.get(tokens.size() - 1);
            return new Token(TokenType.EOF, "EOF", ultimo.linha, ultimo.coluna);
        }
        return tokens.get(indice++);
    }

    private Token combinar(EntradaTabela primeiro, EntradaTabela segundo) {
        if (segundo == null) return null;
        String a = primeiro.getLexema();
        String b = segundo.getLexema();
        String par = a + b;
        switch (par) {
            case "+=": return criarToken(TokenType.PLUS_ASSIGN, par, primeiro);
            case "-=": return criarToken(TokenType.MINUS_ASSIGN, par, primeiro);
            case "*=": return criarToken(TokenType.STAR_ASSIGN, par, primeiro);
            case "/=": return criarToken(TokenType.SLASH_ASSIGN, par, primeiro);
            case "%=": return criarToken(TokenType.PERCENT_ASSIGN, par, primeiro);
            case "++": return criarToken(TokenType.PLUS_PLUS, par, primeiro);
            case "--": return criarToken(TokenType.MINUS_MINUS, par, primeiro);
            case "<<": return criarToken(TokenType.LSHIFT, par, primeiro);
            case ">>": return criarToken(TokenType.RSHIFT, par, primeiro);
            case "->": return criarToken(TokenType.ARROW, par, primeiro);
            case "::": return criarToken(TokenType.DOUBLE_COLON, par, primeiro);
            default: return null;
        }
    }

    private Token mapear(EntradaTabela entrada) {
        String lexema = entrada.getLexema();
        TokenType porPalavraChave = palavraChave(lexema);
        if (porPalavraChave != null) return criarToken(porPalavraChave, lexema, entrada);

        switch (entrada.getToken()) {
            case TokenTipo.IDENTIFICADOR: return criarToken(TokenType.IDENTIFIER, lexema, entrada);
            case TokenTipo.NUMERO_INT:
                if (lexema.endsWith("L") || lexema.endsWith("l")) return criarToken(TokenType.LONG_LITERAL, lexema, entrada);
                return criarToken(TokenType.INT_LITERAL, lexema, entrada);
            case TokenTipo.NUMERO_REAL:
                if (lexema.endsWith("F") || lexema.endsWith("f")) return criarToken(TokenType.FLOAT_LITERAL, lexema, entrada);
                return criarToken(TokenType.DOUBLE_LITERAL, lexema, entrada);
            case TokenTipo.STRING_LIT: return criarToken(TokenType.STRING_LITERAL, lexema, entrada);
            case TokenTipo.CHAR_LIT: return criarToken(TokenType.CHAR_LITERAL, lexema, entrada);
            case TokenTipo.PR_WHILE: return criarToken(TokenType.WHILE, lexema, entrada);
            case TokenTipo.PR_IF: return criarToken(TokenType.IF, lexema, entrada);
            case TokenTipo.PR_ELSE: return criarToken(TokenType.ELSE, lexema, entrada);
            case TokenTipo.PR_FOR: return criarToken(TokenType.FOR, lexema, entrada);
            case TokenTipo.PR_DO: return criarToken(TokenType.DO, lexema, entrada);
            case TokenTipo.PR_RETURN: return criarToken(TokenType.RETURN, lexema, entrada);
            case TokenTipo.PR_INT: return criarToken(TokenType.INT, lexema, entrada);
            case TokenTipo.PR_FLOAT: return criarToken(TokenType.FLOAT, lexema, entrada);
            case TokenTipo.PR_DOUBLE: return criarToken(TokenType.DOUBLE, lexema, entrada);
            case TokenTipo.PR_BOOLEAN: return criarToken(TokenType.BOOLEAN, lexema, entrada);
            case TokenTipo.PR_CHAR: return criarToken(TokenType.CHAR, lexema, entrada);
            case TokenTipo.PR_STRING: return criarToken(TokenType.IDENTIFIER, lexema, entrada);
            case TokenTipo.PR_VOID: return criarToken(TokenType.VOID, lexema, entrada);
            case TokenTipo.PR_CLASS: return criarToken(TokenType.CLASS, lexema, entrada);
            case TokenTipo.PR_PUBLIC: return criarToken(TokenType.PUBLIC, lexema, entrada);
            case TokenTipo.PR_PRIVATE: return criarToken(TokenType.PRIVATE, lexema, entrada);
            case TokenTipo.PR_STATIC: return criarToken(TokenType.STATIC, lexema, entrada);
            case TokenTipo.PR_NEW: return criarToken(TokenType.NEW, lexema, entrada);
            case TokenTipo.PR_TRUE:
            case TokenTipo.PR_FALSE: return criarToken(TokenType.BOOLEAN_LITERAL, lexema, entrada);
            case TokenTipo.PR_NULL: return criarToken(TokenType.NULL_LITERAL, lexema, entrada);
            case TokenTipo.PR_IMPORT: return criarToken(TokenType.IMPORT, lexema, entrada);
            case TokenTipo.PR_PACKAGE: return criarToken(TokenType.PACKAGE, lexema, entrada);
            case TokenTipo.MAIS: return criarToken(TokenType.PLUS, lexema, entrada);
            case TokenTipo.MENOS: return criarToken(TokenType.MINUS, lexema, entrada);
            case TokenTipo.MULT: return criarToken(TokenType.STAR, lexema, entrada);
            case TokenTipo.DIV: return criarToken(TokenType.SLASH, lexema, entrada);
            case TokenTipo.MOD: return criarToken(TokenType.PERCENT, lexema, entrada);
            case TokenTipo.ATRIB: return criarToken(TokenType.ASSIGN, lexema, entrada);
            case TokenTipo.IGUAL: return criarToken(TokenType.EQ, lexema, entrada);
            case TokenTipo.DIFERENTE: return criarToken(TokenType.NEQ, lexema, entrada);
            case TokenTipo.MENOR: return criarToken(TokenType.LT, lexema, entrada);
            case TokenTipo.MENOR_IGUAL: return criarToken(TokenType.LEQ, lexema, entrada);
            case TokenTipo.MAIOR: return criarToken(TokenType.GT, lexema, entrada);
            case TokenTipo.MAIOR_IGUAL: return criarToken(TokenType.GEQ, lexema, entrada);
            case TokenTipo.E_LOGICO: return criarToken(TokenType.AND, lexema, entrada);
            case TokenTipo.OU_LOGICO: return criarToken(TokenType.OR, lexema, entrada);
            case TokenTipo.NEGACAO: return criarToken(TokenType.NOT, lexema, entrada);
            case TokenTipo.ABRE_PAR: return criarToken(TokenType.LPAREN, lexema, entrada);
            case TokenTipo.FECHA_PAR: return criarToken(TokenType.RPAREN, lexema, entrada);
            case TokenTipo.ABRE_CHAVE: return criarToken(TokenType.LBRACE, lexema, entrada);
            case TokenTipo.FECHA_CHAVE: return criarToken(TokenType.RBRACE, lexema, entrada);
            case TokenTipo.ABRE_COL: return criarToken(TokenType.LBRACKET, lexema, entrada);
            case TokenTipo.FECHA_COL: return criarToken(TokenType.RBRACKET, lexema, entrada);
            case TokenTipo.PONTO_VIRGULA: return criarToken(TokenType.SEMICOLON, lexema, entrada);
            case TokenTipo.VIRGULA: return criarToken(TokenType.COMMA, lexema, entrada);
            case TokenTipo.DOIS_PONTOS: return criarToken(TokenType.COLON, lexema, entrada);
            case TokenTipo.PONTO: return criarToken(TokenType.DOT, lexema, entrada);
            case TokenTipo.ANOTACAO: return criarToken(TokenType.AT, lexema, entrada);
            case TokenTipo.EOF: return criarToken(TokenType.EOF, lexema, entrada);
            default:
                if ("&".equals(lexema)) return criarToken(TokenType.AMP, lexema, entrada);
                if ("|".equals(lexema)) return criarToken(TokenType.PIPE, lexema, entrada);
                if ("^".equals(lexema)) return criarToken(TokenType.CARET, lexema, entrada);
                if ("~".equals(lexema)) return criarToken(TokenType.TILDE, lexema, entrada);
                return criarToken(TokenType.ERROR, lexema, entrada);
        }
    }

    private TokenType palavraChave(String lexema) {
        switch (lexema) {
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

    private EntradaTabela proximoVisivel(List<EntradaTabela> entradas, int inicio) {
        for (int i = inicio; i < entradas.size(); i++) {
            EntradaTabela entrada = entradas.get(i);
            if (entrada.getToken() != TokenTipo.COM_LINHA && entrada.getToken() != TokenTipo.COM_BLOCO) return entrada;
        }
        return null;
    }

    private int indiceDe(List<EntradaTabela> entradas, EntradaTabela alvo) {
        for (int i = 0; i < entradas.size(); i++) if (entradas.get(i) == alvo) return i;
        return -1;
    }

    private Token criarToken(TokenType tipo, String lexema, EntradaTabela entrada) {
        return new Token(tipo, lexema, entrada.getLinha(), 1);
    }
}
