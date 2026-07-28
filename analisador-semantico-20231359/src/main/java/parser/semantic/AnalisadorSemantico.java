package parser.semantic;

import parser.ast.ASTNode;
import parser.ast.ASTNodeKind;
import parser.scope.Symbol;
import parser.scope.SymbolKind;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class AnalisadorSemantico {
    private final GestorEscopos escopos = new GestorEscopos();
    private final VerificadorTipos tipos = new VerificadorTipos();
    private final List<ErroSemantico> erros = new ArrayList<>();
    private final Map<Symbol, AssinaturaFuncao> funcoes = new IdentityHashMap<>();
    private final Map<Symbol, Boolean> atribuidos = new IdentityHashMap<>();
    private String tipoRetornoAtual;

    public List<ErroSemantico> analisar(ASTNode raiz) {
        erros.clear();
        if (raiz == null) return erros;
        for (ASTNode filho : raiz.filhos) if (ehTipo(filho)) declararTipo(filho);
        for (ASTNode filho : raiz.filhos) visitar(filho);
        return new ArrayList<>(erros);
    }

    private void declararTipo(ASTNode no) {
        SymbolKind categoria = no.tipo == ASTNodeKind.INTERFACE_DECL ? SymbolKind.INTERFACE : SymbolKind.CLASS;
        declarar(new Symbol(no.valor, categoria, no.valor, no.linha, no.coluna), no);
    }

    private void visitar(ASTNode no) {
        if (no == null) return;
        switch (no.tipo) {
            case CLASS_DECL: case INTERFACE_DECL: case ENUM_DECL: case RECORD_DECL: visitarTipo(no); break;
            case METHOD_DECL: visitarMetodo(no); break;
            case CONSTRUCTOR_DECL: visitarConstrutor(no); break;
            case FIELD_DECL: visitarCampo(no); break;
            case LOCAL_VAR_DECL: visitarDeclaracaoLocal(no); break;
            case BLOCK: visitarBloco(no, true); break;
            case IF_STMT: visitarCondicional(no, "IF"); break;
            case WHILE_STMT: visitarCondicional(no, "WHILE"); break;
            case DO_WHILE_STMT: visitarDoWhile(no); break;
            case FOR_STMT: case ENHANCED_FOR_STMT: visitarFor(no); break;
            case RETURN_STMT: visitarReturn(no); break;
            case EXPR_STMT: for (ASTNode filho : no.filhos) tipoExpressao(filho, false); break;
            default: for (ASTNode filho : no.filhos) visitar(filho);
        }
    }

    private void visitarTipo(ASTNode no) {
        escopos.entrar(no.valor);
        for (ASTNode filho : no.filhos) {
            if (filho.tipo == ASTNodeKind.FIELD_DECL) predeclararCampos(filho);
            else if (filho.tipo == ASTNodeKind.METHOD_DECL || filho.tipo == ASTNodeKind.CONSTRUCTOR_DECL) predeclararFuncao(filho);
        }
        for (ASTNode filho : no.filhos) {
            if (filho.tipo != ASTNodeKind.MODIFIER_LIST && filho.tipo != ASTNodeKind.TYPE_ARGS && filho.tipo != ASTNodeKind.TYPE_SPECIFIER) visitar(filho);
        }
        escopos.sair();
    }

    private void predeclararCampos(ASTNode declaracao) {
        for (ASTNode declarador : declaracao.filhos) if (declarador.tipo == ASTNodeKind.DECLARATOR) {
            Symbol simbolo = new Symbol(declarador.valor, SymbolKind.FIELD, declaracao.valor, declarador.linha, declarador.coluna);
            if (declarar(simbolo, declarador)) atribuidos.put(simbolo, true);
        }
    }

    private void predeclararFuncao(ASTNode no) {
        String tipoRetorno = no.tipo == ASTNodeKind.CONSTRUCTOR_DECL ? no.valor : tipoFilho(no);
        SymbolKind categoria = no.tipo == ASTNodeKind.CONSTRUCTOR_DECL ? SymbolKind.CONSTRUCTOR : SymbolKind.METHOD;
        Symbol simbolo = new Symbol(no.valor, categoria, tipoRetorno, no.linha, no.coluna);
        if (declarar(simbolo, no)) funcoes.put(simbolo, new AssinaturaFuncao(tipoRetorno, tiposParametros(no)));
    }

    private void visitarCampo(ASTNode no) {
        for (ASTNode declarador : no.filhos) if (declarador.tipo == ASTNodeKind.DECLARATOR && !declarador.filhos.isEmpty()) {
            String atual = tipoExpressao(declarador.filhos.get(0), false);
            if (!tipos.compativel(no.valor, atual)) incompatibilidade("SEM003", declarador, no.valor, atual);
        }
    }

    private void visitarMetodo(ASTNode no) {
        Symbol metodo = escopos.resolverAtual(no.valor);
        String anterior = tipoRetornoAtual;
        tipoRetornoAtual = metodo == null ? tipoFilho(no) : metodo.tipo;
        escopos.entrar(no.valor);
        ASTNode parametros = filhoPorTipo(no, ASTNodeKind.PARAM_LIST);
        if (parametros != null) declararParametros(parametros);
        ASTNode corpo = filhoPorTipo(no, ASTNodeKind.BLOCK);
        if (corpo != null) visitarBloco(corpo, false);
        escopos.sair();
        tipoRetornoAtual = anterior;
    }

    private void visitarConstrutor(ASTNode no) {
        String anterior = tipoRetornoAtual;
        tipoRetornoAtual = "void";
        escopos.entrar(no.valor);
        ASTNode parametros = filhoPorTipo(no, ASTNodeKind.PARAM_LIST);
        if (parametros != null) declararParametros(parametros);
        ASTNode corpo = filhoPorTipo(no, ASTNodeKind.BLOCK);
        if (corpo != null) visitarBloco(corpo, false);
        escopos.sair();
        tipoRetornoAtual = anterior;
    }

    private void declararParametros(ASTNode parametros) {
        for (ASTNode parametro : parametros.filhos) {
            String[] partes = parametro.valor.split(":\\s*", 2);
            Symbol simbolo = new Symbol(partes[0], SymbolKind.PARAMETER, partes.length == 2 ? partes[1] : VerificadorTipos.DESCONHECIDO, parametro.linha, parametro.coluna);
            if (declarar(simbolo, parametro)) atribuidos.put(simbolo, true);
        }
    }

    private void visitarBloco(ASTNode bloco, boolean novoEscopo) {
        if (novoEscopo) escopos.entrar("(block)");
        for (ASTNode filho : bloco.filhos) visitar(filho);
        if (novoEscopo) escopos.sair();
    }

    private void visitarDeclaracaoLocal(ASTNode no) {
        for (ASTNode declarador : no.filhos) if (declarador.tipo == ASTNodeKind.DECLARATOR) {
            String atual = declarador.filhos.isEmpty() ? null : tipoExpressao(declarador.filhos.get(0), false);
            Symbol simbolo = new Symbol(declarador.valor, SymbolKind.VARIABLE, no.valor, declarador.linha, declarador.coluna);
            if (declarar(simbolo, declarador)) {
                atribuidos.put(simbolo, atual != null);
                if (atual != null && !tipos.compativel(no.valor, atual)) incompatibilidade("SEM003", declarador, no.valor, atual);
            }
        }
    }

    private void visitarCondicional(ASTNode no, String nome) {
        if (!no.filhos.isEmpty()) condicao(no.filhos.get(0), no, nome);
        for (int i = 1; i < no.filhos.size(); i++) visitarComEscopo(no.filhos.get(i));
    }

    private void visitarDoWhile(ASTNode no) {
        if (!no.filhos.isEmpty()) visitarComEscopo(no.filhos.get(0));
        if (no.filhos.size() > 1) condicao(no.filhos.get(1), no, "DO-WHILE");
    }

    private void visitarFor(ASTNode no) {
        escopos.entrar("(for)");
        int ultimo = no.filhos.size() - 1;
        if (no.tipo == ASTNodeKind.ENHANCED_FOR_STMT) {
            if (!no.filhos.isEmpty()) tipoExpressao(no.filhos.get(0), false);
        } else {
            for (int i = 0; i < ultimo; i++) {
                ASTNode filho = no.filhos.get(i);
                if (filho.tipo == ASTNodeKind.LOCAL_VAR_DECL) visitar(filho); else tipoExpressao(filho, false);
            }
            int candidato = !no.filhos.isEmpty() && no.filhos.get(0).tipo == ASTNodeKind.LOCAL_VAR_DECL ? 1 : 0;
            if (candidato < ultimo) condicao(no.filhos.get(candidato), no, "FOR");
        }
        if (ultimo >= 0) visitarComEscopo(no.filhos.get(ultimo));
        escopos.sair();
    }

    private void visitarComEscopo(ASTNode no) {
        if (no.tipo == ASTNodeKind.BLOCK) visitarBloco(no, true); else { escopos.entrar("(statement)"); visitar(no); escopos.sair(); }
    }

    private void condicao(ASTNode expressao, ASTNode dono, String nome) {
        String atual = tipoExpressao(expressao, false);
        if (!VerificadorTipos.DESCONHECIDO.equals(atual) && !tipos.ehBooleano(atual)) {
            erro("SEM008", dono.linha, dono.coluna, "A condição do " + nome + " deve resultar num valor BOOLEAN.");
        }
    }

    private void visitarReturn(ASTNode no) {
        String atual = no.filhos.isEmpty() ? "void" : tipoExpressao(no.filhos.get(0), false);
        if (tipoRetornoAtual != null && !tipos.compativel(tipoRetornoAtual, atual)) incompatibilidade("SEM009", no, tipoRetornoAtual, atual);
    }

    private String tipoExpressao(ASTNode no, boolean alvoEscrita) {
        if (no == null) return VerificadorTipos.DESCONHECIDO;
        switch (no.tipo) {
            case LITERAL: return tipos.tipoLiteral(no);
            case NULL_EXPR: return "null";
            case IDENTIFIER: return tipoIdentificador(no, alvoEscrita);
            case ASSIGNMENT_EXPR: return tipoAtribuicao(no);
            case BINARY_EXPR: case INSTANCEOF_EXPR:
                return tipos.tipoBinario(no.valor, tipoExpressao(no.filhos.get(0), false), tipoExpressao(no.filhos.get(1), false));
            case UNARY_EXPR: return no.filhos.isEmpty() ? VerificadorTipos.DESCONHECIDO : tipoExpressao(no.filhos.get(0), "++".equals(no.valor) || "--".equals(no.valor));
            case CALL_EXPR: return tipoChamada(no);
            case METHOD_CALL: for (ASTNode filho : no.filhos) tipoExpressao(filho, false); return VerificadorTipos.DESCONHECIDO;
            case MEMBER_ACCESS: return tipoAcessoMembro(no);
            case ARRAY_ACCESS: return tipoAcessoVetor(no);
            case ARRAY_CREATION: for (ASTNode filho : no.filhos) tipoExpressao(filho, false); return no.valor + "[]";
            case OBJECT_CREATION:
                for (ASTNode filho : no.filhos) tipoExpressao(filho, false);
                return no.valor != null ? no.valor : (!no.filhos.isEmpty() ? tipoExpressao(no.filhos.get(0), false) : VerificadorTipos.DESCONHECIDO);
            case CONDITIONAL_EXPR:
                if (no.filhos.size() > 0) tipoExpressao(no.filhos.get(0), false);
                String sim = no.filhos.size() > 1 ? tipoExpressao(no.filhos.get(1), false) : VerificadorTipos.DESCONHECIDO;
                String nao = no.filhos.size() > 2 ? tipoExpressao(no.filhos.get(2), false) : VerificadorTipos.DESCONHECIDO;
                return tipos.compativel(sim, nao) ? sim : VerificadorTipos.DESCONHECIDO;
            default:
                for (ASTNode filho : no.filhos) tipoExpressao(filho, false);
                return VerificadorTipos.DESCONHECIDO;
        }
    }

    private String tipoIdentificador(ASTNode no, boolean alvoEscrita) {
        Symbol simbolo = escopos.resolver(no.valor);
        if (simbolo == null) { erro("SEM001", no, "Variável '" + no.valor + "' utilizada antes da sua declaração."); return VerificadorTipos.DESCONHECIDO; }
        if (!alvoEscrita && (simbolo.categoria == SymbolKind.VARIABLE || simbolo.categoria == SymbolKind.PARAMETER)
                && !Boolean.TRUE.equals(atribuidos.get(simbolo))) erro("SEM010", no, "A variável '" + no.valor + "' foi utilizada antes de receber um valor.");
        return simbolo.tipo;
    }

    private String tipoAcessoMembro(ASTNode no) {
        if (no.filhos.isEmpty()) return VerificadorTipos.DESCONHECIDO;
        ASTNode receptor = no.filhos.get(0);
        if (receptor.tipo == ASTNodeKind.IDENTIFIER && "System".equals(receptor.valor)) return VerificadorTipos.DESCONHECIDO;
        return tipoExpressao(receptor, false);
    }

    private String tipoAtribuicao(ASTNode no) {
        if (no.filhos.size() < 2) return VerificadorTipos.DESCONHECIDO;
        ASTNode alvo = no.filhos.get(0);
        String esperado = tipoExpressao(alvo, true);
        String atual = tipoExpressao(no.filhos.get(1), false);
        if (!tipos.compativel(esperado, atual)) erro("SEM004", no, "Não é possível atribuir um valor do tipo " + tipos.exibir(atual)
                + " à variável '" + alvo.valor + "' do tipo " + tipos.exibir(esperado) + ".");
        if (alvo.tipo == ASTNodeKind.IDENTIFIER) { Symbol simbolo = escopos.resolver(alvo.valor); if (simbolo != null) atribuidos.put(simbolo, true); }
        return esperado;
    }

    private String tipoAcessoVetor(ASTNode no) {
        if (no.filhos.size() < 2) return VerificadorTipos.DESCONHECIDO;
        ASTNode base = no.filhos.get(0);
        Symbol simbolo = base.tipo == ASTNodeKind.IDENTIFIER ? escopos.resolver(base.valor) : null;
        if (simbolo == null && base.tipo == ASTNodeKind.IDENTIFIER) {
            erro("SEM012", base, "O vetor '" + base.valor + "' não foi declarado.");
        }
        String indice = tipoExpressao(no.filhos.get(1), false);
        if (!VerificadorTipos.DESCONHECIDO.equals(indice) && !"int".equals(indice)) erro("SEM011", no, "O índice do vetor deve ser do tipo INT.");
        return simbolo == null ? VerificadorTipos.DESCONHECIDO : tipos.tipoElemento(simbolo.tipo);
    }

    private String tipoChamada(ASTNode no) {
        if (no.filhos.isEmpty()) return VerificadorTipos.DESCONHECIDO;
        ASTNode chamado = no.filhos.get(0);
        if (chamado.tipo != ASTNodeKind.IDENTIFIER) { for (ASTNode filho : no.filhos) tipoExpressao(filho, false); return VerificadorTipos.DESCONHECIDO; }
        Symbol simbolo = escopos.resolver(chamado.valor);
        if (simbolo == null || (simbolo.categoria != SymbolKind.METHOD && simbolo.categoria != SymbolKind.CONSTRUCTOR)) {
            erro("SEM005", chamado, "A função '" + chamado.valor + "' não foi declarada.");
            for (int i = 1; i < no.filhos.size(); i++) tipoExpressao(no.filhos.get(i), false);
            return VerificadorTipos.DESCONHECIDO;
        }
        AssinaturaFuncao assinatura = funcoes.get(simbolo);
        int recebidos = no.filhos.size() - 1;
        if (assinatura != null && assinatura.tiposParametros.size() != recebidos) erro("SEM006", chamado, "Quantidade de argumentos inválida para a função '" + chamado.valor + "'. Esperado: " + assinatura.tiposParametros.size() + ". Recebido: " + recebidos + ".");
        int verificados = assinatura == null ? 0 : Math.min(recebidos, assinatura.tiposParametros.size());
        for (int i = 0; i < recebidos; i++) {
            String atual = tipoExpressao(no.filhos.get(i + 1), false);
            if (i < verificados && !tipos.compativel(assinatura.tiposParametros.get(i), atual)) erro("SEM007", no.filhos.get(i + 1), "Argumento " + (i + 1) + " incompatível na chamada da função '" + chamado.valor + "'. Esperado: " + tipos.exibir(assinatura.tiposParametros.get(i)) + ". Recebido: " + tipos.exibir(atual) + ".");
        }
        return assinatura == null ? simbolo.tipo : assinatura.tipoRetorno;
    }

    private boolean declarar(Symbol simbolo, ASTNode em) {
        if (escopos.declarar(simbolo)) return true;
        erro("SEM002", em, "A variável '" + simbolo.nome + "' já foi declarada neste escopo.");
        return false;
    }

    private void incompatibilidade(String codigo, ASTNode em, String esperado, String atual) {
        String mensagem = "SEM009".equals(codigo)
                ? "Tipo de retorno incompatível."
                : "Incompatibilidade de tipos.";
        erro(codigo, em, mensagem + " Esperado: " + tipos.exibir(esperado) + ". Recebido: " + tipos.exibir(atual) + ".");
    }

    private void erro(String codigo, ASTNode no, String mensagem) { erro(codigo, no.linha, no.coluna, mensagem); }
    private void erro(String codigo, int linha, int coluna, String mensagem) { erros.add(new ErroSemantico(codigo, mensagem, linha, coluna)); }
    private boolean ehTipo(ASTNode no) { return no.tipo == ASTNodeKind.CLASS_DECL || no.tipo == ASTNodeKind.INTERFACE_DECL || no.tipo == ASTNodeKind.ENUM_DECL || no.tipo == ASTNodeKind.RECORD_DECL; }
    private ASTNode filhoPorTipo(ASTNode no, ASTNodeKind tipo) { for (ASTNode filho : no.filhos) if (filho.tipo == tipo) return filho; return null; }
    private String tipoFilho(ASTNode no) { ASTNode tipo = filhoPorTipo(no, ASTNodeKind.TYPE_SPECIFIER); return tipo == null ? "void" : tipo.valor; }
    private List<String> tiposParametros(ASTNode no) { List<String> resultado = new ArrayList<>(); ASTNode parametros = filhoPorTipo(no, ASTNodeKind.PARAM_LIST); if (parametros != null) for (ASTNode parametro : parametros.filhos) { String[] partes = parametro.valor.split(":\\s*", 2); resultado.add(partes.length == 2 ? partes[1] : VerificadorTipos.DESCONHECIDO); } return resultado; }
}
