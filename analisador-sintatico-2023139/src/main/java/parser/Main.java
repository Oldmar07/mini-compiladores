package parser;

import compilador.AnalisadorLexico;
import compilador.EntradaTabela;
import parser.ast.ASTNode;
import parser.lexer.LegacyLexerAdapter;
import parser.parser.Parser;
import parser.parser.ParserError;
import parser.semantic.SemanticAnalyzer;
import parser.semantic.SemanticError;
import parser.util.TablePrinter;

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

        String source = new String(Files.readAllBytes(Paths.get(args[0])), StandardCharsets.UTF_8);
        AnalisadorLexico analisadorLexico = new AnalisadorLexico(source);
        analisadorLexico.tokenizarTudo();
        List<EntradaTabela> tokens = analisadorLexico.getTabelaSimbolos();

        Parser parser = new Parser(new LegacyLexerAdapter(tokens));
        ASTNode ast = parser.parseProgram();

        List<SemanticError> semanticErrors = new SemanticAnalyzer().analyze(ast);

        if (!parser.getErrors().isEmpty()) {
            System.out.println();
            System.out.println("=== TABELA DE ERROS ===");
            TablePrinter table = new TablePrinter("#", "MENSAGEM", "LINHA", "COLUNA");
            int i = 1;
            for (ParserError error : parser.getErrors()) {
                table.addRow(i++, error.message, error.line, error.column);
            }
            table.print();
        }

        if (!semanticErrors.isEmpty()) {
            System.out.println();
            System.out.println("=== TABELA DE ERROS SEMÂNTICOS ===");
            TablePrinter table = new TablePrinter("#", "CÓDIGO", "MENSAGEM", "LINHA", "COLUNA");
            int i = 1;
            for (SemanticError error : semanticErrors) {
                table.addRow(i++, error.code, error.message, error.line, error.column);
            }
            table.print();
        }

        if (parser.getErrors().isEmpty() && semanticErrors.isEmpty()) {
            System.out.println("Código executado sem nenhum erro");
        }

        System.exit(parser.getErrors().isEmpty() && semanticErrors.isEmpty() ? 0 : 1);
    }
}
