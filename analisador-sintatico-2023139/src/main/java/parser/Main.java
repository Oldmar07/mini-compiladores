package parser;

import compilador.AnalisadorLexico;
import compilador.EntradaTabela;
import parser.ast.ASTNode;
import parser.lexer.AdaptadorLexerLegado;
import parser.parser.Parser;
import parser.parser.ErroParser;
import parser.semantic.AnalisadorSemantico;
import parser.semantic.ErroSemantico;
import parser.util.ImpressoraTabela;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.List;

public class Main {
    public static void main(String[] args) throws IOException {
        if (args.length == 0) {
            System.err.println("Uso: java -cp out parser.Main <ficheiro.java>");
            System.exit(1);
        }

        String fonte = new String(Files.readAllBytes(Paths.get(args[0])), StandardCharsets.UTF_8);
        AnalisadorLexico analisadorLexico = new AnalisadorLexico(fonte);
        analisadorLexico.tokenizarTudo();
        List<EntradaTabela> tokens = analisadorLexico.getTabelaSimbolos();

        Parser parser = new Parser(new AdaptadorLexerLegado(tokens));
        ASTNode ast = parser.analisarPrograma();

        List<ErroSemantico> errosSemanticos = new AnalisadorSemantico().analisar(ast);

        if (!parser.obterErros().isEmpty()) {
            System.out.println();
            System.out.println("=== TABELA DE ERROS ===");
            ImpressoraTabela tabela = new ImpressoraTabela("#", "MENSAGEM", "LINHA", "COLUNA");
            int i = 1;
            for (ErroParser erro : parser.obterErros()) {
                tabela.adicionarLinha(i++, erro.mensagem, erro.linha, erro.coluna);
            }
            tabela.imprimir();
        }

        if (!errosSemanticos.isEmpty()) {
            System.out.println();
            System.out.println("=== TABELA DE ERROS SEMÂNTICOS ===");
            ImpressoraTabela tabela = new ImpressoraTabela("#", "CÓDIGO", "MENSAGEM", "LINHA", "COLUNA");
            int i = 1;
            for (ErroSemantico erro : errosSemanticos) {
                tabela.adicionarLinha(i++, erro.codigo, erro.mensagem, erro.linha, erro.coluna);
            }
            tabela.imprimir();
        }

        if (parser.obterErros().isEmpty() && errosSemanticos.isEmpty()) {
            System.out.println("Código executado sem nenhum erro");
        }

        System.exit(parser.obterErros().isEmpty() && errosSemanticos.isEmpty() ? 0 : 1);
    }
}
