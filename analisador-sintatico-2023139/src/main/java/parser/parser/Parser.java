package parser.parser;

import parser.ast.ASTNode;
import parser.ast.ASTNodeKind;
import parser.lexer.Token;
import parser.lexer.TokenSource;
import parser.lexer.TokenType;
import parser.scope.ScopeTable;
import parser.scope.Symbol;
import parser.scope.SymbolKind;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class Parser {
    private static final int MAX_ERRORS = 256;

    private final TokenSource lexer;
    private final ScopeTable scopes = new ScopeTable();
    private final List<ParserError> errors = new ArrayList<>();
    private Token current;
    private Token next;
    private String currentClassName;

    public Parser(TokenSource lexer) {
        this.lexer = lexer;
        scopes.init();
        current = lexer.nextToken();
        next = lexer.nextToken();
    }

    public ScopeTable getScopeTable() {
        return scopes;
    }

    public List<ParserError> getErrors() {
        return errors;
    }

    public ASTNode parseProgram() {
        ASTNode root = new ASTNode(ASTNodeKind.PROGRAM, "programa", 1, 1);
        if (match(TokenType.PACKAGE)) root.add(parsePackageDecl());
        while (check(TokenType.IMPORT)) root.add(parseImportDecl());
        while (!check(TokenType.EOF)) {
            ASTNode type = parseTypeDecl();
            root.add(type);
            if (type.kind == ASTNodeKind.ERROR) synchronize();
        }
        return root;
    }

    private ASTNode parsePackageDecl() {
        Token start = previous();
        String name = parseQualifiedName();
        expectSemicolon();
        return new ASTNode(ASTNodeKind.PACKAGE_DECL, name, start.line, start.column);
    }

    private ASTNode parseImportDecl() {
        Token start = expect(TokenType.IMPORT, "esperado 'import'");
        boolean isStatic = match(TokenType.STATIC);
        String name = parseQualifiedName();
        if (match(TokenType.DOT)) {
            if (match(TokenType.STAR)) name += ".*";
            else error("esperado '*' depois de '.' no import");
        }
        expectSemicolon();
        return new ASTNode(ASTNodeKind.IMPORT_DECL, (isStatic ? "static " : "") + name, start.line, start.column);
    }

    private ASTNode parseTypeDecl() {
        ASTNode modifiers = parseModifiers();
        if (check(TokenType.CLASS)) return parseClassDecl(modifiers);
        if (check(TokenType.INTERFACE)) return parseInterfaceDecl(modifiers);
        if (check(TokenType.ENUM)) return parseEnumDecl(modifiers);
        if (check(TokenType.RECORD)) return parseRecordDecl(modifiers);
        Token bad = current;
        error("declaração de tipo esperada");
        advance();
        return new ASTNode(ASTNodeKind.ERROR, bad.lexeme, bad.line, bad.column);
    }

    private ASTNode parseModifiers() {
        ASTNode node = new ASTNode(ASTNodeKind.MODIFIER_LIST);
        while (isModifier(current.type) || check(TokenType.AT)) {
            Token t = current;
            if (match(TokenType.AT)) {
                String annotation = "@" + expectIdentifier("identificador da anotação esperado").lexeme;
                node.add(new ASTNode(ASTNodeKind.MODIFIER, annotation, t.line, t.column));
                if (match(TokenType.LPAREN)) skipBalanced(TokenType.LPAREN, TokenType.RPAREN);
            } else {
                advance();
                node.add(new ASTNode(ASTNodeKind.MODIFIER, t.lexeme, t.line, t.column));
            }
        }
        return node;
    }

    private ASTNode parseClassDecl(ASTNode modifiers) {
        Token start = expect(TokenType.CLASS, "esperado 'class'");
        Token name = expectIdentifier("identificador da classe esperado");
        insertSymbol(new Symbol(name.lexeme, SymbolKind.CLASS, "-", name.line, name.column), modifiers);
        ASTNode node = new ASTNode(ASTNodeKind.CLASS_DECL, name.lexeme, start.line, start.column).add(modifiers);
        String previousClass = currentClassName;
        currentClassName = name.lexeme;
        parseTypeParamsIfAny(node);
        if (match(TokenType.EXTENDS)) node.add(new ASTNode(ASTNodeKind.TYPE_SPECIFIER, parseTypeName(), current.line, current.column));
        if (match(TokenType.IMPLEMENTS)) parseTypeList(node);
        scopes.enterScope(name.lexeme);
        parseClassBody(node);
        scopes.exitScope();
        currentClassName = previousClass;
        return node;
    }

    private ASTNode parseInterfaceDecl(ASTNode modifiers) {
        Token start = expect(TokenType.INTERFACE, "esperado 'interface'");
        Token name = expectIdentifier("identificador da interface esperado");
        insertSymbol(new Symbol(name.lexeme, SymbolKind.INTERFACE, "-", name.line, name.column), modifiers);
        ASTNode node = new ASTNode(ASTNodeKind.INTERFACE_DECL, name.lexeme, start.line, start.column).add(modifiers);
        parseTypeParamsIfAny(node);
        if (match(TokenType.EXTENDS)) parseTypeList(node);
        scopes.enterScope(name.lexeme);
        parseClassBody(node);
        scopes.exitScope();
        return node;
    }

    private ASTNode parseEnumDecl(ASTNode modifiers) {
        Token start = expect(TokenType.ENUM, "esperado 'enum'");
        Token name = expectIdentifier("identificador do enum esperado");
        insertSymbol(new Symbol(name.lexeme, SymbolKind.CLASS, "-", name.line, name.column), modifiers);
        ASTNode node = new ASTNode(ASTNodeKind.ENUM_DECL, name.lexeme, start.line, start.column).add(modifiers);
        if (match(TokenType.IMPLEMENTS)) parseTypeList(node);
        scopes.enterScope(name.lexeme);
        expect(TokenType.LBRACE, "esperado '{'");
        while (!checkAny(TokenType.RBRACE, TokenType.EOF, TokenType.SEMICOLON)) {
            Token c = expectIdentifier("constante de enum esperada");
            Symbol s = new Symbol(c.lexeme, SymbolKind.ENUM_CONST, name.lexeme, c.line, c.column);
            insertSymbol(s, null);
            node.add(new ASTNode(ASTNodeKind.IDENTIFIER, c.lexeme, c.line, c.column));
            if (match(TokenType.LPAREN)) skipBalanced(TokenType.LPAREN, TokenType.RPAREN);
            if (check(TokenType.LBRACE)) skipBalanced(TokenType.LBRACE, TokenType.RBRACE);
            if (!match(TokenType.COMMA)) break;
        }
        if (match(TokenType.SEMICOLON)) {
            while (!checkAny(TokenType.RBRACE, TokenType.EOF)) node.add(parseClassMember());
        }
        expect(TokenType.RBRACE, "esperado '}'");
        scopes.exitScope();
        return node;
    }

    private ASTNode parseRecordDecl(ASTNode modifiers) {
        Token start = expect(TokenType.RECORD, "esperado 'record'");
        Token name = expectIdentifier("identificador do record esperado");
        insertSymbol(new Symbol(name.lexeme, SymbolKind.CLASS, "-", name.line, name.column), modifiers);
        ASTNode node = new ASTNode(ASTNodeKind.RECORD_DECL, name.lexeme, start.line, start.column).add(modifiers);
        scopes.enterScope(name.lexeme);
        if (match(TokenType.LPAREN) && !check(TokenType.RPAREN)) {
            node.add(parseParamList(TokenType.RPAREN));
            expect(TokenType.RPAREN, "esperado ')'");
        } else {
            expect(TokenType.RPAREN, "esperado ')'");
        }
        if (match(TokenType.IMPLEMENTS)) parseTypeList(node);
        parseClassBody(node);
        scopes.exitScope();
        return node;
    }

    private void parseClassBody(ASTNode node) {
        expect(TokenType.LBRACE, "esperado '{'");
        while (!checkAny(TokenType.RBRACE, TokenType.EOF)) {
            if (match(TokenType.SEMICOLON)) continue;
            node.add(parseClassMember());
        }
        expect(TokenType.RBRACE, "esperado '}'");
    }

    private ASTNode parseClassMember() {
        ASTNode modifiers = parseModifiers();
        if (check(TokenType.CLASS) || check(TokenType.INTERFACE) || check(TokenType.ENUM) || check(TokenType.RECORD)) {
            ASTNode nested = parseTypeDecl();
            nested.add(modifiers);
            return nested;
        }
        if (check(TokenType.LBRACE)) return parseBlock(false, "(static)");

        Token first = current;
        List<String> typeParams = parseTypeParamsRaw();
        if (check(TokenType.IDENTIFIER) && current.lexeme.equals(currentClassName) && next.type == TokenType.LPAREN) {
            return parseConstructorDecl(modifiers, typeParams);
        }

        String typeName;
        if (match(TokenType.VOID)) typeName = "void";
        else typeName = parseTypeName();

        Token name = expectIdentifier("identificador de membro esperado");
        if (check(TokenType.LPAREN)) return parseMethodDecl(modifiers, typeParams, typeName, name);
        return parseFieldDecl(modifiers, typeName, name, first);
    }

    private ASTNode parseFieldDecl(ASTNode modifiers, String typeName, Token firstName, Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.FIELD_DECL, typeName, start.line, start.column).add(modifiers);
        parseDeclaratorList(node, typeName, firstName, SymbolKind.FIELD);
        expectSemicolon();
        return node;
    }

    private ASTNode parseMethodDecl(ASTNode modifiers, List<String> typeParams, String typeName, Token name) {
        Symbol symbol = new Symbol(name.lexeme, SymbolKind.METHOD, typeName, name.line, name.column);
        insertSymbol(symbol, modifiers);
        ASTNode node = new ASTNode(ASTNodeKind.METHOD_DECL, name.lexeme, name.line, name.column).add(modifiers);
        node.add(new ASTNode(ASTNodeKind.TYPE_SPECIFIER, typeName, name.line, name.column));
        scopes.enterScope(name.lexeme);
        ASTNode params = parseParametersAndThrows(symbol);
        node.add(params);
        if (check(TokenType.LBRACE)) node.add(parseBlock(false, null));
        else expectSemicolon();
        scopes.exitScope();
        return node;
    }

    private ASTNode parseConstructorDecl(ASTNode modifiers, List<String> typeParams) {
        Token name = expectIdentifier("identificador do construtor esperado");
        Symbol symbol = new Symbol(name.lexeme, SymbolKind.CONSTRUCTOR, name.lexeme, name.line, name.column);
        insertSymbol(symbol, modifiers);
        ASTNode node = new ASTNode(ASTNodeKind.CONSTRUCTOR_DECL, name.lexeme, name.line, name.column).add(modifiers);
        scopes.enterScope(name.lexeme);
        node.add(parseParametersAndThrows(symbol));
        node.add(parseBlock(false, null));
        scopes.exitScope();
        return node;
    }

    private ASTNode parseParametersAndThrows(Symbol owner) {
        expect(TokenType.LPAREN, "esperado '('");
        ASTNode params = new ASTNode(ASTNodeKind.PARAM_LIST);
        if (!check(TokenType.RPAREN)) params = parseParamList(TokenType.RPAREN);
        expect(TokenType.RPAREN, "esperado ')'");
        owner.paramCount = params.children.size();
        if (match(TokenType.THROWS)) {
            do {
                parseTypeName();
            } while (match(TokenType.COMMA));
        }
        return params;
    }

    private ASTNode parseParamList(TokenType end) {
        ASTNode list = new ASTNode(ASTNodeKind.PARAM_LIST);
        do {
            ASTNode modifiers = parseModifiers();
            String type = parseTypeName();
            if (match(TokenType.ELLIPSIS)) type += "...";
            Token name = expectIdentifier("identificador do parâmetro esperado");
            while (match(TokenType.LBRACKET)) {
                expect(TokenType.RBRACKET, "esperado ']'");
                type += "[]";
            }
            Symbol p = new Symbol(name.lexeme, SymbolKind.PARAMETER, type, name.line, name.column);
            insertSymbol(p, modifiers);
            list.add(new ASTNode(ASTNodeKind.PARAM, name.lexeme + ": " + type, name.line, name.column).add(modifiers));
        } while (match(TokenType.COMMA) && !check(end));
        return list;
    }

    private ASTNode parseBlock(boolean createScope, String scopeName) {
        Token start = expect(TokenType.LBRACE, "esperado '{'");
        if (createScope) scopes.enterScope(scopeName == null ? "(block)" : scopeName);
        ASTNode node = new ASTNode(ASTNodeKind.BLOCK, null, start.line, start.column);
        while (!checkAny(TokenType.RBRACE, TokenType.EOF)) node.add(parseBlockItem());
        expect(TokenType.RBRACE, "esperado '}'");
        if (createScope) scopes.exitScope();
        return node;
    }

    private ASTNode parseBlockItem() {
        ASTNode modifiers = parseModifiers();
        if (isTypeStart(current.type) && looksLikeLocalVar()) return parseLocalVarDecl(modifiers);
        if (!modifiers.children.isEmpty()) error("modificador sem declaração local");
        return parseStatement();
    }

    private ASTNode parseLocalVarDecl(ASTNode modifiers) {
        Token start = current;
        String type = parseTypeName();
        Token first = expectIdentifier("identificador da variável esperado");
        ASTNode node = new ASTNode(ASTNodeKind.LOCAL_VAR_DECL, type, start.line, start.column).add(modifiers);
        parseDeclaratorList(node, type, first, SymbolKind.VARIABLE);
        expectSemicolon();
        return node;
    }

    private void parseDeclaratorList(ASTNode node, String type, Token first, SymbolKind kind) {
        Token name = first;
        while (true) {
            String declaredType = type;
            while (match(TokenType.LBRACKET)) {
                expect(TokenType.RBRACKET, "esperado ']'");
                declaredType += "[]";
            }
            String assigned = null;
            ASTNode decl = new ASTNode(ASTNodeKind.DECLARATOR, name.lexeme, name.line, name.column);
            if (match(TokenType.ASSIGN)) {
                ASTNode expr = parseExpression();
                assigned = literalValue(expr);
                decl.add(expr);
            }
            Symbol s = new Symbol(name.lexeme, kind, declaredType, name.line, name.column);
            s.assignedValue = assigned;
            insertSymbol(s, null);
            node.add(decl);
            if (!match(TokenType.COMMA)) break;
            name = expectIdentifier("identificador esperado depois de ','");
        }
    }

    private ASTNode parseStatement() {
        if (check(TokenType.LBRACE)) return parseBlock(true, "(block)");
        if (match(TokenType.IF)) return parseIf(previous());
        if (match(TokenType.WHILE)) return parseWhile(previous());
        if (match(TokenType.FOR)) return parseFor(previous());
        if (match(TokenType.DO)) return parseDo(previous());
        if (match(TokenType.SWITCH)) return parseSwitch(previous());
        if (match(TokenType.RETURN)) return parseReturn(previous());
        if (match(TokenType.BREAK)) return simpleStatement(ASTNodeKind.BREAK_STMT);
        if (match(TokenType.CONTINUE)) return simpleStatement(ASTNodeKind.CONTINUE_STMT);
        if (match(TokenType.THROW)) return parseThrow(previous());
        if (match(TokenType.TRY)) return parseTry(previous());
        if (match(TokenType.SEMICOLON)) return new ASTNode(ASTNodeKind.EXPR_STMT);
        ASTNode expr = parseExpression();
        expectSemicolon();
        return new ASTNode(ASTNodeKind.EXPR_STMT).add(expr);
    }

    private ASTNode parseIf(Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.IF_STMT, null, start.line, start.column);
        expect(TokenType.LPAREN, "esperado '('");
        node.add(parseExpression());
        expect(TokenType.RPAREN, "esperado ')'");
        node.add(parseScopedStatement("(if)"));
        if (match(TokenType.ELSE)) node.add(parseScopedStatement("(else)"));
        return node;
    }

    private ASTNode parseWhile(Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.WHILE_STMT, null, start.line, start.column);
        expect(TokenType.LPAREN, "esperado '('");
        node.add(parseExpression());
        expect(TokenType.RPAREN, "esperado ')'");
        node.add(parseScopedStatement("(while)"));
        return node;
    }

    private ASTNode parseFor(Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.FOR_STMT, null, start.line, start.column);
        expect(TokenType.LPAREN, "esperado '('");
        scopes.enterScope("(for)");
        ASTNode modifiers = parseModifiers();
        if (isTypeStart(current.type) && looksLikeLocalVar()) {
            String type = parseTypeName();
            Token name = expectIdentifier("identificador esperado no for-each");
            if (match(TokenType.COLON)) {
                node = new ASTNode(ASTNodeKind.ENHANCED_FOR_STMT, null, start.line, start.column);
                insertSymbol(new Symbol(name.lexeme, SymbolKind.VARIABLE, type, name.line, name.column), modifiers);
                node.add(parseExpression());
                expect(TokenType.RPAREN, "esperado ')'");
                node.add(parseStatement());
            } else {
                ASTNode init = new ASTNode(ASTNodeKind.LOCAL_VAR_DECL, type, start.line, start.column).add(modifiers);
                parseDeclaratorList(init, type, name, SymbolKind.VARIABLE);
                node.add(init);
                expectSemicolon();
                if (!check(TokenType.SEMICOLON)) node.add(parseExpression());
                expectSemicolon();
                if (!check(TokenType.RPAREN)) node.add(parseExpression());
                expect(TokenType.RPAREN, "esperado ')'");
                node.add(parseStatement());
            }
        } else {
            if (!check(TokenType.SEMICOLON)) {
                node.add(parseExpression());
                expectSemicolon();
            } else expectSemicolon();
            if (!check(TokenType.SEMICOLON)) node.add(parseExpression());
            expectSemicolon();
            if (!check(TokenType.RPAREN)) node.add(parseExpression());
            expect(TokenType.RPAREN, "esperado ')'");
            node.add(parseStatement());
        }
        scopes.exitScope();
        return node;
    }

    private ASTNode parseDo(Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.DO_WHILE_STMT, null, start.line, start.column);
        node.add(parseScopedStatement("(do)"));
        expect(TokenType.WHILE, "esperado 'while'");
        expect(TokenType.LPAREN, "esperado '('");
        node.add(parseExpression());
        expect(TokenType.RPAREN, "esperado ')'");
        expectSemicolon();
        return node;
    }

    private ASTNode parseSwitch(Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.SWITCH_STMT, null, start.line, start.column);
        expect(TokenType.LPAREN, "esperado '('");
        node.add(parseExpression());
        expect(TokenType.RPAREN, "esperado ')'");
        expect(TokenType.LBRACE, "esperado '{'");
        while (!checkAny(TokenType.RBRACE, TokenType.EOF)) {
            if (match(TokenType.CASE) || match(TokenType.DEFAULT)) {
                Token c = previous();
                ASTNode item = new ASTNode(c.type == TokenType.CASE ? ASTNodeKind.CASE_STMT : ASTNodeKind.DEFAULT_STMT, null, c.line, c.column);
                if (c.type == TokenType.CASE) item.add(parseExpression());
                if (!match(TokenType.COLON)) expect(TokenType.ARROW, "esperado ':' ou '->'");
                while (!checkAny(TokenType.CASE, TokenType.DEFAULT, TokenType.RBRACE, TokenType.EOF)) item.add(parseBlockItem());
                node.add(item);
            } else {
                error("case ou default esperado");
                advance();
            }
        }
        expect(TokenType.RBRACE, "esperado '}'");
        return node;
    }

    private ASTNode parseReturn(Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.RETURN_STMT, null, start.line, start.column);
        if (!check(TokenType.SEMICOLON)) node.add(parseExpression());
        expectSemicolon();
        return node;
    }

    private ASTNode parseThrow(Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.THROW_STMT, null, start.line, start.column).add(parseExpression());
        expectSemicolon();
        return node;
    }

    private ASTNode parseTry(Token start) {
        ASTNode node = new ASTNode(ASTNodeKind.TRY_STMT, null, start.line, start.column);
        if (match(TokenType.LPAREN)) skipBalanced(TokenType.LPAREN, TokenType.RPAREN);
        node.add(parseBlock(true, "(try)"));
        while (match(TokenType.CATCH)) {
            ASTNode c = new ASTNode(ASTNodeKind.CATCH_CLAUSE, null, previous().line, previous().column);
            expect(TokenType.LPAREN, "esperado '('");
            parseModifiers();
            parseTypeName();
            expectIdentifier("identificador do catch esperado");
            expect(TokenType.RPAREN, "esperado ')'");
            c.add(parseBlock(true, "(catch)"));
            node.add(c);
        }
        if (match(TokenType.FINALLY)) node.add(new ASTNode(ASTNodeKind.FINALLY_CLAUSE).add(parseBlock(true, "(finally)")));
        return node;
    }

    private ASTNode parseScopedStatement(String name) {
        scopes.enterScope(name);
        ASTNode result = check(TokenType.LBRACE) ? parseBlock(false, null) : parseStatement();
        scopes.exitScope();
        return result;
    }

    private ASTNode simpleStatement(ASTNodeKind kind) {
        Token start = previous();
        expectSemicolon();
        return new ASTNode(kind, null, start.line, start.column);
    }

    private ASTNode parseExpression() {
        return parseAssignment();
    }

    private ASTNode parseAssignment() {
        ASTNode left = parseConditional();
        if (isAssignment(current.type)) {
            Token op = current;
            advance();
            return new ASTNode(ASTNodeKind.ASSIGNMENT_EXPR, op.lexeme, op.line, op.column).add(left).add(parseAssignment());
        }
        return left;
    }

    private ASTNode parseConditional() {
        ASTNode expr = parseBinary(1);
        if (match(TokenType.QUESTION)) {
            Token q = previous();
            ASTNode node = new ASTNode(ASTNodeKind.CONDITIONAL_EXPR, "?:", q.line, q.column).add(expr).add(parseExpression());
            expect(TokenType.COLON, "esperado ':'");
            node.add(parseConditional());
            return node;
        }
        return expr;
    }

    private ASTNode parseBinary(int minPrec) {
        ASTNode left = parseUnary();
        while (precedence(current.type) >= minPrec) {
            Token op = current;
            int prec = precedence(op.type);
            advance();
            ASTNode right = parseBinary(prec + 1);
            ASTNodeKind kind = op.type == TokenType.INSTANCEOF ? ASTNodeKind.INSTANCEOF_EXPR : ASTNodeKind.BINARY_EXPR;
            left = new ASTNode(kind, op.lexeme, op.line, op.column).add(left).add(right);
        }
        return left;
    }

    private ASTNode parseUnary() {
        if (checkAny(TokenType.NOT, TokenType.TILDE, TokenType.MINUS, TokenType.PLUS, TokenType.PLUS_PLUS, TokenType.MINUS_MINUS)) {
            Token op = current;
            advance();
            return new ASTNode(ASTNodeKind.UNARY_EXPR, op.lexeme, op.line, op.column).add(parseUnary());
        }
        return parsePostfix();
    }

    private ASTNode parsePostfix() {
        ASTNode expr = parsePrimary();
        while (true) {
            if (match(TokenType.DOT)) {
                Token name = expectIdentifier("identificador esperado depois de '.'");
                ASTNode member = new ASTNode(ASTNodeKind.MEMBER_ACCESS, name.lexeme, name.line, name.column).add(expr);
                if (check(TokenType.LPAREN)) member = finishCall(member, ASTNodeKind.METHOD_CALL);
                expr = member;
            } else if (match(TokenType.LPAREN)) {
                expr = finishCallAfterOpen(expr, ASTNodeKind.CALL_EXPR, previous());
            } else if (match(TokenType.LBRACKET)) {
                Token b = previous();
                expr = new ASTNode(ASTNodeKind.ARRAY_ACCESS, null, b.line, b.column).add(expr).add(parseExpression());
                expect(TokenType.RBRACKET, "esperado ']'");
            } else if (match(TokenType.DOUBLE_COLON)) {
                Token name = expectIdentifier("identificador esperado depois de '::'");
                expr = new ASTNode(ASTNodeKind.METHOD_REF, name.lexeme, name.line, name.column).add(expr);
            } else if (match(TokenType.PLUS_PLUS) || match(TokenType.MINUS_MINUS)) {
                expr = new ASTNode(ASTNodeKind.UNARY_EXPR, previous().lexeme, previous().line, previous().column).add(expr);
            } else {
                break;
            }
        }
        return expr;
    }

    private ASTNode parsePrimary() {
        Token t = current;
        if (match(TokenType.INT_LITERAL) || match(TokenType.LONG_LITERAL) || match(TokenType.FLOAT_LITERAL)
                || match(TokenType.DOUBLE_LITERAL) || match(TokenType.CHAR_LITERAL) || match(TokenType.STRING_LITERAL)
                || match(TokenType.TEXT_BLOCK) || match(TokenType.BOOLEAN_LITERAL)) {
            return new ASTNode(ASTNodeKind.LITERAL, t.lexeme, t.line, t.column);
        }
        if (match(TokenType.NULL_LITERAL)) return new ASTNode(ASTNodeKind.NULL_EXPR, "null", t.line, t.column);
        if (match(TokenType.THIS)) return new ASTNode(ASTNodeKind.THIS_EXPR, "this", t.line, t.column);
        if (match(TokenType.SUPER)) return new ASTNode(ASTNodeKind.SUPER_EXPR, "super", t.line, t.column);
        if (match(TokenType.IDENTIFIER)) return new ASTNode(ASTNodeKind.IDENTIFIER, t.lexeme, t.line, t.column);
        if (match(TokenType.NEW)) return parseNew(t);
        if (match(TokenType.LPAREN)) {
            ASTNode expr = parseExpression();
            expect(TokenType.RPAREN, "esperado ')'");
            return expr;
        }
        error("expressão esperada");
        advance();
        return new ASTNode(ASTNodeKind.ERROR, t.lexeme, t.line, t.column);
    }

    private ASTNode parseNew(Token start) {
        String type = parseTypeName();
        if (match(TokenType.LPAREN)) {
            ASTNode node = finishCallAfterOpen(new ASTNode(ASTNodeKind.OBJECT_CREATION, type, start.line, start.column), ASTNodeKind.OBJECT_CREATION, previous());
            if (check(TokenType.LBRACE)) skipBalanced(TokenType.LBRACE, TokenType.RBRACE);
            return node;
        }
        ASTNode node = new ASTNode(ASTNodeKind.ARRAY_CREATION, type, start.line, start.column);
        while (match(TokenType.LBRACKET)) {
            if (!check(TokenType.RBRACKET)) node.add(parseExpression());
            expect(TokenType.RBRACKET, "esperado ']'");
        }
        if (check(TokenType.LBRACE)) skipBalanced(TokenType.LBRACE, TokenType.RBRACE);
        return node;
    }

    private ASTNode finishCall(ASTNode callee, ASTNodeKind kind) {
        expect(TokenType.LPAREN, "esperado '('");
        return finishCallAfterOpen(callee, kind, previous());
    }

    private ASTNode finishCallAfterOpen(ASTNode callee, ASTNodeKind kind, Token start) {
        ASTNode call = new ASTNode(kind, null, start.line, start.column).add(callee);
        if (!check(TokenType.RPAREN)) {
            do call.add(parseExpression());
            while (match(TokenType.COMMA));
        }
        expect(TokenType.RPAREN, "esperado ')'");
        return call;
    }

    private String parseTypeName() {
        Token start = current;
        StringBuilder sb = new StringBuilder();
        if (isPrimitive(current.type) || match(TokenType.VOID)) {
            if (sb.length() == 0) {
                sb.append(start.lexeme);
                if (current == start) advance();
            }
        } else {
            Token id = expectIdentifier("tipo esperado");
            sb.append(id.lexeme);
            parseTypeArgsText(sb);
            while (match(TokenType.DOT)) {
                sb.append('.').append(expectIdentifier("identificador de tipo esperado").lexeme);
                parseTypeArgsText(sb);
            }
        }
        while (match(TokenType.LBRACKET)) {
            expect(TokenType.RBRACKET, "esperado ']'");
            sb.append("[]");
        }
        return sb.toString();
    }

    private void parseTypeArgsText(StringBuilder sb) {
        if (!match(TokenType.LT)) return;
        sb.append('<');
        int depth = 1;
        while (depth > 0 && !check(TokenType.EOF)) {
            Token t = current;
            if (match(TokenType.LT)) {
                depth++;
                sb.append('<');
            } else if (match(TokenType.GT)) {
                depth--;
                sb.append('>');
            } else if (match(TokenType.RSHIFT)) {
                depth -= 2;
                sb.append(">>");
            } else if (match(TokenType.URSHIFT)) {
                depth -= 3;
                sb.append(">>>");
            } else {
                advance();
                sb.append(t.lexeme);
            }
        }
    }

    private String parseQualifiedName() {
        StringBuilder sb = new StringBuilder(expectIdentifier("identificador esperado").lexeme);
        while (match(TokenType.DOT)) sb.append('.').append(expectIdentifier("identificador esperado").lexeme);
        return sb.toString();
    }

    private void parseTypeParamsIfAny(ASTNode node) {
        List<String> params = parseTypeParamsRaw();
        if (!params.isEmpty()) node.add(new ASTNode(ASTNodeKind.TYPE_ARGS, String.join(", ", params), current.line, current.column));
    }

    private List<String> parseTypeParamsRaw() {
        List<String> params = new ArrayList<>();
        if (!match(TokenType.LT)) return params;
        StringBuilder sb = new StringBuilder();
        int depth = 1;
        while (depth > 0 && !check(TokenType.EOF)) {
            Token t = current;
            if (match(TokenType.LT)) {
                depth++;
                sb.append('<');
            } else if (match(TokenType.GT)) {
                depth--;
                if (depth > 0) sb.append('>');
            } else if (depth == 1 && match(TokenType.COMMA)) {
                params.add(sb.toString().trim());
                sb.setLength(0);
            } else {
                advance();
                sb.append(t.lexeme).append(' ');
            }
        }
        if (sb.length() > 0) params.add(sb.toString().trim());
        return params;
    }

    private void parseTypeList(ASTNode node) {
        do node.add(new ASTNode(ASTNodeKind.TYPE_SPECIFIER, parseTypeName(), current.line, current.column));
        while (match(TokenType.COMMA));
    }

    private boolean looksLikeLocalVar() {
        if (isPrimitive(current.type)) return true;
        return check(TokenType.IDENTIFIER) && next.type == TokenType.IDENTIFIER;
    }

    private void insertSymbol(Symbol symbol, ASTNode modifiers) {
        if (modifiers != null) {
            for (ASTNode m : modifiers.children) symbol.modifiers.add(m.value);
        }
        if (scopes.insert(symbol) == -1) {
            error("Redeclaração de '" + symbol.name + "' no escopo '" + scopes.currentScopeName() + "'", symbol.line, symbol.column);
        }
    }

    private String literalValue(ASTNode expr) {
        return expr != null && expr.kind == ASTNodeKind.LITERAL ? expr.value : null;
    }

    private int precedence(TokenType type) {
        switch (type) {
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

    private boolean isAssignment(TokenType type) {
        return Arrays.asList(TokenType.ASSIGN, TokenType.PLUS_ASSIGN, TokenType.MINUS_ASSIGN, TokenType.STAR_ASSIGN,
                TokenType.SLASH_ASSIGN, TokenType.PERCENT_ASSIGN, TokenType.AMP_ASSIGN, TokenType.PIPE_ASSIGN,
                TokenType.CARET_ASSIGN, TokenType.LSHIFT_ASSIGN, TokenType.RSHIFT_ASSIGN, TokenType.URSHIFT_ASSIGN).contains(type);
    }

    private boolean isPrimitive(TokenType type) {
        return Arrays.asList(TokenType.INT, TokenType.FLOAT, TokenType.DOUBLE, TokenType.LONG,
                TokenType.SHORT, TokenType.CHAR, TokenType.BOOLEAN, TokenType.BYTE).contains(type);
    }

    private boolean isTypeStart(TokenType type) {
        return isPrimitive(type) || type == TokenType.IDENTIFIER;
    }

    private boolean isModifier(TokenType type) {
        return Arrays.asList(TokenType.PUBLIC, TokenType.PRIVATE, TokenType.PROTECTED, TokenType.STATIC,
                TokenType.FINAL, TokenType.ABSTRACT, TokenType.SYNCHRONIZED, TokenType.NATIVE,
                TokenType.TRANSIENT, TokenType.VOLATILE, TokenType.DEFAULT, TokenType.STRICTFP,
                TokenType.SEALED).contains(type);
    }

    private boolean check(TokenType type) {
        return current.type == type;
    }

    private boolean checkAny(TokenType... types) {
        for (TokenType type : types) if (check(type)) return true;
        return false;
    }

    private boolean match(TokenType type) {
        if (!check(type)) return false;
        advance();
        return true;
    }

    private Token expect(TokenType type, String message) {
        if (check(type)) {
            Token t = current;
            advance();
            return t;
        }
        Token t = current;
        error(message, t.line, t.column);
        if (!isSync(t.type)) advance();
        return t;
    }

    private Token expectIdentifier(String message) {
        if (check(TokenType.IDENTIFIER)) {
            Token t = current;
            advance();
            return t;
        }
        return expect(TokenType.IDENTIFIER, message);
    }

    private void expectSemicolon() {
        if (match(TokenType.SEMICOLON)) return;
        error("esperado ';'", current.line, current.column);
        if (!isSync(current.type)) advance();
    }

    private Token previous() {
        return previousToken;
    }

    private Token previousToken;

    private void advance() {
        previousToken = current;
        current = next;
        next = lexer.nextToken();
    }

    private void skipBalanced(TokenType open, TokenType close) {
        int depth = 1;
        while (depth > 0 && !check(TokenType.EOF)) {
            if (match(open)) depth++;
            else if (match(close)) depth--;
            else advance();
        }
    }

    private void synchronize() {
        while (!check(TokenType.EOF)) {
            if (previousToken != null && previousToken.type == TokenType.SEMICOLON) return;
            if (isSync(current.type)) return;
            advance();
        }
    }

    private boolean isSync(TokenType type) {
        return Arrays.asList(TokenType.SEMICOLON, TokenType.LBRACE, TokenType.RBRACE, TokenType.CLASS,
                TokenType.INTERFACE, TokenType.ENUM, TokenType.IF, TokenType.WHILE, TokenType.FOR,
                TokenType.DO, TokenType.RETURN, TokenType.IMPORT, TokenType.PACKAGE, TokenType.PUBLIC,
                TokenType.PRIVATE, TokenType.PROTECTED, TokenType.EOF).contains(type);
    }

    private void error(String message) {
        error(message, current.line, current.column);
    }

    private void error(String message, int line, int column) {
        if (errors.size() >= MAX_ERRORS) throw new IllegalStateException("limite máximo de erros excedido");
        errors.add(new ParserError(message, line, column));
    }
}
