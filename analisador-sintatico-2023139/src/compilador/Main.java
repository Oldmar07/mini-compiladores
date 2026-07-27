package compilador;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class Main {

    public static void main(String[] argumentos) throws IOException {

        if (argumentos.length < 1) {
            System.err.println("ERRO: Nenhum ficheiro especificado.");
            System.exit(1);
        }

        String ficheiroEntrada = argumentos[0];
        String textoFonte;
        try {
            textoFonte = new String(
                    Files.readAllBytes(Paths.get(ficheiroEntrada)),
                    StandardCharsets.UTF_8
            );
        } catch (IOException entradaLida) {
            System.err.println("ERRO ao ler o ficheiro '" + ficheiroEntrada + "': " + entradaLida.getMessage());
            System.exit(1);
            return;
        }

        AnalisadorLexico scanner = new AnalisadorLexico(textoFonte);
        scanner.tokenizarTudo();

        List<EntradaTabela> tabelaFinal = scanner.getTabelaSimbolos();

        System.out.println();
        System.out.println("+------------------------------------------------------------------+");
        System.out.println("|                   LEXER - OLD PY D'LIXO                         |");
        System.out.printf("|  Ficheiro : %-52s |%n", ficheiroEntrada);
        System.out.printf("|  Tokens   : %-52d |%n", tabelaFinal.size() - 1);
        System.out.println("+------------------------------------------------------------------+");
        System.out.println();

        imprimirTabela(tabelaFinal);
        imprimirEstatisticas(tabelaFinal);

        System.out.println();
        AnalisadorSintático sintatico = new AnalisadorSintático(tabelaFinal);
        boolean sintaxeAceita = sintatico.analisar();

        sintatico.imprimirRelatorio();

        System.exit(sintaxeAceita ? 0 : 1);
    }

    private static void imprimirTabela(List<EntradaTabela> tabelaFinal) {
        String linhaTabela = "+" + "-".repeat(37) + "+" + "-".repeat(20) + "+" + "-".repeat(7) + "+";
        System.out.println(linhaTabela);
        System.out.printf("| %-35s | %-18s | %5s |%n", "LEXEMA", "TOKEN", "LINHA");
        System.out.println(linhaTabela);

        for (EntradaTabela entradaLida : tabelaFinal) {
            String lexemaVisivel = entradaLida.getLexema();
            if (lexemaVisivel.length() > 35) lexemaVisivel = lexemaVisivel.substring(0, 32) + "...";
            lexemaVisivel = lexemaVisivel.replace("\n", "\\n").replace("\r", "");
            System.out.printf("| %-35s | %-18s | %5d |%n",
                    lexemaVisivel, TokenTipo.nome(entradaLida.getToken()), entradaLida.getLinha());
        }
        System.out.println(linhaTabela);
    }

    private static void imprimirEstatisticas(List<EntradaTabela> tabelaFinal) {
        java.util.Map<String, Integer> mapaResumo = new java.util.LinkedHashMap<>();

        for (EntradaTabela entradaLida : tabelaFinal) {
            if (entradaLida.getToken() == TokenTipo.EOF) continue;
            String rotuloToken = TokenTipo.nome(entradaLida.getToken());
            mapaResumo.merge(rotuloToken, 1, Integer::sum);
        }

        System.out.println();
        System.out.println("ESTATISTICAS POR CATEGORIA:");
        System.out.println("-".repeat(38));
        for (java.util.Map.Entry<String, Integer> parResumo : mapaResumo.entrySet()) {
            System.out.printf("  %-25s : %d%n", parResumo.getKey(), parResumo.getValue());
        }
        System.out.println("-".repeat(38));
    }
}
