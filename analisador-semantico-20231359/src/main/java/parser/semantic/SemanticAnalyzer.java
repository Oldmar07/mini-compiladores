package parser.semantic;

import parser.ast.ASTNode;
import parser.ast.ASTNodeKind;
import parser.scope.Symbol;
import parser.scope.SymbolKind;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class SemanticAnalyzer {
    private final ScopeManager scopes = new ScopeManager();
    private final TypeChecker types = new TypeChecker();
    private final List<SemanticError> errors = new ArrayList<>();
    private final Map<Symbol, FunctionSignature> functions = new IdentityHashMap<>();
    private final Map<Symbol, Boolean> assigned = new IdentityHashMap<>();
    private String currentReturnType;

    public List<SemanticError> analyze(ASTNode root) {
        errors.clear();
        if (root == null) return errors;
        for (ASTNode child : root.children) if (isType(child)) declareType(child);
        for (ASTNode child : root.children) visit(child);
        return new ArrayList<>(errors);
    }

    private void declareType(ASTNode node) {
        SymbolKind kind = node.kind == ASTNodeKind.INTERFACE_DECL ? SymbolKind.INTERFACE : SymbolKind.CLASS;
        declare(new Symbol(node.value, kind, node.value, node.line, node.column), node);
    }

    private void visit(ASTNode node) {
        if (node == null) return;
        switch (node.kind) {
            case CLASS_DECL: case INTERFACE_DECL: case ENUM_DECL: case RECORD_DECL: visitType(node); break;
            case METHOD_DECL: visitMethod(node); break;
            case CONSTRUCTOR_DECL: visitConstructor(node); break;
            case FIELD_DECL: visitField(node); break;
            case LOCAL_VAR_DECL: visitLocalDeclaration(node); break;
            case BLOCK: visitBlock(node, true); break;
            case IF_STMT: visitConditional(node, "IF"); break;
            case WHILE_STMT: visitConditional(node, "WHILE"); break;
            case DO_WHILE_STMT: visitDoWhile(node); break;
            case FOR_STMT: case ENHANCED_FOR_STMT: visitFor(node); break;
            case RETURN_STMT: visitReturn(node); break;
            case EXPR_STMT: for (ASTNode child : node.children) expressionType(child, false); break;
            default: for (ASTNode child : node.children) visit(child);
        }
    }

    private void visitType(ASTNode node) {
        scopes.enter(node.value);
        for (ASTNode child : node.children) {
            if (child.kind == ASTNodeKind.FIELD_DECL) predeclareFields(child);
            else if (child.kind == ASTNodeKind.METHOD_DECL || child.kind == ASTNodeKind.CONSTRUCTOR_DECL) predeclareFunction(child);
        }
        for (ASTNode child : node.children) {
            if (child.kind != ASTNodeKind.MODIFIER_LIST && child.kind != ASTNodeKind.TYPE_ARGS && child.kind != ASTNodeKind.TYPE_SPECIFIER) visit(child);
        }
        scopes.exit();
    }

    private void predeclareFields(ASTNode declaration) {
        for (ASTNode declarator : declaration.children) if (declarator.kind == ASTNodeKind.DECLARATOR) {
            Symbol symbol = new Symbol(declarator.value, SymbolKind.FIELD, declaration.value, declarator.line, declarator.column);
            if (declare(symbol, declarator)) assigned.put(symbol, true);
        }
    }

    private void predeclareFunction(ASTNode node) {
        String returnType = node.kind == ASTNodeKind.CONSTRUCTOR_DECL ? node.value : typeChild(node);
        SymbolKind kind = node.kind == ASTNodeKind.CONSTRUCTOR_DECL ? SymbolKind.CONSTRUCTOR : SymbolKind.METHOD;
        Symbol symbol = new Symbol(node.value, kind, returnType, node.line, node.column);
        if (declare(symbol, node)) functions.put(symbol, new FunctionSignature(returnType, parameterTypes(node)));
    }

    private void visitField(ASTNode node) {
        for (ASTNode declarator : node.children) if (declarator.kind == ASTNodeKind.DECLARATOR && !declarator.children.isEmpty()) {
            String actual = expressionType(declarator.children.get(0), false);
            if (!types.compatible(node.value, actual)) mismatch("SEM003", declarator, node.value, actual);
        }
    }

    private void visitMethod(ASTNode node) {
        Symbol method = scopes.resolveCurrent(node.value);
        String previous = currentReturnType;
        currentReturnType = method == null ? typeChild(node) : method.typeName;
        scopes.enter(node.value);
        ASTNode params = child(node, ASTNodeKind.PARAM_LIST);
        if (params != null) declareParameters(params);
        ASTNode body = child(node, ASTNodeKind.BLOCK);
        if (body != null) visitBlock(body, false);
        scopes.exit();
        currentReturnType = previous;
    }

    private void visitConstructor(ASTNode node) {
        String previous = currentReturnType;
        currentReturnType = "void";
        scopes.enter(node.value);
        ASTNode params = child(node, ASTNodeKind.PARAM_LIST);
        if (params != null) declareParameters(params);
        ASTNode body = child(node, ASTNodeKind.BLOCK);
        if (body != null) visitBlock(body, false);
        scopes.exit();
        currentReturnType = previous;
    }

    private void declareParameters(ASTNode params) {
        for (ASTNode param : params.children) {
            String[] parts = param.value.split(":\\s*", 2);
            Symbol symbol = new Symbol(parts[0], SymbolKind.PARAMETER, parts.length == 2 ? parts[1] : TypeChecker.UNKNOWN, param.line, param.column);
            if (declare(symbol, param)) assigned.put(symbol, true);
        }
    }

    private void visitBlock(ASTNode block, boolean newScope) {
        if (newScope) scopes.enter("(block)");
        for (ASTNode child : block.children) visit(child);
        if (newScope) scopes.exit();
    }

    private void visitLocalDeclaration(ASTNode node) {
        for (ASTNode declarator : node.children) if (declarator.kind == ASTNodeKind.DECLARATOR) {
            String actual = declarator.children.isEmpty() ? null : expressionType(declarator.children.get(0), false);
            Symbol symbol = new Symbol(declarator.value, SymbolKind.VARIABLE, node.value, declarator.line, declarator.column);
            if (declare(symbol, declarator)) {
                assigned.put(symbol, actual != null);
                if (actual != null && !types.compatible(node.value, actual)) mismatch("SEM003", declarator, node.value, actual);
            }
        }
    }

    private void visitConditional(ASTNode node, String name) {
        if (!node.children.isEmpty()) condition(node.children.get(0), node, name);
        for (int i = 1; i < node.children.size(); i++) visitScoped(node.children.get(i));
    }

    private void visitDoWhile(ASTNode node) {
        if (!node.children.isEmpty()) visitScoped(node.children.get(0));
        if (node.children.size() > 1) condition(node.children.get(1), node, "DO-WHILE");
    }

    private void visitFor(ASTNode node) {
        scopes.enter("(for)");
        int last = node.children.size() - 1;
        if (node.kind == ASTNodeKind.ENHANCED_FOR_STMT) {
            if (!node.children.isEmpty()) expressionType(node.children.get(0), false);
        } else {
            for (int i = 0; i < last; i++) {
                ASTNode child = node.children.get(i);
                if (child.kind == ASTNodeKind.LOCAL_VAR_DECL) visit(child); else expressionType(child, false);
            }
            int candidate = !node.children.isEmpty() && node.children.get(0).kind == ASTNodeKind.LOCAL_VAR_DECL ? 1 : 0;
            if (candidate < last) condition(node.children.get(candidate), node, "FOR");
        }
        if (last >= 0) visitScoped(node.children.get(last));
        scopes.exit();
    }

    private void visitScoped(ASTNode node) {
        if (node.kind == ASTNodeKind.BLOCK) visitBlock(node, true); else { scopes.enter("(statement)"); visit(node); scopes.exit(); }
    }

    private void condition(ASTNode expression, ASTNode owner, String name) {
        String actual = expressionType(expression, false);
        if (!TypeChecker.UNKNOWN.equals(actual) && !types.isBoolean(actual)) {
            error("SEM008", owner.line, owner.column, "A condição do " + name + " deve resultar num valor BOOLEAN.");
        }
    }

    private void visitReturn(ASTNode node) {
        String actual = node.children.isEmpty() ? "void" : expressionType(node.children.get(0), false);
        if (currentReturnType != null && !types.compatible(currentReturnType, actual)) mismatch("SEM009", node, currentReturnType, actual);
    }

    private String expressionType(ASTNode node, boolean writeTarget) {
        if (node == null) return TypeChecker.UNKNOWN;
        switch (node.kind) {
            case LITERAL: return types.literalType(node);
            case NULL_EXPR: return "null";
            case IDENTIFIER: return identifierType(node, writeTarget);
            case ASSIGNMENT_EXPR: return assignmentType(node);
            case BINARY_EXPR: case INSTANCEOF_EXPR:
                return types.binaryType(node.value, expressionType(node.children.get(0), false), expressionType(node.children.get(1), false));
            case UNARY_EXPR: return node.children.isEmpty() ? TypeChecker.UNKNOWN : expressionType(node.children.get(0), "++".equals(node.value) || "--".equals(node.value));
            case CALL_EXPR: return callType(node);
            case METHOD_CALL: for (ASTNode child : node.children) expressionType(child, false); return TypeChecker.UNKNOWN;
            case MEMBER_ACCESS: return memberAccessType(node);
            case ARRAY_ACCESS: return arrayAccessType(node);
            case ARRAY_CREATION: for (ASTNode child : node.children) expressionType(child, false); return node.value + "[]";
            case OBJECT_CREATION:
                for (ASTNode child : node.children) expressionType(child, false);
                return node.value != null ? node.value : (!node.children.isEmpty() ? expressionType(node.children.get(0), false) : TypeChecker.UNKNOWN);
            case CONDITIONAL_EXPR:
                if (node.children.size() > 0) expressionType(node.children.get(0), false);
                String yes = node.children.size() > 1 ? expressionType(node.children.get(1), false) : TypeChecker.UNKNOWN;
                String no = node.children.size() > 2 ? expressionType(node.children.get(2), false) : TypeChecker.UNKNOWN;
                return types.compatible(yes, no) ? yes : TypeChecker.UNKNOWN;
            default:
                for (ASTNode child : node.children) expressionType(child, false);
                return TypeChecker.UNKNOWN;
        }
    }

    private String identifierType(ASTNode node, boolean writeTarget) {
        Symbol symbol = scopes.resolve(node.value);
        if (symbol == null) { error("SEM001", node, "Variável '" + node.value + "' utilizada antes da sua declaração."); return TypeChecker.UNKNOWN; }
        if (!writeTarget && (symbol.kind == SymbolKind.VARIABLE || symbol.kind == SymbolKind.PARAMETER)
                && !Boolean.TRUE.equals(assigned.get(symbol))) error("SEM010", node, "A variável '" + node.value + "' foi utilizada antes de receber um valor.");
        return symbol.typeName;
    }

    private String memberAccessType(ASTNode node) {
        if (node.children.isEmpty()) return TypeChecker.UNKNOWN;
        ASTNode receiver = node.children.get(0);
        if (receiver.kind == ASTNodeKind.IDENTIFIER && "System".equals(receiver.value)) return TypeChecker.UNKNOWN;
        return expressionType(receiver, false);
    }

    private String assignmentType(ASTNode node) {
        if (node.children.size() < 2) return TypeChecker.UNKNOWN;
        ASTNode target = node.children.get(0);
        String expected = expressionType(target, true);
        String actual = expressionType(node.children.get(1), false);
        if (!types.compatible(expected, actual)) error("SEM004", node, "Não é possível atribuir um valor do tipo " + types.display(actual)
                + " à variável '" + target.value + "' do tipo " + types.display(expected) + ".");
        if (target.kind == ASTNodeKind.IDENTIFIER) { Symbol symbol = scopes.resolve(target.value); if (symbol != null) assigned.put(symbol, true); }
        return expected;
    }

    private String arrayAccessType(ASTNode node) {
        if (node.children.size() < 2) return TypeChecker.UNKNOWN;
        ASTNode base = node.children.get(0);
        Symbol symbol = base.kind == ASTNodeKind.IDENTIFIER ? scopes.resolve(base.value) : null;
        if (symbol == null && base.kind == ASTNodeKind.IDENTIFIER) {
            error("SEM012", base, "O vetor '" + base.value + "' não foi declarado.");
        }
        String index = expressionType(node.children.get(1), false);
        if (!TypeChecker.UNKNOWN.equals(index) && !"int".equals(index)) error("SEM011", node, "O índice do vetor deve ser do tipo INT.");
        return symbol == null ? TypeChecker.UNKNOWN : types.elementType(symbol.typeName);
    }

    private String callType(ASTNode node) {
        if (node.children.isEmpty()) return TypeChecker.UNKNOWN;
        ASTNode callee = node.children.get(0);
        if (callee.kind != ASTNodeKind.IDENTIFIER) { for (ASTNode child : node.children) expressionType(child, false); return TypeChecker.UNKNOWN; }
        Symbol symbol = scopes.resolve(callee.value);
        if (symbol == null || (symbol.kind != SymbolKind.METHOD && symbol.kind != SymbolKind.CONSTRUCTOR)) {
            error("SEM005", callee, "A função '" + callee.value + "' não foi declarada.");
            for (int i = 1; i < node.children.size(); i++) expressionType(node.children.get(i), false);
            return TypeChecker.UNKNOWN;
        }
        FunctionSignature signature = functions.get(symbol);
        int given = node.children.size() - 1;
        if (signature != null && signature.parameterTypes.size() != given) error("SEM006", callee, "Quantidade de argumentos inválida para a função '" + callee.value + "'. Esperado: " + signature.parameterTypes.size() + ". Recebido: " + given + ".");
        int checked = signature == null ? 0 : Math.min(given, signature.parameterTypes.size());
        for (int i = 0; i < given; i++) {
            String actual = expressionType(node.children.get(i + 1), false);
            if (i < checked && !types.compatible(signature.parameterTypes.get(i), actual)) error("SEM007", node.children.get(i + 1), "Argumento " + (i + 1) + " incompatível na chamada da função '" + callee.value + "'. Esperado: " + types.display(signature.parameterTypes.get(i)) + ". Recebido: " + types.display(actual) + ".");
        }
        return signature == null ? symbol.typeName : signature.returnType;
    }

    private boolean declare(Symbol symbol, ASTNode at) {
        if (scopes.declare(symbol)) return true;
        error("SEM002", at, "A variável '" + symbol.name + "' já foi declarada neste escopo.");
        return false;
    }

    private void mismatch(String code, ASTNode at, String expected, String actual) {
        String message = "SEM009".equals(code)
                ? "Tipo de retorno incompatível."
                : "Incompatibilidade de tipos.";
        error(code, at, message + " Esperado: " + types.display(expected) + ". Recebido: " + types.display(actual) + ".");
    }

    private void error(String code, ASTNode node, String message) { error(code, node.line, node.column, message); }
    private void error(String code, int line, int column, String message) { errors.add(new SemanticError(code, message, line, column)); }
    private boolean isType(ASTNode node) { return node.kind == ASTNodeKind.CLASS_DECL || node.kind == ASTNodeKind.INTERFACE_DECL || node.kind == ASTNodeKind.ENUM_DECL || node.kind == ASTNodeKind.RECORD_DECL; }
    private ASTNode child(ASTNode node, ASTNodeKind kind) { for (ASTNode child : node.children) if (child.kind == kind) return child; return null; }
    private String typeChild(ASTNode node) { ASTNode type = child(node, ASTNodeKind.TYPE_SPECIFIER); return type == null ? "void" : type.value; }
    private List<String> parameterTypes(ASTNode node) { List<String> result = new ArrayList<>(); ASTNode params = child(node, ASTNodeKind.PARAM_LIST); if (params != null) for (ASTNode param : params.children) { String[] parts = param.value.split(":\\s*", 2); result.add(parts.length == 2 ? parts[1] : TypeChecker.UNKNOWN); } return result; }
}
