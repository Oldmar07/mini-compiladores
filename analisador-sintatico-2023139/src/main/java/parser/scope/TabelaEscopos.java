package parser.scope;

import parser.util.ImpressoraTabela;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TabelaEscopos {
    private static class Escopo {
        String nome;
        int nivel;
        int offset;
        Escopo pai;
        Map<String, Symbol> simbolos = new HashMap<>();

        Escopo(String nome, int nivel, Escopo pai) {
            this.nome = nome;
            this.nivel = nivel;
            this.pai = pai;
        }
    }

    private final List<Symbol> todos = new ArrayList<>();
    private Escopo atual;

    public void init() {
        todos.clear();
        atual = new Escopo("Global", 0, null);
    }

    public void entrarEscopo(String nome) {
        String nomeCompleto;
        if (atual == null) init();
        if (nome.startsWith("(")) {
            nomeCompleto = atual.nome + " " + nome;
        } else {
            nomeCompleto = atual.nome + "::" + nome;
        }
        atual = new Escopo(nomeCompleto, atual.nivel + 1, atual);
    }

    public void sairEscopo() {
        if (atual == null || atual.pai == null) return;
        for (Symbol simbolo : atual.simbolos.values()) simbolo.ativo = false;
        atual = atual.pai;
    }

    public int inserir(Symbol simbolo) {
        if (atual == null) init();
        if (atual.simbolos.containsKey(simbolo.nome)) return -1;
        simbolo.nomeEscopo = atual.nome;
        simbolo.nivelEscopo = atual.nivel;
        simbolo.tamanho = tamanhoDe(simbolo.tipo);
        simbolo.endereco = atual.offset;
        atual.offset += simbolo.tamanho;
        atual.simbolos.put(simbolo.nome, simbolo);
        todos.add(simbolo);
        return simbolo.endereco;
    }

    public Symbol procurar(String nome) {
        for (Escopo e = atual; e != null; e = e.pai) {
            Symbol encontrado = e.simbolos.get(nome);
            if (encontrado != null) return encontrado;
        }
        return null;
    }

    public Symbol procurarNoAtual(String nome) {
        return atual == null ? null : atual.simbolos.get(nome);
    }

    public String nomeEscopoAtual() {
        return atual == null ? "Global" : atual.nome;
    }

    public void imprimir() {
        ImpressoraTabela tabela = new ImpressoraTabela(
                "#", "IDENTIFICADOR", "TIPO_SIMBOLO", "TIPO", "ESCOPO",
                "NIVEL", "ATIVO", "ENDERECO", "TAMANHO", "VALOR", "LINHA", "COLUNA"
        );
        int i = 1;
        for (Symbol s : todos) {
            tabela.adicionarLinha(
                    i++,
                    s.nome,
                    categoriaPt(s.categoria),
                    s.tipo,
                    s.nomeEscopo,
                    s.nivelEscopo,
                    s.ativo ? "sim" : "nao",
                    String.format("0x%08X", s.endereco),
                    s.tamanho,
                    s.valorAtribuido == null ? "-" : s.valorAtribuido,
                    s.linha,
                    s.coluna
            );
        }
        tabela.imprimir();
    }

    private int tamanhoDe(String tipo) {
        if (tipo == null) return 8;
        switch (tipo.replace("[]", "")) {
            case "boolean": return 1;
            case "byte": return 1;
            case "short": return 2;
            case "char": return 2;
            case "int": return 4;
            case "float": return 4;
            case "long": return 8;
            case "double": return 8;
            default: return 8;
        }
    }

    private String categoriaPt(SymbolKind categoria) {
        switch (categoria) {
            case VARIABLE: return "VARIAVEL";
            case METHOD: return "METODO";
            case CLASS: return "CLASSE";
            case INTERFACE: return "INTERFACE";
            case PARAMETER: return "PARAMETRO";
            case FIELD: return "CAMPO";
            case ENUM_CONST: return "ENUM_CONST";
            case CONSTRUCTOR: return "CONSTRUTOR";
            default: return categoria.name();
        }
    }
}
