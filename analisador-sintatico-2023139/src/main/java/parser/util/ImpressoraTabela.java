package parser.util;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class ImpressoraTabela {
    private final List<String> cabecalhos;
    private final List<List<String>> linhas = new ArrayList<>();

    public ImpressoraTabela(String... cabecalhos) {
        this.cabecalhos = Arrays.asList(cabecalhos);
    }

    public void adicionarLinha(Object... valores) {
        List<String> linha = new ArrayList<>();
        for (Object valor : valores) linha.add(valor == null ? "-" : String.valueOf(valor));
        linhas.add(linha);
    }

    public void imprimir() {
        int[] larguras = larguras();
        imprimirLinha(cabecalhos, larguras);
        imprimirSeparador(larguras);
        for (List<String> linha : linhas) imprimirLinha(linha, larguras);
    }

    private int[] larguras() {
        int[] larguras = new int[cabecalhos.size()];
        for (int i = 0; i < cabecalhos.size(); i++) larguras[i] = cabecalhos.get(i).length();
        for (List<String> linha : linhas) {
            for (int i = 0; i < larguras.length; i++) {
                String valor = i < linha.size() ? linha.get(i) : "";
                larguras[i] = Math.max(larguras[i], valor.length());
            }
        }
        return larguras;
    }

    private void imprimirLinha(List<String> linha, int[] larguras) {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < larguras.length; i++) {
            String valor = i < linha.size() ? linha.get(i) : "";
            texto.append(preencherDireita(valor, larguras[i]));
            if (i < larguras.length - 1) texto.append("  ");
        }
        System.out.println(texto);
    }

    private void imprimirSeparador(int[] larguras) {
        StringBuilder texto = new StringBuilder();
        for (int i = 0; i < larguras.length; i++) {
            texto.append(repetir('-', larguras[i]));
            if (i < larguras.length - 1) texto.append("  ");
        }
        System.out.println(texto);
    }

    private String preencherDireita(String valor, int largura) {
        StringBuilder resultado = new StringBuilder(valor);
        while (resultado.length() < largura) resultado.append(' ');
        return resultado.toString();
    }

    private String repetir(char valor, int quantidade) {
        StringBuilder resultado = new StringBuilder();
        for (int i = 0; i < quantidade; i++) resultado.append(valor);
        return resultado.toString();
    }
}
