package parser.parser;

import parser.ast.ASTNode;
import parser.ast.ASTNodeKind;
import parser.lexer.Token;
import parser.lexer.TokenSource;
import parser.lexer.TokenType;
import parser.scope.TabelaEscopos;
import parser.scope.Symbol;
import parser.scope.SymbolKind;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Parser {
    private static final int ERROS_MAXIMOS = 256;

    private final TokenSource lexer;
    private final TabelaEscopos escopos = new TabelaEscopos();
    private final List<ErroParser> erros = new ArrayList<>();
    private Token atual;
    private Token proximo;
    private String nomeClasseAtual;

    public Parser(TokenSource lexer) {
        this.lexer = lexer;
        escopos.init();
        atual = lexer.proximoToken();
        proximo = lexer.proximoToken();
    }

    public TabelaEscopos obterTabelaEscopos() {
        return escopos;
    }

    public List<ErroParser> obterErros() {
        return erros;
    }

    public ASTNode analisarPrograma() {
        ASTNode raiz = new ASTNode(ASTNodeKind.PROGRAM, "programa", 1, 1);
        if (combinar(TokenType.PACKAGE)) raiz.adicionar(analisarDeclaracaoPacote());
        while (verificar(TokenType.IMPORT)) raiz.adicionar(analisarDeclaracaoImport());
        while (!verificar(TokenType.EOF)) {
            ASTNode tipo = analisarDeclaracaoTipo();
            raiz.adicionar(tipo);
            if (tipo.tipo == ASTNodeKind.ERROR) sincronizar();
        }
        return raiz;
    }

    private ASTNode analisarDeclaracaoPacote() {
        Token inicio = anterior();
        String nome = analisarNomeQualificado();
        esperarPontoVirgula();
        return new ASTNode(ASTNodeKind.PACKAGE_DECL, nome, inicio.linha, inicio.coluna);
    }

    private ASTNode analisarDeclaracaoImport() {
        Token inicio = esperar(TokenType.IMPORT, "esperado 'import'");
        boolean isStatic = combinar(TokenType.STATIC);
        String nome = analisarNomeQualificado();
        if (combinar(TokenType.DOT)) {
            if (combinar(TokenType.STAR)) nome += ".*";
            else erro("esperado '*' depois de '.' no import");
        }
        esperarPontoVirgula();
        return new ASTNode(ASTNodeKind.IMPORT_DECL, (isStatic ? "static " : "") + nome, inicio.linha, inicio.coluna);
    }

    private ASTNode analisarDeclaracaoTipo() {
        ASTNode modificadores = analisarModificadores();
        if (verificar(TokenType.CLASS)) return analisarDeclaracaoClasse(modificadores);
        if (verificar(TokenType.INTERFACE)) return analisarDeclaracaoInterface(modificadores);
        if (verificar(TokenType.ENUM)) return analisarDeclaracaoEnum(modificadores);
        if (verificar(TokenType.RECORD)) return analisarDeclaracaoRecord(modificadores);
        Token invalido = atual;
        erro("declaração de tipo esperada");
        avancar();
        return new ASTNode(ASTNodeKind.ERROR, invalido.lexema, invalido.linha, invalido.coluna);
    }

    private ASTNode analisarModificadores() {
        ASTNode no = new ASTNode(ASTNodeKind.MODIFIER_LIST);
        while (ehModificador(atual.tipo) || verificar(TokenType.AT)) {
            Token t = atual;
            if (combinar(TokenType.AT)) {
                String anotacao = "@" + esperarIdentificador("identificador da anotação esperado").lexema;
                no.adicionar(new ASTNode(ASTNodeKind.MODIFIER, anotacao, t.linha, t.coluna));
                if (combinar(TokenType.LPAREN)) ignorarBalanceado(TokenType.LPAREN, TokenType.RPAREN);
            } else {
                avancar();
                no.adicionar(new ASTNode(ASTNodeKind.MODIFIER, t.lexema, t.linha, t.coluna));
            }
        }
        return no;
    }

    private ASTNode analisarDeclaracaoClasse(ASTNode modificadores) {
        Token inicio = esperar(TokenType.CLASS, "esperado 'class'");
        Token nome = esperarIdentificador("identificador da classe esperado");
        inserirSimbolo(new Symbol(nome.lexema, SymbolKind.CLASS, "-", nome.linha, nome.coluna), modificadores);
        ASTNode no = new ASTNode(ASTNodeKind.CLASS_DECL, nome.lexema, inicio.linha, inicio.coluna).adicionar(modificadores);
        String classeAnterior = nomeClasseAtual;
        nomeClasseAtual = nome.lexema;
        analisarParametrosTipoSeExistir(no);
        if (combinar(TokenType.EXTENDS)) no.adicionar(new ASTNode(ASTNodeKind.TYPE_SPECIFIER, analisarNomeTipo(), atual.linha, atual.coluna));
        if (combinar(TokenType.IMPLEMENTS)) analisarListaTipos(no);
        escopos.entrarEscopo(nome.lexema);
        analisarCorpoClasse(no);
        escopos.sairEscopo();
        nomeClasseAtual = classeAnterior;
        return no;
    }

    private ASTNode analisarDeclaracaoInterface(ASTNode modificadores) {
        Token inicio = esperar(TokenType.INTERFACE, "esperado 'interface'");
        Token nome = esperarIdentificador("identificador da interface esperado");
        inserirSimbolo(new Symbol(nome.lexema, SymbolKind.INTERFACE, "-", nome.linha, nome.coluna), modificadores);
        ASTNode no = new ASTNode(ASTNodeKind.INTERFACE_DECL, nome.lexema, inicio.linha, inicio.coluna).adicionar(modificadores);
        analisarParametrosTipoSeExistir(no);
        if (combinar(TokenType.EXTENDS)) analisarListaTipos(no);
        escopos.entrarEscopo(nome.lexema);
        analisarCorpoClasse(no);
        escopos.sairEscopo();
        return no;
    }

    private ASTNode analisarDeclaracaoEnum(ASTNode modificadores) {
        Token inicio = esperar(TokenType.ENUM, "esperado 'enum'");
        Token nome = esperarIdentificador("identificador do enum esperado");
        inserirSimbolo(new Symbol(nome.lexema, SymbolKind.CLASS, "-", nome.linha, nome.coluna), modificadores);
        ASTNode no = new ASTNode(ASTNodeKind.ENUM_DECL, nome.lexema, inicio.linha, inicio.coluna).adicionar(modificadores);
        if (combinar(TokenType.IMPLEMENTS)) analisarListaTipos(no);
        escopos.entrarEscopo(nome.lexema);
        esperar(TokenType.LBRACE, "esperado '{'");
        while (!verificarQualquer(TokenType.RBRACE, TokenType.EOF, TokenType.SEMICOLON)) {
            Token c = esperarIdentificador("constante de enum esperada");
            Symbol s = new Symbol(c.lexema, SymbolKind.ENUM_CONST, nome.lexema, c.linha, c.coluna);
            inserirSimbolo(s, null);
            no.adicionar(new ASTNode(ASTNodeKind.IDENTIFIER, c.lexema, c.linha, c.coluna));
            if (combinar(TokenType.LPAREN)) ignorarBalanceado(TokenType.LPAREN, TokenType.RPAREN);
            if (verificar(TokenType.LBRACE)) ignorarBalanceado(TokenType.LBRACE, TokenType.RBRACE);
            if (!combinar(TokenType.COMMA)) break;
        }
        if (combinar(TokenType.SEMICOLON)) {
            while (!verificarQualquer(TokenType.RBRACE, TokenType.EOF)) no.adicionar(analisarMembroClasse());
        }
        esperar(TokenType.RBRACE, "esperado '}'");
        escopos.sairEscopo();
        return no;
    }

    private ASTNode analisarDeclaracaoRecord(ASTNode modificadores) {
        Token inicio = esperar(TokenType.RECORD, "esperado 'record'");
        Token nome = esperarIdentificador("identificador do record esperado");
        inserirSimbolo(new Symbol(nome.lexema, SymbolKind.CLASS, "-", nome.linha, nome.coluna), modificadores);
        ASTNode no = new ASTNode(ASTNodeKind.RECORD_DECL, nome.lexema, inicio.linha, inicio.coluna).adicionar(modificadores);
        escopos.entrarEscopo(nome.lexema);
        if (combinar(TokenType.LPAREN) && !verificar(TokenType.RPAREN)) {
            no.adicionar(analisarListaParametros(TokenType.RPAREN));
            esperar(TokenType.RPAREN, "esperado ')'");
        } else {
            esperar(TokenType.RPAREN, "esperado ')'");
        }
        if (combinar(TokenType.IMPLEMENTS)) analisarListaTipos(no);
        analisarCorpoClasse(no);
        escopos.sairEscopo();
        return no;
    }

    private void analisarCorpoClasse(ASTNode no) {
        esperar(TokenType.LBRACE, "esperado '{'");
        while (!verificarQualquer(TokenType.RBRACE, TokenType.EOF)) {
            if (combinar(TokenType.SEMICOLON)) continue;
            no.adicionar(analisarMembroClasse());
        }
        esperar(TokenType.RBRACE, "esperado '}'");
    }

    private ASTNode analisarMembroClasse() {
        ASTNode modificadores = analisarModificadores();
        if (verificar(TokenType.CLASS) || verificar(TokenType.INTERFACE) || verificar(TokenType.ENUM) || verificar(TokenType.RECORD)) {
            ASTNode aninhado = analisarDeclaracaoTipo();
            aninhado.adicionar(modificadores);
            return aninhado;
        }
        if (verificar(TokenType.LBRACE)) return analisarBloco(false, "(static)");

        Token primeiro = atual;
        List<String> parametrosTipo = analisarParametrosTipoBruto();
        if (verificar(TokenType.IDENTIFIER) && atual.lexema.equals(nomeClasseAtual) && proximo.tipo == TokenType.LPAREN) {
            return analisarDeclaracaoConstrutor(modificadores, parametrosTipo);
        }

        String nomeTipo;
        if (combinar(TokenType.VOID)) nomeTipo = "void";
        else nomeTipo = analisarNomeTipo();

        Token nome = esperarIdentificador("identificador de membro esperado");
        if (verificar(TokenType.LPAREN)) return analisarDeclaracaoMetodo(modificadores, parametrosTipo, nomeTipo, nome);
        return analisarDeclaracaoCampo(modificadores, nomeTipo, nome, primeiro);
    }

    private ASTNode analisarDeclaracaoCampo(ASTNode modificadores, String nomeTipo, Token primeiroNome, Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.FIELD_DECL, nomeTipo, inicio.linha, inicio.coluna).adicionar(modificadores);
        analisarListaDeclaradores(no, nomeTipo, primeiroNome, SymbolKind.FIELD);
        esperarPontoVirgula();
        return no;
    }

    private ASTNode analisarDeclaracaoMetodo(ASTNode modificadores, List<String> parametrosTipo, String nomeTipo, Token nome) {
        Symbol simbolo = new Symbol(nome.lexema, SymbolKind.METHOD, nomeTipo, nome.linha, nome.coluna);
        inserirSimbolo(simbolo, modificadores);
        ASTNode no = new ASTNode(ASTNodeKind.METHOD_DECL, nome.lexema, nome.linha, nome.coluna).adicionar(modificadores);
        no.adicionar(new ASTNode(ASTNodeKind.TYPE_SPECIFIER, nomeTipo, nome.linha, nome.coluna));
        escopos.entrarEscopo(nome.lexema);
        ASTNode parametros = analisarParametrosEThrows(simbolo);
        no.adicionar(parametros);
        if (verificar(TokenType.LBRACE)) no.adicionar(analisarBloco(false, null));
        else esperarPontoVirgula();
        escopos.sairEscopo();
        return no;
    }

    private ASTNode analisarDeclaracaoConstrutor(ASTNode modificadores, List<String> parametrosTipo) {
        Token nome = esperarIdentificador("identificador do construtor esperado");
        Symbol simbolo = new Symbol(nome.lexema, SymbolKind.CONSTRUCTOR, nome.lexema, nome.linha, nome.coluna);
        inserirSimbolo(simbolo, modificadores);
        ASTNode no = new ASTNode(ASTNodeKind.CONSTRUCTOR_DECL, nome.lexema, nome.linha, nome.coluna).adicionar(modificadores);
        escopos.entrarEscopo(nome.lexema);
        no.adicionar(analisarParametrosEThrows(simbolo));
        no.adicionar(analisarBloco(false, null));
        escopos.sairEscopo();
        return no;
    }

    private ASTNode analisarParametrosEThrows(Symbol dono) {
        esperar(TokenType.LPAREN, "esperado '('");
        ASTNode parametros = new ASTNode(ASTNodeKind.PARAM_LIST);
        if (!verificar(TokenType.RPAREN)) parametros = analisarListaParametros(TokenType.RPAREN);
        esperar(TokenType.RPAREN, "esperado ')'");
        dono.quantidadeParametros = parametros.filhos.size();
        if (combinar(TokenType.THROWS)) {
            do {
                analisarNomeTipo();
            } while (combinar(TokenType.COMMA));
        }
        return parametros;
    }

    private ASTNode analisarListaParametros(TokenType fim) {
        ASTNode lista = new ASTNode(ASTNodeKind.PARAM_LIST);
        do {
            ASTNode modificadores = analisarModificadores();
            String tipo = analisarNomeTipo();
            if (combinar(TokenType.ELLIPSIS)) tipo += "...";
            Token nome = esperarIdentificador("identificador do parâmetro esperado");
            while (combinar(TokenType.LBRACKET)) {
                esperar(TokenType.RBRACKET, "esperado ']'");
                tipo += "[]";
            }
            Symbol simbolo = new Symbol(nome.lexema, SymbolKind.PARAMETER, tipo, nome.linha, nome.coluna);
            inserirSimbolo(simbolo, modificadores);
            lista.adicionar(new ASTNode(ASTNodeKind.PARAM, nome.lexema + ": " + tipo, nome.linha, nome.coluna).adicionar(modificadores));
        } while (combinar(TokenType.COMMA) && !verificar(fim));
        return lista;
    }

    private ASTNode analisarBloco(boolean criarEscopo, String nomeEscopo) {
        Token inicio = esperar(TokenType.LBRACE, "esperado '{'");
        if (criarEscopo) escopos.entrarEscopo(nomeEscopo == null ? "(block)" : nomeEscopo);
        ASTNode no = new ASTNode(ASTNodeKind.BLOCK, null, inicio.linha, inicio.coluna);
        while (!verificarQualquer(TokenType.RBRACE, TokenType.EOF)) no.adicionar(analisarItemBloco());
        esperar(TokenType.RBRACE, "esperado '}'");
        if (criarEscopo) escopos.sairEscopo();
        return no;
    }

    private ASTNode analisarItemBloco() {
        ASTNode modificadores = analisarModificadores();
        if (ehInicioTipo(atual.tipo) && pareceVariavelLocal()) return analisarDeclaracaoVariavelLocal(modificadores);
        if (!modificadores.filhos.isEmpty()) erro("modificador sem declaração local");
        return analisarComando();
    }

    private ASTNode analisarDeclaracaoVariavelLocal(ASTNode modificadores) {
        Token inicio = atual;
        String tipo = analisarNomeTipo();
        Token primeiro = esperarIdentificador("identificador da variável esperado");
        ASTNode no = new ASTNode(ASTNodeKind.LOCAL_VAR_DECL, tipo, inicio.linha, inicio.coluna).adicionar(modificadores);
        analisarListaDeclaradores(no, tipo, primeiro, SymbolKind.VARIABLE);
        esperarPontoVirgula();
        return no;
    }

    private void analisarListaDeclaradores(ASTNode no, String tipo, Token primeiro, SymbolKind categoria) {
        Token nome = primeiro;
        while (true) {
            String tipoDeclarado = tipo;
            while (combinar(TokenType.LBRACKET)) {
                esperar(TokenType.RBRACKET, "esperado ']'");
                tipoDeclarado += "[]";
            }
            String valorAtribuido = null;
            ASTNode declarador = new ASTNode(ASTNodeKind.DECLARATOR, nome.lexema, nome.linha, nome.coluna);
            if (combinar(TokenType.ASSIGN)) {
                ASTNode expressao = analisarExpressao();
                valorAtribuido = valorLiteral(expressao);
                declarador.adicionar(expressao);
            }
            Symbol simbolo = new Symbol(nome.lexema, categoria, tipoDeclarado, nome.linha, nome.coluna);
            simbolo.valorAtribuido = valorAtribuido;
            inserirSimbolo(simbolo, null);
            no.adicionar(declarador);
            if (!combinar(TokenType.COMMA)) break;
            nome = esperarIdentificador("identificador esperado depois de ','");
        }
    }

    private ASTNode analisarComando() {
        if (verificar(TokenType.LBRACE)) return analisarBloco(true, "(block)");
        if (combinar(TokenType.IF)) return analisarIf(anterior());
        if (combinar(TokenType.WHILE)) return analisarWhile(anterior());
        if (combinar(TokenType.FOR)) return analisarFor(anterior());
        if (combinar(TokenType.DO)) return analisarDo(anterior());
        if (combinar(TokenType.SWITCH)) return analisarSwitch(anterior());
        if (combinar(TokenType.RETURN)) return analisarReturn(anterior());
        if (combinar(TokenType.BREAK)) return comandoSimples(ASTNodeKind.BREAK_STMT);
        if (combinar(TokenType.CONTINUE)) return comandoSimples(ASTNodeKind.CONTINUE_STMT);
        if (combinar(TokenType.THROW)) return analisarThrow(anterior());
        if (combinar(TokenType.TRY)) return analisarTry(anterior());
        if (combinar(TokenType.SEMICOLON)) return new ASTNode(ASTNodeKind.EXPR_STMT);
        ASTNode expressao = analisarExpressao();
        esperarPontoVirgula();
        return new ASTNode(ASTNodeKind.EXPR_STMT).adicionar(expressao);
    }

    private ASTNode analisarIf(Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.IF_STMT, null, inicio.linha, inicio.coluna);
        esperar(TokenType.LPAREN, "esperado '('");
        no.adicionar(analisarExpressao());
        esperar(TokenType.RPAREN, "esperado ')'");
        no.adicionar(analisarComandoComEscopo("(if)"));
        if (combinar(TokenType.ELSE)) no.adicionar(analisarComandoComEscopo("(else)"));
        return no;
    }

    private ASTNode analisarWhile(Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.WHILE_STMT, null, inicio.linha, inicio.coluna);
        esperar(TokenType.LPAREN, "esperado '('");
        no.adicionar(analisarExpressao());
        esperar(TokenType.RPAREN, "esperado ')'");
        no.adicionar(analisarComandoComEscopo("(while)"));
        return no;
    }

    private ASTNode analisarFor(Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.FOR_STMT, null, inicio.linha, inicio.coluna);
        esperar(TokenType.LPAREN, "esperado '('");
        escopos.entrarEscopo("(for)");
        ASTNode modificadores = analisarModificadores();
        if (ehInicioTipo(atual.tipo) && pareceVariavelLocal()) {
            String tipo = analisarNomeTipo();
            Token nome = esperarIdentificador("identificador esperado no for-each");
            if (combinar(TokenType.COLON)) {
                no = new ASTNode(ASTNodeKind.ENHANCED_FOR_STMT, null, inicio.linha, inicio.coluna);
                inserirSimbolo(new Symbol(nome.lexema, SymbolKind.VARIABLE, tipo, nome.linha, nome.coluna), modificadores);
                no.adicionar(analisarExpressao());
                esperar(TokenType.RPAREN, "esperado ')'");
                no.adicionar(analisarComando());
            } else {
                ASTNode inicializacao = new ASTNode(ASTNodeKind.LOCAL_VAR_DECL, tipo, inicio.linha, inicio.coluna).adicionar(modificadores);
                analisarListaDeclaradores(inicializacao, tipo, nome, SymbolKind.VARIABLE);
                no.adicionar(inicializacao);
                esperarPontoVirgula();
                if (!verificar(TokenType.SEMICOLON)) no.adicionar(analisarExpressao());
                esperarPontoVirgula();
                if (!verificar(TokenType.RPAREN)) no.adicionar(analisarExpressao());
                esperar(TokenType.RPAREN, "esperado ')'");
                no.adicionar(analisarComando());
            }
        } else {
            if (!verificar(TokenType.SEMICOLON)) {
                no.adicionar(analisarExpressao());
                esperarPontoVirgula();
            } else esperarPontoVirgula();
            if (!verificar(TokenType.SEMICOLON)) no.adicionar(analisarExpressao());
            esperarPontoVirgula();
            if (!verificar(TokenType.RPAREN)) no.adicionar(analisarExpressao());
            esperar(TokenType.RPAREN, "esperado ')'");
            no.adicionar(analisarComando());
        }
        escopos.sairEscopo();
        return no;
    }

    private ASTNode analisarDo(Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.DO_WHILE_STMT, null, inicio.linha, inicio.coluna);
        no.adicionar(analisarComandoComEscopo("(do)"));
        esperar(TokenType.WHILE, "esperado 'while'");
        esperar(TokenType.LPAREN, "esperado '('");
        no.adicionar(analisarExpressao());
        esperar(TokenType.RPAREN, "esperado ')'");
        esperarPontoVirgula();
        return no;
    }

    private ASTNode analisarSwitch(Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.SWITCH_STMT, null, inicio.linha, inicio.coluna);
        esperar(TokenType.LPAREN, "esperado '('");
        no.adicionar(analisarExpressao());
        esperar(TokenType.RPAREN, "esperado ')'");
        esperar(TokenType.LBRACE, "esperado '{'");
        while (!verificarQualquer(TokenType.RBRACE, TokenType.EOF)) {
            if (combinar(TokenType.CASE) || combinar(TokenType.DEFAULT)) {
                Token c = anterior();
                ASTNode item = new ASTNode(c.tipo == TokenType.CASE ? ASTNodeKind.CASE_STMT : ASTNodeKind.DEFAULT_STMT, null, c.linha, c.coluna);
                if (c.tipo == TokenType.CASE) item.adicionar(analisarExpressao());
                if (!combinar(TokenType.COLON)) esperar(TokenType.ARROW, "esperado ':' ou '->'");
                while (!verificarQualquer(TokenType.CASE, TokenType.DEFAULT, TokenType.RBRACE, TokenType.EOF)) item.adicionar(analisarItemBloco());
                no.adicionar(item);
            } else {
                erro("case ou default esperado");
                avancar();
            }
        }
        esperar(TokenType.RBRACE, "esperado '}'");
        return no;
    }

    private ASTNode analisarReturn(Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.RETURN_STMT, null, inicio.linha, inicio.coluna);
        if (!verificar(TokenType.SEMICOLON)) no.adicionar(analisarExpressao());
        esperarPontoVirgula();
        return no;
    }

    private ASTNode analisarThrow(Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.THROW_STMT, null, inicio.linha, inicio.coluna).adicionar(analisarExpressao());
        esperarPontoVirgula();
        return no;
    }

    private ASTNode analisarTry(Token inicio) {
        ASTNode no = new ASTNode(ASTNodeKind.TRY_STMT, null, inicio.linha, inicio.coluna);
        if (combinar(TokenType.LPAREN)) ignorarBalanceado(TokenType.LPAREN, TokenType.RPAREN);
        no.adicionar(analisarBloco(true, "(try)"));
        while (combinar(TokenType.CATCH)) {
            ASTNode c = new ASTNode(ASTNodeKind.CATCH_CLAUSE, null, anterior().linha, anterior().coluna);
            esperar(TokenType.LPAREN, "esperado '('");
            analisarModificadores();
            analisarNomeTipo();
            esperarIdentificador("identificador do catch esperado");
            esperar(TokenType.RPAREN, "esperado ')'");
            c.adicionar(analisarBloco(true, "(catch)"));
            no.adicionar(c);
        }
        if (combinar(TokenType.FINALLY)) no.adicionar(new ASTNode(ASTNodeKind.FINALLY_CLAUSE).adicionar(analisarBloco(true, "(finally)")));
        return no;
    }

    private ASTNode analisarComandoComEscopo(String nome) {
        escopos.entrarEscopo(nome);
        ASTNode resultado = verificar(TokenType.LBRACE) ? analisarBloco(false, null) : analisarComando();
        escopos.sairEscopo();
        return resultado;
    }

    private ASTNode comandoSimples(ASTNodeKind tipo) {
        Token inicio = anterior();
        esperarPontoVirgula();
        return new ASTNode(tipo, null, inicio.linha, inicio.coluna);
    }

    private ASTNode analisarExpressao() {
        return analisarAtribuicao();
    }

    private ASTNode analisarAtribuicao() {
        ASTNode esquerda = analisarCondicional();
        if (ehAtribuicao(atual.tipo)) {
            Token operador = atual;
            avancar();
            return new ASTNode(ASTNodeKind.ASSIGNMENT_EXPR, operador.lexema, operador.linha, operador.coluna).adicionar(esquerda).adicionar(analisarAtribuicao());
        }
        return esquerda;
    }

    private ASTNode analisarCondicional() {
        ASTNode expressao = analisarBinaria(1);
        if (combinar(TokenType.QUESTION)) {
            Token q = anterior();
            ASTNode no = new ASTNode(ASTNodeKind.CONDITIONAL_EXPR, "?:", q.linha, q.coluna).adicionar(expressao).adicionar(analisarExpressao());
            esperar(TokenType.COLON, "esperado ':'");
            no.adicionar(analisarCondicional());
            return no;
        }
        return expressao;
    }

    private ASTNode analisarBinaria(int precMinima) {
        ASTNode esquerda = analisarUnaria();
        while (precedencia(atual.tipo) >= precMinima) {
            Token operador = atual;
            int prec = precedencia(operador.tipo);
            avancar();
            ASTNode direita = analisarBinaria(prec + 1);
            ASTNodeKind tipo = operador.tipo == TokenType.INSTANCEOF ? ASTNodeKind.INSTANCEOF_EXPR : ASTNodeKind.BINARY_EXPR;
            esquerda = new ASTNode(tipo, operador.lexema, operador.linha, operador.coluna).adicionar(esquerda).adicionar(direita);
        }
        return esquerda;
    }

    private ASTNode analisarUnaria() {
        if (verificarQualquer(TokenType.NOT, TokenType.TILDE, TokenType.MINUS, TokenType.PLUS, TokenType.PLUS_PLUS, TokenType.MINUS_MINUS)) {
            Token operador = atual;
            avancar();
            return new ASTNode(ASTNodeKind.UNARY_EXPR, operador.lexema, operador.linha, operador.coluna).adicionar(analisarUnaria());
        }
        return analisarPosFixo();
    }

    private ASTNode analisarPosFixo() {
        ASTNode expressao = analisarPrimario();
        while (true) {
            if (combinar(TokenType.DOT)) {
                Token nome = esperarIdentificador("identificador esperado depois de '.'");
                ASTNode membro = new ASTNode(ASTNodeKind.MEMBER_ACCESS, nome.lexema, nome.linha, nome.coluna).adicionar(expressao);
                if (verificar(TokenType.LPAREN)) membro = finalizarChamada(membro, ASTNodeKind.METHOD_CALL);
                expressao = membro;
            } else if (combinar(TokenType.LPAREN)) {
                expressao = finalizarChamadaAposAbertura(expressao, ASTNodeKind.CALL_EXPR, anterior());
            } else if (combinar(TokenType.LBRACKET)) {
                Token b = anterior();
                expressao = new ASTNode(ASTNodeKind.ARRAY_ACCESS, null, b.linha, b.coluna).adicionar(expressao).adicionar(analisarExpressao());
                esperar(TokenType.RBRACKET, "esperado ']'");
            } else if (combinar(TokenType.DOUBLE_COLON)) {
                Token nome = esperarIdentificador("identificador esperado depois de '::'");
                expressao = new ASTNode(ASTNodeKind.METHOD_REF, nome.lexema, nome.linha, nome.coluna).adicionar(expressao);
            } else if (combinar(TokenType.PLUS_PLUS) || combinar(TokenType.MINUS_MINUS)) {
                expressao = new ASTNode(ASTNodeKind.UNARY_EXPR, anterior().lexema, anterior().linha, anterior().coluna).adicionar(expressao);
            } else {
                break;
            }
        }
        return expressao;
    }

    private ASTNode analisarPrimario() {
        Token t = atual;
        if (combinar(TokenType.INT_LITERAL) || combinar(TokenType.LONG_LITERAL) || combinar(TokenType.FLOAT_LITERAL)
                || combinar(TokenType.DOUBLE_LITERAL) || combinar(TokenType.CHAR_LITERAL) || combinar(TokenType.STRING_LITERAL)
                || combinar(TokenType.TEXT_BLOCK) || combinar(TokenType.BOOLEAN_LITERAL)) {
            return new ASTNode(ASTNodeKind.LITERAL, t.lexema, t.linha, t.coluna);
        }
        if (combinar(TokenType.NULL_LITERAL)) return new ASTNode(ASTNodeKind.NULL_EXPR, "null", t.linha, t.coluna);
        if (combinar(TokenType.THIS)) return new ASTNode(ASTNodeKind.THIS_EXPR, "this", t.linha, t.coluna);
        if (combinar(TokenType.SUPER)) return new ASTNode(ASTNodeKind.SUPER_EXPR, "super", t.linha, t.coluna);
        if (combinar(TokenType.IDENTIFIER)) return new ASTNode(ASTNodeKind.IDENTIFIER, t.lexema, t.linha, t.coluna);
        if (combinar(TokenType.NEW)) return analisarNew(t);
        if (combinar(TokenType.LPAREN)) {
            ASTNode expressao = analisarExpressao();
            esperar(TokenType.RPAREN, "esperado ')'");
            return expressao;
        }
        erro("expressão esperada");
        avancar();
        return new ASTNode(ASTNodeKind.ERROR, t.lexema, t.linha, t.coluna);
    }

    private ASTNode analisarNew(Token inicio) {
        String tipo = analisarNomeTipo();
        if (combinar(TokenType.LPAREN)) {
            ASTNode no = finalizarChamadaAposAbertura(new ASTNode(ASTNodeKind.OBJECT_CREATION, tipo, inicio.linha, inicio.coluna), ASTNodeKind.OBJECT_CREATION, anterior());
            if (verificar(TokenType.LBRACE)) ignorarBalanceado(TokenType.LBRACE, TokenType.RBRACE);
            return no;
        }
        ASTNode no = new ASTNode(ASTNodeKind.ARRAY_CREATION, tipo, inicio.linha, inicio.coluna);
        while (combinar(TokenType.LBRACKET)) {
            if (!verificar(TokenType.RBRACKET)) no.adicionar(analisarExpressao());
            esperar(TokenType.RBRACKET, "esperado ']'");
        }
        if (verificar(TokenType.LBRACE)) ignorarBalanceado(TokenType.LBRACE, TokenType.RBRACE);
        return no;
    }

    private ASTNode finalizarChamada(ASTNode alvo, ASTNodeKind tipo) {
        esperar(TokenType.LPAREN, "esperado '('");
        return finalizarChamadaAposAbertura(alvo, tipo, anterior());
    }

    private ASTNode finalizarChamadaAposAbertura(ASTNode alvo, ASTNodeKind tipo, Token inicio) {
        ASTNode chamada = new ASTNode(tipo, null, inicio.linha, inicio.coluna).adicionar(alvo);
        if (!verificar(TokenType.RPAREN)) {
            do chamada.adicionar(analisarExpressao());
            while (combinar(TokenType.COMMA));
        }
        esperar(TokenType.RPAREN, "esperado ')'");
        return chamada;
    }

    private String analisarNomeTipo() {
        Token inicio = atual;
        StringBuilder sb = new StringBuilder();
        if (ehPrimitivo(atual.tipo) || combinar(TokenType.VOID)) {
            if (sb.length() == 0) {
                sb.append(inicio.lexema);
                if (atual == inicio) avancar();
            }
        } else {
            Token id = esperarIdentificador("tipo esperado");
            sb.append(id.lexema);
            analisarTextoArgumentosTipo(sb);
            while (combinar(TokenType.DOT)) {
                sb.append('.').append(esperarIdentificador("identificador de tipo esperado").lexema);
                analisarTextoArgumentosTipo(sb);
            }
        }
        while (combinar(TokenType.LBRACKET)) {
            esperar(TokenType.RBRACKET, "esperado ']'");
            sb.append("[]");
        }
        return sb.toString();
    }

    private void analisarTextoArgumentosTipo(StringBuilder sb) {
        if (!combinar(TokenType.LT)) return;
        sb.append('<');
        int profundidade = 1;
        while (profundidade > 0 && !verificar(TokenType.EOF)) {
            Token t = atual;
            if (combinar(TokenType.LT)) {
                profundidade++;
                sb.append('<');
            } else if (combinar(TokenType.GT)) {
                profundidade--;
                sb.append('>');
            } else if (combinar(TokenType.RSHIFT)) {
                profundidade -= 2;
                sb.append(">>");
            } else if (combinar(TokenType.URSHIFT)) {
                profundidade -= 3;
                sb.append(">>>");
            } else {
                avancar();
                sb.append(t.lexema);
            }
        }
    }

    private String analisarNomeQualificado() {
        StringBuilder sb = new StringBuilder(esperarIdentificador("identificador esperado").lexema);
        while (combinar(TokenType.DOT)) sb.append('.').append(esperarIdentificador("identificador esperado").lexema);
        return sb.toString();
    }

    private void analisarParametrosTipoSeExistir(ASTNode no) {
        List<String> parametros = analisarParametrosTipoBruto();
        if (!parametros.isEmpty()) no.adicionar(new ASTNode(ASTNodeKind.TYPE_ARGS, String.join(", ", parametros), atual.linha, atual.coluna));
    }

    private List<String> analisarParametrosTipoBruto() {
        List<String> parametros = new ArrayList<>();
        if (!combinar(TokenType.LT)) return parametros;
        StringBuilder sb = new StringBuilder();
        int profundidade = 1;
        while (profundidade > 0 && !verificar(TokenType.EOF)) {
            Token t = atual;
            if (combinar(TokenType.LT)) {
                profundidade++;
                sb.append('<');
            } else if (combinar(TokenType.GT)) {
                profundidade--;
                if (profundidade > 0) sb.append('>');
            } else if (profundidade == 1 && combinar(TokenType.COMMA)) {
                parametros.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                avancar();
                sb.append(t.lexema).append(' ');
            }
        }
        if (sb.length() > 0) parametros.add(sb.toString().trim());
        return parametros;
    }

    private void analisarListaTipos(ASTNode no) {
        do no.adicionar(new ASTNode(ASTNodeKind.TYPE_SPECIFIER, analisarNomeTipo(), atual.linha, atual.coluna));
        while (combinar(TokenType.COMMA));
    }

    private boolean pareceVariavelLocal() {
        if (ehPrimitivo(atual.tipo)) return true;
        return verificar(TokenType.IDENTIFIER) && proximo.tipo == TokenType.IDENTIFIER;
    }

    private void inserirSimbolo(Symbol simbolo, ASTNode modificadores) {
        if (modificadores != null) {
            for (ASTNode m : modificadores.filhos) simbolo.modificadores.add(m.valor);
        }
        if (escopos.inserir(simbolo) == -1) {
            erro("Redeclaração de '" + simbolo.nome + "' no escopo '" + escopos.nomeEscopoAtual() + "'", simbolo.linha, simbolo.coluna);
        }
    }

    private String valorLiteral(ASTNode expressao) {
        return expressao != null && expressao.tipo == ASTNodeKind.LITERAL ? expressao.valor : null;
    }

    private int precedencia(TokenType tipo) {
        switch (tipo) {
            case OR: return 1;
            case AND: return 2;
            case PIPE: return 3;
            case CARET: return 4;
            case AMP: return 5;
            case EQ:
            case NEQ: return 6;
            case LT:
            case GT:
            case LEQ:
            case GEQ:
            case INSTANCEOF: return 7;
            case LSHIFT:
            case RSHIFT:
            case URSHIFT: return 8;
            case PLUS:
            case MINUS: return 9;
            case STAR:
            case SLASH:
            case PERCENT: return 10;
            default: return -1;
        }
    }

    private boolean ehAtribuicao(TokenType tipo) {
        return Arrays.asList(TokenType.ASSIGN, TokenType.PLUS_ASSIGN, TokenType.MINUS_ASSIGN, TokenType.STAR_ASSIGN,
                TokenType.SLASH_ASSIGN, TokenType.PERCENT_ASSIGN, TokenType.AMP_ASSIGN, TokenType.PIPE_ASSIGN,
                TokenType.CARET_ASSIGN, TokenType.LSHIFT_ASSIGN, TokenType.RSHIFT_ASSIGN, TokenType.URSHIFT_ASSIGN).contains(tipo);
    }

    private boolean ehPrimitivo(TokenType tipo) {
        return Arrays.asList(TokenType.INT, TokenType.FLOAT, TokenType.DOUBLE, TokenType.LONG,
                TokenType.SHORT, TokenType.CHAR, TokenType.BOOLEAN, TokenType.BYTE).contains(tipo);
    }

    private boolean ehInicioTipo(TokenType tipo) {
        return ehPrimitivo(tipo) || tipo == TokenType.IDENTIFIER;
    }

    private boolean ehModificador(TokenType tipo) {
        return Arrays.asList(TokenType.PUBLIC, TokenType.PRIVATE, TokenType.PROTECTED, TokenType.STATIC,
                TokenType.FINAL, TokenType.ABSTRACT, TokenType.SYNCHRONIZED, TokenType.NATIVE,
                TokenType.TRANSIENT, TokenType.VOLATILE, TokenType.DEFAULT, TokenType.STRICTFP,
                TokenType.SEALED).contains(tipo);
    }

    private boolean verificar(TokenType tipo) {
        return atual.tipo == tipo;
    }

    private boolean verificarQualquer(TokenType... tipos) {
        for (TokenType tipo : tipos) if (verificar(tipo)) return true;
        return false;
    }

    private boolean combinar(TokenType tipo) {
        if (!verificar(tipo)) return false;
        avancar();
        return true;
    }

    private Token esperar(TokenType tipo, String mensagem) {
        if (verificar(tipo)) {
            Token t = atual;
            avancar();
            return t;
        }
        Token t = atual;
        erro(mensagem, t.linha, t.coluna);
        if (!ehSincronizacao(t.tipo)) avancar();
        return t;
    }

    private Token esperarIdentificador(String mensagem) {
        if (verificar(TokenType.IDENTIFIER)) {
            Token t = atual;
            avancar();
            return t;
        }
        return esperar(TokenType.IDENTIFIER, mensagem);
    }

    private void esperarPontoVirgula() {
        if (combinar(TokenType.SEMICOLON)) return;
        erro("esperado ';'", atual.linha, atual.coluna);
        if (!ehSincronizacao(atual.tipo)) avancar();
    }

    private Token anterior() {
        return tokenAnterior;
    }

    private Token tokenAnterior;

    private void avancar() {
        tokenAnterior = atual;
        atual = proximo;
        proximo = lexer.proximoToken();
    }

    private void ignorarBalanceado(TokenType abre, TokenType fecha) {
        int profundidade = 1;
        while (profundidade > 0 && !verificar(TokenType.EOF)) {
            if (combinar(abre)) profundidade++;
            else if (combinar(fecha)) profundidade--;
            else avancar();
        }
    }

    private void sincronizar() {
        while (!verificar(TokenType.EOF)) {
            if (tokenAnterior != null && tokenAnterior.tipo == TokenType.SEMICOLON) return;
            if (ehSincronizacao(atual.tipo)) return;
            avancar();
        }
    }

    private boolean ehSincronizacao(TokenType tipo) {
        return Arrays.asList(TokenType.SEMICOLON, TokenType.LBRACE, TokenType.RBRACE, TokenType.CLASS,
                TokenType.INTERFACE, TokenType.ENUM, TokenType.IF, TokenType.WHILE, TokenType.FOR,
                TokenType.DO, TokenType.RETURN, TokenType.IMPORT, TokenType.PACKAGE, TokenType.PUBLIC,
                TokenType.PRIVATE, TokenType.PROTECTED, TokenType.EOF).contains(tipo);
    }

    private void erro(String mensagem) {
        erro(mensagem, atual.linha, atual.coluna);
    }

    private void erro(String mensagem, int linha, int coluna) {
        if (erros.size() >= ERROS_MAXIMOS) throw new IllegalStateException("limite máximo de erros excedido");
        erros.add(new ErroParser(mensagem, linha, coluna));
    }
}
