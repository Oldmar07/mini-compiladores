package compilador;

import java.util.ArrayList;
import java.util.List;

public class AnalisadorLexico {

    private final List<EntradaTabela> registroTokens;

    private final String codigoFonte;
    private int          cursorLexico;
    private int          linhaLida;
    private boolean      voltouChar;
    private char         ultimoChar;

    public AnalisadorLexico(String codigoFonte) {
        this.codigoFonte         = codigoFonte;
        this.cursorLexico           = 0;
        this.linhaLida         = 1;
        this.voltouChar        = false;
        this.registroTokens = new ArrayList<>();
    }

    private char lerCaractere() {
        if (voltouChar) {
            voltouChar = false;
            if (ultimoChar == '\n') linhaLida++;
            return ultimoChar;
        }
        if (cursorLexico >= codigoFonte.length()) {
            ultimoChar = '\0';
            return '\0';
        }
        ultimoChar = codigoFonte.charAt(cursorLexico);
        cursorLexico++;
        if (ultimoChar == '\n') linhaLida++;
        return ultimoChar;
    }

    private void voltaCaractere() {
        voltouChar = true;
        if (ultimoChar == '\n') linhaLida--;
    }

    private void gravarTokenLexema(String lexemaBruto, int codigoToken) {
        registroTokens.add(new EntradaTabela(lexemaBruto, codigoToken, linhaLida));
    }

    public int analex() {

        StringBuilder lexemaBruto = new StringBuilder();
        int estadoAfd = 0; 

        while (true) {
            char letraAtual = lerCaractere();

            switch (estadoAfd) {

            case 0:
                if (letraAtual == ' ' || letraAtual == '\t' || letraAtual == '\r' || letraAtual == '\n') {
                    break;
                }

                if (letraAtual == '\0') {
                    gravarTokenLexema("EOF", TokenTipo.EOF);
                    return TokenTipo.EOF;
                }

                if (Character.isLetter(letraAtual) || letraAtual == '_') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 1;
                    break;
                }

                if (Character.isDigit(letraAtual)) {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 3;
                    break;
                }

                if (letraAtual == '"') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 32;
                    break;
                }

                if (letraAtual == '\'') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 39;
                    break;
                }

                if (letraAtual == '=') { lexemaBruto.append(letraAtual); estadoAfd =  6; break; }
                if (letraAtual == '<') { lexemaBruto.append(letraAtual); estadoAfd =  7; break; }
                if (letraAtual == '>') { lexemaBruto.append(letraAtual); estadoAfd =  8; break; }
                if (letraAtual == '!') { lexemaBruto.append(letraAtual); estadoAfd =  9; break; }
                if (letraAtual == '&') { lexemaBruto.append(letraAtual); estadoAfd = 10; break; }
                if (letraAtual == '|') { lexemaBruto.append(letraAtual); estadoAfd = 11; break; }
                if (letraAtual == '+') { lexemaBruto.append(letraAtual); estadoAfd = 12; break; }
                if (letraAtual == '-') { lexemaBruto.append(letraAtual); estadoAfd = 13; break; }
                if (letraAtual == '*') { lexemaBruto.append(letraAtual); estadoAfd = 14; break; }
                if (letraAtual == '%') { lexemaBruto.append(letraAtual); estadoAfd = 15; break; }
                if (letraAtual == '/') { lexemaBruto.append(letraAtual); estadoAfd = 16; break; }
                if (letraAtual == '@') { lexemaBruto.append(letraAtual); estadoAfd = 53; break; }

                if (letraAtual == '(') { gravarTokenLexema("(", TokenTipo.ABRE_PAR);      return TokenTipo.ABRE_PAR;     }
                if (letraAtual == ')') { gravarTokenLexema(")", TokenTipo.FECHA_PAR);     return TokenTipo.FECHA_PAR;    }
                if (letraAtual == '{') { gravarTokenLexema("{", TokenTipo.ABRE_CHAVE);    return TokenTipo.ABRE_CHAVE;   }
                if (letraAtual == '}') { gravarTokenLexema("}", TokenTipo.FECHA_CHAVE);   return TokenTipo.FECHA_CHAVE;  }
                if (letraAtual == '[') { gravarTokenLexema("[", TokenTipo.ABRE_COL);      return TokenTipo.ABRE_COL;     }
                if (letraAtual == ']') { gravarTokenLexema("]", TokenTipo.FECHA_COL);     return TokenTipo.FECHA_COL;    }
                if (letraAtual == ';') { gravarTokenLexema(";", TokenTipo.PONTO_VIRGULA); return TokenTipo.PONTO_VIRGULA; }
                if (letraAtual == ',') { gravarTokenLexema(",", TokenTipo.VIRGULA);       return TokenTipo.VIRGULA;      }
                if (letraAtual == ':') { gravarTokenLexema(":", TokenTipo.DOIS_PONTOS);   return TokenTipo.DOIS_PONTOS;  }
                if (letraAtual == '.') { gravarTokenLexema(".", TokenTipo.PONTO);         return TokenTipo.PONTO;        }

                gravarTokenLexema(String.valueOf(letraAtual), TokenTipo.ERRO);
                return TokenTipo.ERRO;

            case 1:
                if (Character.isLetterOrDigit(letraAtual) || letraAtual == '_') {
                    lexemaBruto.append(letraAtual);
                } else {
                    voltaCaractere();
                    String palavraLida = lexemaBruto.toString();
                    int codigoToken = tokenPalavraReservada(palavraLida);
                    gravarTokenLexema(palavraLida, codigoToken);
                    return codigoToken;
                }
                break;

            case 2: {
                String palavraLida = lexemaBruto.toString();
                int codigoToken = tokenPalavraReservada(palavraLida);
                gravarTokenLexema(palavraLida, codigoToken);
                return codigoToken;
            }

            case 3:
                if (Character.isDigit(letraAtual)) {
                    lexemaBruto.append(letraAtual);
                } else if (letraAtual == '.') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 4;
                } else {
                    voltaCaractere();
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.NUMERO_INT);
                    return TokenTipo.NUMERO_INT;
                }
                break;

            case 4:
                if (Character.isDigit(letraAtual)) {
                    lexemaBruto.append(letraAtual);
                } else {
                    voltaCaractere();
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.NUMERO_REAL);
                    return TokenTipo.NUMERO_REAL;
                }
                break;

            case 6:
                if (letraAtual == '=') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema("==", TokenTipo.IGUAL);
                    return TokenTipo.IGUAL;
                } else {
                    voltaCaractere();
                    gravarTokenLexema("=", TokenTipo.ATRIB);
                    return TokenTipo.ATRIB;
                }

            case 7:
                if (letraAtual == '=') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema("<=", TokenTipo.MENOR_IGUAL);
                    return TokenTipo.MENOR_IGUAL;
                } else {
                    voltaCaractere();
                    gravarTokenLexema("<", TokenTipo.MENOR);
                    return TokenTipo.MENOR;
                }

            case 8:
                if (letraAtual == '=') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema(">=", TokenTipo.MAIOR_IGUAL);
                    return TokenTipo.MAIOR_IGUAL;
                } else {
                    voltaCaractere();
                    gravarTokenLexema(">", TokenTipo.MAIOR);
                    return TokenTipo.MAIOR;
                }

            case 9:
                if (letraAtual == '=') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema("!=", TokenTipo.DIFERENTE);
                    return TokenTipo.DIFERENTE;
                } else {
                    voltaCaractere();
                    gravarTokenLexema("!", TokenTipo.NEGACAO);
                    return TokenTipo.NEGACAO;
                }

            case 10:
                if (letraAtual == '&') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema("&&", TokenTipo.E_LOGICO);
                    return TokenTipo.E_LOGICO;
                } else {
                    voltaCaractere();
                    gravarTokenLexema("&", TokenTipo.ERRO);
                    return TokenTipo.ERRO;
                }

            case 11:
                if (letraAtual == '|') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema("||", TokenTipo.OU_LOGICO);
                    return TokenTipo.OU_LOGICO;
                } else {
                    voltaCaractere();
                    gravarTokenLexema("|", TokenTipo.ERRO);
                    return TokenTipo.ERRO;
                }

            case 12:
                voltaCaractere();
                gravarTokenLexema("+", TokenTipo.MAIS);
                return TokenTipo.MAIS;

            case 13:
                voltaCaractere();
                gravarTokenLexema("-", TokenTipo.MENOS);
                return TokenTipo.MENOS;

            case 14:
                voltaCaractere();
                gravarTokenLexema("*", TokenTipo.MULT);
                return TokenTipo.MULT;

            case 15:
                voltaCaractere();
                gravarTokenLexema("%", TokenTipo.MOD);
                return TokenTipo.MOD;

            case 16:
                if (letraAtual == '/') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 43; 
                } else if (letraAtual == '*') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 47; 
                } else {
                    voltaCaractere();
                    gravarTokenLexema("/", TokenTipo.DIV);
                    return TokenTipo.DIV;
                }
                break;

            case 32:
                if (letraAtual == '\\') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 33;
                } else if (letraAtual == '"') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.STRING_LIT);
                    return TokenTipo.STRING_LIT;
                } else if (letraAtual == '\0' || letraAtual == '\n') {
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.ERRO);
                    return TokenTipo.ERRO;
                } else {
                    lexemaBruto.append(letraAtual);
                }
                break;

            case 33:
                lexemaBruto.append(letraAtual);
                estadoAfd = 32;
                break;

            case 39:
                if (letraAtual == '\\') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 40;
                } else if (letraAtual == '\'' || letraAtual == '\0') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.ERRO);
                    return TokenTipo.ERRO;
                } else {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 41;
                }
                break;

            case 40:
                lexemaBruto.append(letraAtual);
                estadoAfd = 41;
                break;

            case 41:
                if (letraAtual == '\'') {
                    lexemaBruto.append(letraAtual);
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.CHAR_LIT);
                    return TokenTipo.CHAR_LIT;
                } else {
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.ERRO);
                    return TokenTipo.ERRO;
                }

            case 43:
                if (letraAtual == '\n' || letraAtual == '\0') {
                    if (letraAtual == '\n') voltaCaractere();
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.COM_LINHA);
                    return TokenTipo.COM_LINHA;
                } else {
                    lexemaBruto.append(letraAtual);
                }
                break;

            case 47:
                if (letraAtual == '\0') {
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.ERRO);
                    return TokenTipo.ERRO;
                }
                lexemaBruto.append(letraAtual);
                if (letraAtual == '*') estadoAfd = 48;
                break;

            case 48:
                lexemaBruto.append(letraAtual);
                if (letraAtual == '/') {
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.COM_BLOCO);
                    return TokenTipo.COM_BLOCO;
                } else if (letraAtual == '*') {
                   
                } else {
                    estadoAfd = 47;
                }
                break;

            case 53:
                if (Character.isLetter(letraAtual) || letraAtual == '_') {
                    lexemaBruto.append(letraAtual);
                    estadoAfd = 54;
                } else {
                    voltaCaractere();
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.ERRO);
                    return TokenTipo.ERRO;
                }
                break;

            case 54:
                if (Character.isLetterOrDigit(letraAtual) || letraAtual == '_') {
                    lexemaBruto.append(letraAtual);
                } else {
                    voltaCaractere();
                    gravarTokenLexema(lexemaBruto.toString(), TokenTipo.ANOTACAO);
                    return TokenTipo.ANOTACAO;
                }
                break;

            case 55:
                gravarTokenLexema(lexemaBruto.toString(), TokenTipo.ANOTACAO);
                return TokenTipo.ANOTACAO;

            } 
        }
    } 

    private int tokenPalavraReservada(String palavraLida) {
        switch (palavraLida) {
            case "while":   return TokenTipo.PR_WHILE;
            case "if":      return TokenTipo.PR_IF;
            case "else":    return TokenTipo.PR_ELSE;
            case "for":     return TokenTipo.PR_FOR;
            case "do":      return TokenTipo.PR_DO;
            case "return":  return TokenTipo.PR_RETURN;
            case "int":     return TokenTipo.PR_INT;
            case "float":   return TokenTipo.PR_FLOAT;
            case "double":  return TokenTipo.PR_DOUBLE;
            case "boolean": return TokenTipo.PR_BOOLEAN;
            case "char":    return TokenTipo.PR_CHAR;
            case "String":  return TokenTipo.PR_STRING;
            case "void":    return TokenTipo.PR_VOID;
            case "class":   return TokenTipo.PR_CLASS;
            case "public":  return TokenTipo.PR_PUBLIC;
            case "private": return TokenTipo.PR_PRIVATE;
            case "static":  return TokenTipo.PR_STATIC;
            case "new":     return TokenTipo.PR_NEW;
            case "true":    return TokenTipo.PR_TRUE;
            case "false":   return TokenTipo.PR_FALSE;
            case "null":    return TokenTipo.PR_NULL;
            case "import":  return TokenTipo.PR_IMPORT;
            case "package": return TokenTipo.PR_PACKAGE;
            default:        return TokenTipo.IDENTIFICADOR;
        }
    }

    public void tokenizarTudo() {
        int codigoToken;
        do {
            codigoToken = analex();
        } while (codigoToken != TokenTipo.EOF);
    }

    public List<EntradaTabela> getTabelaSimbolos() {
        return registroTokens;
    }
}
