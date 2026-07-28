package parser.parser;

public class ErroParser {
    public final String mensagem;
    public final int linha;
    public final int coluna;

    public ErroParser(String mensagem, int linha, int coluna) {
        this.mensagem = mensagem;
        this.linha = linha;
        this.coluna = coluna;
    }
}
