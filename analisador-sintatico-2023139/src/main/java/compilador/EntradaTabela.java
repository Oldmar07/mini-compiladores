package compilador;

public class EntradaTabela {

    private final String lexemaBruto;
    private final int    codigoToken;
    private final int    linhaLida;

    public EntradaTabela(String lexemaBruto, int codigoToken, int linhaLida) {
        this.lexemaBruto = lexemaBruto;
        this.codigoToken  = codigoToken;
        this.linhaLida  = linhaLida;
    }

    public String getLexema() { return lexemaBruto; }
    public int    getToken()  { return codigoToken;  }
    public int    getLinha()  { return linhaLida;  }

    @Override
    public String toString() {
        return String.format("| %-35s | %-18s | %5d |",
                lexemaBruto, TokenTipo.nome(codigoToken), linhaLida);
    }
}
