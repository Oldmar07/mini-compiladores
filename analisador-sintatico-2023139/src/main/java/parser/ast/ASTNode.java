package parser.ast;

import java.util.ArrayList;
import java.util.List;

public class ASTNode {
    private static final String VERMELHO = "\u001B[31m";
    private static final String RESET = "\u001B[0m";

    public final ASTNodeKind tipo;
    public final String valor;
    public final int linha;
    public final int coluna;
    public final List<ASTNode> filhos = new ArrayList<>();

    public ASTNode(ASTNodeKind tipo) {
        this(tipo, null, -1, -1);
    }

    public ASTNode(ASTNodeKind tipo, String valor, int linha, int coluna) {
        this.tipo = tipo;
        this.valor = valor;
        this.linha = linha;
        this.coluna = coluna;
    }

    public ASTNode adicionar(ASTNode filho) {
        if (filho != null) filhos.add(filho);
        return this;
    }

    public void imprimir() {
        imprimir(0);
    }

    private void imprimir(int recuo) {
        String rotulo = rotulo();
        if (tipo == ASTNodeKind.ERROR) rotulo = VERMELHO + rotulo + RESET;
        System.out.println("  ".repeat(recuo) + rotulo);
        for (ASTNode filho : filhos) filho.imprimir(recuo + 1);
    }

    private String rotulo() {
        String base = tipo.name().toLowerCase();
        return valor == null || valor.isEmpty() ? base : base + ": " + valor;
    }
}
