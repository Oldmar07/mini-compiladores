package parser.semantic;

public final class ErroSemantico {
    public final String codigo;
    public final String mensagem;
    public final int linha;
    public final int coluna;

    public ErroSemantico(String codigo, String mensagem, int linha, int coluna) {
        this.codigo = codigo;
        this.mensagem = mensagem;
        this.linha = linha;
        this.coluna = coluna;
    }

    public String mensagemFormatada() {
        return "ERRO SEMÂNTICO [" + codigo + "] " + mensagem;
    }
}
