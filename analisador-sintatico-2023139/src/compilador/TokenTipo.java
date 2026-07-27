package compilador;

public final class TokenTipo {

    private TokenTipo() {}

    
    public static final int IDENTIFICADOR  = 1;
    public static final int NUMERO_INT     = 2;
    public static final int NUMERO_REAL    = 3;
    public static final int STRING_LIT     = 4;
    public static final int CHAR_LIT       = 5;

    
    public static final int PR_WHILE       = 10;
    public static final int PR_IF          = 11;
    public static final int PR_ELSE        = 12;
    public static final int PR_FOR         = 13;
    public static final int PR_DO          = 14;
    public static final int PR_RETURN      = 15;
    public static final int PR_INT         = 16;
    public static final int PR_FLOAT       = 17;
    public static final int PR_DOUBLE      = 18;
    public static final int PR_BOOLEAN     = 19;
    public static final int PR_CHAR        = 20;
    public static final int PR_STRING      = 21;
    public static final int PR_VOID        = 22;
    public static final int PR_CLASS       = 23;
    public static final int PR_PUBLIC      = 24;
    public static final int PR_PRIVATE     = 25;
    public static final int PR_STATIC      = 26;
    public static final int PR_NEW         = 27;
    public static final int PR_TRUE        = 28;
    public static final int PR_FALSE       = 29;
    public static final int PR_NULL        = 30;
    public static final int PR_IMPORT      = 31;
    public static final int PR_PACKAGE     = 32;

    
    public static final int MAIS           = 40;
    public static final int MENOS          = 41;
    public static final int MULT           = 42;
    public static final int DIV            = 43;
    public static final int MOD            = 44;

    
    public static final int ATRIB          = 50;
    public static final int IGUAL          = 51;
    public static final int DIFERENTE      = 52;
    public static final int MENOR          = 53;
    public static final int MENOR_IGUAL    = 54;
    public static final int MAIOR          = 55;
    public static final int MAIOR_IGUAL    = 56;

    
    public static final int E_LOGICO       = 60;
    public static final int OU_LOGICO      = 61;
    public static final int NEGACAO        = 62;

    
    public static final int ABRE_PAR       = 70;
    public static final int FECHA_PAR      = 71;
    public static final int ABRE_CHAVE     = 72;
    public static final int FECHA_CHAVE    = 73;
    public static final int ABRE_COL       = 74;
    public static final int FECHA_COL      = 75;
    public static final int PONTO_VIRGULA  = 76;
    public static final int VIRGULA        = 77;
    public static final int DOIS_PONTOS    = 78;
    public static final int PONTO          = 79;

    
    public static final int ANOTACAO       = 80;
    public static final int COM_LINHA      = 90;
    public static final int COM_BLOCO      = 91;

    
    public static final int EOF            = 99;
    public static final int ERRO           = 100;

    public static String nome(int codigoRecebido) {
        switch (codigoRecebido) {
            case IDENTIFICADOR:  return "IDENTIFICADOR";
            case NUMERO_INT:     return "NUMERO_INT";
            case NUMERO_REAL:    return "NUMERO_REAL";
            case STRING_LIT:     return "STRING_LIT";
            case CHAR_LIT:       return "CHAR_LIT";
            case PR_WHILE:       return "PR_while";
            case PR_IF:          return "PR_if";
            case PR_ELSE:        return "PR_else";
            case PR_FOR:         return "PR_for";
            case PR_DO:          return "PR_do";
            case PR_RETURN:      return "PR_return";
            case PR_INT:         return "PR_int";
            case PR_FLOAT:       return "PR_float";
            case PR_DOUBLE:      return "PR_double";
            case PR_BOOLEAN:     return "PR_boolean";
            case PR_CHAR:        return "PR_char";
            case PR_STRING:      return "PR_String";
            case PR_VOID:        return "PR_void";
            case PR_CLASS:       return "PR_class";
            case PR_PUBLIC:      return "PR_public";
            case PR_PRIVATE:     return "PR_private";
            case PR_STATIC:      return "PR_static";
            case PR_NEW:         return "PR_new";
            case PR_TRUE:        return "PR_true";
            case PR_FALSE:       return "PR_false";
            case PR_NULL:        return "PR_null";
            case PR_IMPORT:      return "PR_import";
            case PR_PACKAGE:     return "PR_package";
            case MAIS:           return "MAIS";
            case MENOS:          return "MENOS";
            case MULT:           return "MULT";
            case DIV:            return "DIV";
            case MOD:            return "MOD";
            case ATRIB:          return "ATRIB";
            case IGUAL:          return "IGUAL";
            case DIFERENTE:      return "DIFERENTE";
            case MENOR:          return "MENOR";
            case MENOR_IGUAL:    return "MENOR_IGUAL";
            case MAIOR:          return "MAIOR";
            case MAIOR_IGUAL:    return "MAIOR_IGUAL";
            case E_LOGICO:       return "E_LOGICO";
            case OU_LOGICO:      return "OU_LOGICO";
            case NEGACAO:        return "NEGACAO";
            case ABRE_PAR:       return "ABRE_PAR";
            case FECHA_PAR:      return "FECHA_PAR";
            case ABRE_CHAVE:     return "ABRE_CHAVE";
            case FECHA_CHAVE:    return "FECHA_CHAVE";
            case ABRE_COL:       return "ABRE_COL";
            case FECHA_COL:      return "FECHA_COL";
            case PONTO_VIRGULA:  return "PONTO_VIRGULA";
            case VIRGULA:        return "VIRGULA";
            case DOIS_PONTOS:    return "DOIS_PONTOS";
            case PONTO:          return "PONTO";
            case ANOTACAO:       return "ANOTACAO";
            case COM_LINHA:      return "COM_LINHA";
            case COM_BLOCO:      return "COM_BLOCO";
            case EOF:            return "EOF";
            case ERRO:           return "ERRO";
            default:             return "DESCONHECIDO(" + codigoRecebido + ")";
        }
    }
}
