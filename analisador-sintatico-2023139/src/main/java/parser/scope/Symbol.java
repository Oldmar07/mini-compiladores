package parser.scope;

import java.util.ArrayList;
import java.util.List;

public class Symbol {
    public String nome;
    public SymbolKind categoria;
    public String tipo;
    public String nomeEscopo;
    public int nivelEscopo;
    public boolean ativo = true;
    public List<String> modificadores = new ArrayList<>();
    public int quantidadeParametros;
    public int linha;
    public int coluna;
    public int endereco;
    public int tamanho;
    public String valorAtribuido;

    public Symbol(String nome, SymbolKind categoria, String tipo, int linha, int coluna) {
        this.nome = nome;
        this.categoria = categoria;
        this.tipo = tipo == null ? "-" : tipo;
        this.linha = linha;
        this.coluna = coluna;
    }
}
