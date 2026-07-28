package parser.semantic;

import parser.scope.TabelaEscopos;
import parser.scope.Symbol;

final class GestorEscopos {
    private final TabelaEscopos tabela = new TabelaEscopos();

    GestorEscopos() { tabela.init(); }

    void entrar(String nome) { tabela.entrarEscopo(nome); }
    void sair() { tabela.sairEscopo(); }
    Symbol resolver(String nome) { return tabela.procurar(nome); }
    Symbol resolverAtual(String nome) { return tabela.procurarNoAtual(nome); }
    boolean declarar(Symbol simbolo) { return tabela.inserir(simbolo) != -1; }
}
