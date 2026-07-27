package compilador;

import java.util.List;

public class AnalisadorSintático {

    private final List<EntradaTabela> filaTokens;
    private int cursorSintatico;
    private StringBuilder blocoErros;
    private int totalErros;

    public AnalisadorSintático(List<EntradaTabela> filaTokens) {
        this.filaTokens = filaTokens;
        this.cursorSintatico = 0;
        this.blocoErros = new StringBuilder();
        this.totalErros = 0;
    }

    

    

    private EntradaTabela tokenAtual() {
        pularTokensIgnorados();
        if (cursorSintatico < filaTokens.size()) {
            return filaTokens.get(cursorSintatico);
        }
        return null;
    }

    private void pularTokensIgnorados() {
        while (cursorSintatico < filaTokens.size()
                && (filaTokens.get(cursorSintatico).getToken() == TokenTipo.COM_LINHA
                || filaTokens.get(cursorSintatico).getToken() == TokenTipo.COM_BLOCO)) {
            cursorSintatico++;
        }
    }

    private int proximoTipo() {
        int olheiro = cursorSintatico + 1;
        while (olheiro < filaTokens.size()
                && (filaTokens.get(olheiro).getToken() == TokenTipo.COM_LINHA
                || filaTokens.get(olheiro).getToken() == TokenTipo.COM_BLOCO)) {
            olheiro++;
        }
        return olheiro < filaTokens.size() ? filaTokens.get(olheiro).getToken() : TokenTipo.EOF;
    }

    

    private int tipoAtual() {
        EntradaTabela tokenDaVez = tokenAtual();
        return tokenDaVez != null ? tokenDaVez.getToken() : TokenTipo.EOF;
    }

    

    private EntradaTabela consumir() {
        EntradaTabela tokenDaVez = tokenAtual();
        cursorSintatico++;
        return tokenDaVez;
    }

    

    private boolean verificar(int tipoLido) {
        if (tipoAtual() == tipoLido) {
            consumir();
            return true;
        }
        return false;
    }

    

    private boolean exigir(int tipoLido, String esperado) {
        if (tipoAtual() == tipoLido) {
            consumir();
            return true;
        }

        EntradaTabela tokenDaVez = tokenAtual();
        String fraseErro = String.format(
            "ERRO na linha %d: Esperado '%s', mas encontrado '%s' (%s)",
            tokenDaVez != null ? tokenDaVez.getLinha() : "?",
            esperado,
            tokenDaVez != null ? tokenDaVez.getLexema() : "EOF",
            tokenDaVez != null ? TokenTipo.nome(tokenDaVez.getToken()) : "EOF"
        );

        blocoErros.append(fraseErro).append("\n");
        totalErros++;
        return false;
    }

    

    private void erro(String textoErro) {
        EntradaTabela tokenDaVez = tokenAtual();
        String fraseErro = String.format(
            "ERRO na linha %d: %s",
            tokenDaVez != null ? tokenDaVez.getLinha() : "?",
            textoErro
        );

        blocoErros.append(fraseErro).append("\n");
        totalErros++;
    }

    

    

    public boolean analisar() {
        int passosDados = 0;
        
        while (tipoAtual() != TokenTipo.EOF) {
            int cursorAnterior = cursorSintatico;
            
            try {
                if (!analisarDeclaracaoOuComando()) {
                    
                    while (tipoAtual() != TokenTipo.EOF 
                            && tipoAtual() != TokenTipo.PONTO_VIRGULA
                            && tipoAtual() != TokenTipo.FECHA_CHAVE) {
                        consumir();
                    }
                    if (tipoAtual() == TokenTipo.PONTO_VIRGULA 
                            || tipoAtual() == TokenTipo.FECHA_CHAVE) {
                        consumir();
                    }
                }
            } catch (Exception entradaLida) {
                
                consumir();
            }
            
            
            if (cursorSintatico == cursorAnterior) {
                consumir();
            }
            
            passosDados++;
            if (passosDados > filaTokens.size() * 2) {
                erro("Limite de iterações excedido - possível loop infinito");
                break;
            }
        }

        return totalErros == 0;
    }

    

    private boolean analisarDeclaracaoOuComando() {
        int tipoLido = tipoAtual();

        
        if (tipoLido == TokenTipo.ANOTACAO) {
            while (tipoAtual() == TokenTipo.ANOTACAO) {
                consumir();
            }
            
            return analisarDeclaracaoOuComando();
        }

        
        if (tipoLido == TokenTipo.PR_CLASS || tipoLido == TokenTipo.PR_PUBLIC) {
            return analisarDeclaracaoClasse();
        }

        
        if (ehTipoPrimitivo(tipoLido) || tipoLido == TokenTipo.IDENTIFICADOR) {
            return analisarDeclaracaoVarOuFuncao();
        }

        
        if (tipoLido == TokenTipo.PR_IMPORT || tipoLido == TokenTipo.PR_PACKAGE) {
            
            while (tipoAtual() != TokenTipo.PONTO_VIRGULA && tipoAtual() != TokenTipo.EOF) {
                consumir();
            }
            if (tipoAtual() == TokenTipo.PONTO_VIRGULA) {
                consumir();
            }
            return true;
        }

        
        erro("Esperado declaração de classe, tipo ou comando válido, encontrado: " + TokenTipo.nome(tipoLido));
        return false;
    }

    

    private boolean ehTipoPrimitivo(int tipoLido) {
        return tipoLido == TokenTipo.PR_INT
                || tipoLido == TokenTipo.PR_FLOAT
                || tipoLido == TokenTipo.PR_DOUBLE
                || tipoLido == TokenTipo.PR_BOOLEAN
                || tipoLido == TokenTipo.PR_CHAR
                || tipoLido == TokenTipo.PR_STRING
                || tipoLido == TokenTipo.PR_VOID;
    }

    private boolean ehTipoDeVariavel(int tipoLido) {
        return ehTipoPrimitivo(tipoLido) && tipoLido != TokenTipo.PR_VOID;
    }

    

    private boolean analisarDeclaracaoClasse() {
        

        if (tipoAtual() == TokenTipo.PR_PUBLIC) {
            consumir();
        }

        if (!exigir(TokenTipo.PR_CLASS, "class")) {
            return false;
        }

        if (tipoAtual() != TokenTipo.IDENTIFICADOR) {
            erro("Esperado identificador para rotuloToken da classe");
            return false;
        }

        String classeAberta = tokenAtual().getLexema();
        consumir();

        if (!exigir(TokenTipo.ABRE_CHAVE, "{")) {
            return false;
        }

        
        while (tipoAtual() != TokenTipo.FECHA_CHAVE && tipoAtual() != TokenTipo.EOF) {
            int cursorAnterior = cursorSintatico;
            analisarMemberClasse(classeAberta);
            
            
            if (cursorSintatico == cursorAnterior) {
                consumir();
            }
        }

        if (!exigir(TokenTipo.FECHA_CHAVE, "}")) {
            return false;
        }

        return true;
    }

    

    private void analisarMemberClasse(String classeAberta) {
        
        while (tipoAtual() == TokenTipo.ANOTACAO) {
            consumir();
        }

        
        while (tipoAtual() == TokenTipo.PR_PUBLIC 
            || tipoAtual() == TokenTipo.PR_PRIVATE 
            || tipoAtual() == TokenTipo.PR_STATIC) {
            consumir();
        }

        
        while (tipoAtual() == TokenTipo.IDENTIFICADOR 
            && (tokenAtual().getLexema().equals("final") 
                || tokenAtual().getLexema().equals("abstract") 
                || tokenAtual().getLexema().equals("synchronized"))) {
            consumir();
        }

        
        if (tipoAtual() == TokenTipo.FECHA_CHAVE) {
            return;
        }

        
        if (tipoAtual() == TokenTipo.IDENTIFICADOR 
                && tokenAtual().getLexema().equals(classeAberta)) {
            
            consumir();
            if (tipoAtual() == TokenTipo.ABRE_PAR) {
                analisarDeclaracaoFuncao();
            }
            return;
        }

        
        if (!ehTipoPrimitivo(tipoAtual()) && tipoAtual() != TokenTipo.IDENTIFICADOR) {
            erro("Esperado tipo de campo ou método em classe, encontrado: " + TokenTipo.nome(tipoAtual()));
            
            while (tipoAtual() != TokenTipo.FECHA_CHAVE 
                    && tipoAtual() != TokenTipo.EOF 
                    && tipoAtual() != TokenTipo.PONTO_VIRGULA) {
                consumir();
            }
            if (tipoAtual() == TokenTipo.PONTO_VIRGULA) {
                consumir();
            }
            return;
        }

        
        analisarDeclaracaoVarOuFuncao();
    }

    

    private boolean analisarDeclaracaoVarOuFuncao() {
        
        

        
        if (!ehTipoPrimitivo(tipoAtual())) {
            if (tipoAtual() != TokenTipo.IDENTIFICADOR) {
                erro("Esperado tipo primitivo ou identificador de classe, encontrado: " + TokenTipo.nome(tipoAtual()));
                return false;
            }
        }
        
        consumir();

        
        if (tipoAtual() != TokenTipo.IDENTIFICADOR) {
            erro("Esperado identificador após tipo");
            return false;
        }
        
        String nomeDeclarado = tokenAtual().getLexema();
        consumir();

        
        if (tipoAtual() == TokenTipo.ABRE_PAR) {
            
            return analisarDeclaracaoFuncao();
        } else {
            
            return analisarDeclaracaoVariavel();
        }
    }

    

    private boolean analisarDeclaracaoFuncao() {
        if (!exigir(TokenTipo.ABRE_PAR, "(")) {
            return false;
        }

        
        if (tipoAtual() != TokenTipo.FECHA_PAR) {
            do {
                if (!analisarParametro()) {
                    return false;
                }
            } while (verificar(TokenTipo.VIRGULA));
        }

        if (!exigir(TokenTipo.FECHA_PAR, ")")) {
            return false;
        }

        
        if (tipoAtual() == TokenTipo.ABRE_CHAVE) {
            if (!analisarBlocoCodigo()) {
                return false;
            }
        } else {
            
            if (tipoAtual() == TokenTipo.ATRIB) {
                consumir();
                if (!analisarExpressao()) {
                    return false;
                }
            }

            if (!exigir(TokenTipo.PONTO_VIRGULA, ";")) {
                return false;
            }
        }

        return true;
    }

    

    private boolean analisarParametro() {
        if (!ehTipoPrimitivo(tipoAtual())) {
            erro("Esperado tipo de parâmetro");
            return false;
        }
        consumir();

        if (!exigir(TokenTipo.IDENTIFICADOR, "identificador de parâmetro")) {
            return false;
        }

        return true;
    }

    

    private boolean analisarDeclaracaoVariavel() {
        
        if (tipoAtual() == TokenTipo.ATRIB) {
            consumir();
            if (!analisarExpressao()) {
                return false;
            }
        }

        if (!exigir(TokenTipo.PONTO_VIRGULA, ";")) {
            return false;
        }

        return true;
    }

    

    

    private boolean analisarBlocoCodigo() {
        if (!exigir(TokenTipo.ABRE_CHAVE, "{")) {
            return false;
        }

        while (tipoAtual() != TokenTipo.FECHA_CHAVE && tipoAtual() != TokenTipo.EOF) {
            if (!analisarComando()) {
                consumir();
            }
        }

        if (!exigir(TokenTipo.FECHA_CHAVE, "}")) {
            return false;
        }

        return true;
    }

    

    private boolean analisarComando() {
        int tipoLido = tipoAtual();

        switch (tipoLido) {
            case TokenTipo.PR_IF:
                return analisarIf();

            case TokenTipo.PR_WHILE:
                return analisarWhile();

            case TokenTipo.PR_FOR:
                return analisarFor();

            case TokenTipo.PR_DO:
                return analisarDoWhile();

            case TokenTipo.PR_RETURN:
                return analisarReturn();

            case TokenTipo.ABRE_CHAVE:
                return analisarBlocoCodigo();

            
            case TokenTipo.PR_INT:
            case TokenTipo.PR_FLOAT:
            case TokenTipo.PR_DOUBLE:
            case TokenTipo.PR_BOOLEAN:
            case TokenTipo.PR_CHAR:
            case TokenTipo.PR_STRING:
                return analisarDeclaracaoVarOuFuncao();

            
            case TokenTipo.IDENTIFICADOR:
                if (proximoTipo() == TokenTipo.IDENTIFICADOR) {
                    return analisarDeclaracaoVarOuFuncao();
                }
                return analisarComandoExpressao();

            case TokenTipo.PONTO_VIRGULA:
                
                consumir();
                return true;

            default:
                erro("Comando inválido: " + TokenTipo.nome(tipoLido));
                return false;
        }
    }

    

    private boolean analisarIf() {
        if (!exigir(TokenTipo.PR_IF, "if")) {
            return false;
        }

        if (!exigir(TokenTipo.ABRE_PAR, "(")) {
            return false;
        }

        if (!analisarExpressao()) {
            return false;
        }

        if (!exigir(TokenTipo.FECHA_PAR, ")")) {
            return false;
        }

        if (!analisarComando()) {
            return false;
        }

        if (tipoAtual() == TokenTipo.PR_ELSE) {
            consumir();
            if (!analisarComando()) {
                return false;
            }
        }

        return true;
    }

    

    private boolean analisarWhile() {
        if (!exigir(TokenTipo.PR_WHILE, "while")) {
            return false;
        }

        if (!exigir(TokenTipo.ABRE_PAR, "(")) {
            return false;
        }

        if (!analisarExpressao()) {
            return false;
        }

        if (!exigir(TokenTipo.FECHA_PAR, ")")) {
            return false;
        }

        if (!analisarComando()) {
            return false;
        }

        return true;
    }

    

    private boolean analisarFor() {
        if (!exigir(TokenTipo.PR_FOR, "for")) {
            return false;
        }

        if (!exigir(TokenTipo.ABRE_PAR, "(")) {
            return false;
        }

        
        if (tipoAtual() != TokenTipo.PONTO_VIRGULA) {
            if (ehTipoDeVariavel(tipoAtual())
                    || (tipoAtual() == TokenTipo.IDENTIFICADOR && proximoTipo() == TokenTipo.IDENTIFICADOR)) {
                return analisarDeclaracaoVarOuFuncao();
            }
            if (!analisarExpressao()) {
                return false;
            }
            if (!exigir(TokenTipo.PONTO_VIRGULA, ";")) {
                return false;
            }
        } else {
            consumir();
        }

        
        if (tipoAtual() != TokenTipo.PONTO_VIRGULA) {
            if (!analisarExpressao()) {
                return false;
            }
        }

        if (!exigir(TokenTipo.PONTO_VIRGULA, ";")) {
            return false;
        }

        
        if (tipoAtual() != TokenTipo.FECHA_PAR) {
            if (!analisarExpressao()) {
                return false;
            }
        }

        if (!exigir(TokenTipo.FECHA_PAR, ")")) {
            return false;
        }

        if (!analisarComando()) {
            return false;
        }

        return true;
    }

    

    private boolean analisarDoWhile() {
        if (!exigir(TokenTipo.PR_DO, "do")) {
            return false;
        }

        if (!analisarComando()) {
            return false;
        }

        if (!exigir(TokenTipo.PR_WHILE, "while")) {
            return false;
        }

        if (!exigir(TokenTipo.ABRE_PAR, "(")) {
            return false;
        }

        if (!analisarExpressao()) {
            return false;
        }

        if (!exigir(TokenTipo.FECHA_PAR, ")")) {
            return false;
        }

        if (!exigir(TokenTipo.PONTO_VIRGULA, ";")) {
            return false;
        }

        return true;
    }

    

    private boolean analisarReturn() {
        if (!exigir(TokenTipo.PR_RETURN, "return")) {
            return false;
        }

        if (tipoAtual() != TokenTipo.PONTO_VIRGULA) {
            if (!analisarExpressao()) {
                return false;
            }
        }

        if (!exigir(TokenTipo.PONTO_VIRGULA, ";")) {
            return false;
        }

        return true;
    }

    

    private boolean analisarComandoExpressao() {
        if (!analisarExpressao()) {
            return false;
        }

        if (!exigir(TokenTipo.PONTO_VIRGULA, ";")) {
            return false;
        }

        return true;
    }

    

    

    private boolean analisarExpressao() {
        return analisarExpressaoAtribuicao();
    }

    private boolean analisarExpressaoAtribuicao() {
        if (!analisarExprissaoLogicaOu()) {
            return false;
        }

        if (tipoAtual() == TokenTipo.ATRIB) {
            consumir();
            return analisarExpressaoAtribuicao();
        }

        return true;
    }

    

    private boolean analisarExprissaoLogicaOu() {
        if (!analisarExprissaoLogicaE()) {
            return false;
        }

        while (tipoAtual() == TokenTipo.OU_LOGICO) {
            consumir();
            if (!analisarExprissaoLogicaE()) {
                return false;
            }
        }

        return true;
    }

    

    private boolean analisarExprissaoLogicaE() {
        if (!analisarExprissaoIgualdade()) {
            return false;
        }

        while (tipoAtual() == TokenTipo.E_LOGICO) {
            consumir();
            if (!analisarExprissaoIgualdade()) {
                return false;
            }
        }

        return true;
    }

    

    private boolean analisarExprissaoIgualdade() {
        if (!analisarExprissaoRelacional()) {
            return false;
        }

        while (tipoAtual() == TokenTipo.IGUAL || tipoAtual() == TokenTipo.DIFERENTE) {
            consumir();
            if (!analisarExprissaoRelacional()) {
                return false;
            }
        }

        return true;
    }

    

    private boolean analisarExprissaoRelacional() {
        if (!analisarExprissaoAditiva()) {
            return false;
        }

        while (tipoAtual() == TokenTipo.MENOR
                || tipoAtual() == TokenTipo.MENOR_IGUAL
                || tipoAtual() == TokenTipo.MAIOR
                || tipoAtual() == TokenTipo.MAIOR_IGUAL) {
            consumir();
            if (!analisarExprissaoAditiva()) {
                return false;
            }
        }

        return true;
    }

    

    private boolean analisarExprissaoAditiva() {
        if (!analisarExprissaoMultiplicativa()) {
            return false;
        }

        while (tipoAtual() == TokenTipo.MAIS || tipoAtual() == TokenTipo.MENOS) {
            consumir();
            if (!analisarExprissaoMultiplicativa()) {
                return false;
            }
        }

        return true;
    }

    

    private boolean analisarExprissaoMultiplicativa() {
        if (!analisarExprissaoUnaria()) {
            return false;
        }

        while (tipoAtual() == TokenTipo.MULT
                || tipoAtual() == TokenTipo.DIV
                || tipoAtual() == TokenTipo.MOD) {
            consumir();
            if (!analisarExprissaoUnaria()) {
                return false;
            }
        }

        return true;
    }

    

    private boolean analisarExprissaoUnaria() {
        if (tipoAtual() == TokenTipo.NEGACAO) {
            consumir();
            return analisarExprissaoUnaria();
        }

        if (tipoAtual() == TokenTipo.MENOS || tipoAtual() == TokenTipo.MAIS) {
            consumir();
            return analisarExprissaoUnaria();
        }

        return analisarExpressaoPrimaria();
    }

    

    private boolean analisarExpressaoPrimaria() {
        int tipoLido = tipoAtual();

        
        if (tipoLido == TokenTipo.NUMERO_INT
                || tipoLido == TokenTipo.NUMERO_REAL
                || tipoLido == TokenTipo.STRING_LIT
                || tipoLido == TokenTipo.CHAR_LIT
                || tipoLido == TokenTipo.PR_TRUE
                || tipoLido == TokenTipo.PR_FALSE
                || tipoLido == TokenTipo.PR_NULL) {
            consumir();
            return true;
        }

        
        if (tipoLido == TokenTipo.IDENTIFICADOR) {
            consumir();

            
            if (tipoAtual() == TokenTipo.ABRE_PAR) {
                consumir();

                
                if (tipoAtual() != TokenTipo.FECHA_PAR) {
                    do {
                        if (!analisarExpressao()) {
                            return false;
                        }
                    } while (verificar(TokenTipo.VIRGULA));
                }

                if (!exigir(TokenTipo.FECHA_PAR, ")")) {
                    return false;
                }
            }

            
            while (tipoAtual() == TokenTipo.PONTO) {
                consumir();

                if (!exigir(TokenTipo.IDENTIFICADOR, "identificador após ponto")) {
                    return false;
                }

                
                if (tipoAtual() == TokenTipo.ABRE_PAR) {
                    consumir();

                    if (tipoAtual() != TokenTipo.FECHA_PAR) {
                        do {
                            if (!analisarExpressao()) {
                                return false;
                            }
                        } while (verificar(TokenTipo.VIRGULA));
                    }

                    if (!exigir(TokenTipo.FECHA_PAR, ")")) {
                        return false;
                    }
                }
            }

            
            while (tipoAtual() == TokenTipo.ABRE_COL) {
                consumir();

                if (!analisarExpressao()) {
                    return false;
                }

                if (!exigir(TokenTipo.FECHA_COL, "]")) {
                    return false;
                }
            }

            return true;
        }

        
        if (tipoLido == TokenTipo.ABRE_PAR) {
            consumir();

            if (!analisarExpressao()) {
                return false;
            }

            if (!exigir(TokenTipo.FECHA_PAR, ")")) {
                return false;
            }

            return true;
        }

        
        if (tipoLido == TokenTipo.PR_NEW) {
            consumir();

            if (!exigir(TokenTipo.IDENTIFICADOR, "rotuloToken da classe após new")) {
                return false;
            }

            if (tipoAtual() == TokenTipo.ABRE_PAR) {
                consumir();

                if (tipoAtual() != TokenTipo.FECHA_PAR) {
                    do {
                        if (!analisarExpressao()) {
                            return false;
                        }
                    } while (verificar(TokenTipo.VIRGULA));
                }

                if (!exigir(TokenTipo.FECHA_PAR, ")")) {
                    return false;
                }
            }

            return true;
        }

        erro("Expressão inválida ou incompleta");
        return false;
    }

    

    public int getErrosEncontrados() {
        return totalErros;
    }

    public String getRelatorioErros() {
        if (totalErros == 0) {
            return "[OK] Analise sintatica concluida sem blocoErros!";
        }

        return blocoErros.toString();
    }

    public void imprimirRelatorio() {
        System.out.println();
        System.out.println("+------------------------------------------------------------------+");
        System.out.println("|              ANALISADOR SINTATICO - RELATORIO                   |");
        System.out.printf("|  Erros encontrados: %-45d |%n", totalErros);
        System.out.println("+------------------------------------------------------------------+");
        System.out.println();

        if (totalErros == 0) {
            System.out.println("[OK] Analise sintatica concluida com SUCESSO!");
        } else {
            System.out.println("[ERRO] Erros encontrados durante analise:\n");
            System.out.println(getRelatorioErros());
        }
    }
}
