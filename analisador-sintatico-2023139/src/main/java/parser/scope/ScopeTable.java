package parser.scope;

import parser.util.TablePrinter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScopeTable {
    private static class Scope {
        String name;
        int level;
        int offset;
        Scope parent;
        Map<String, Symbol> symbols = new HashMap<>();

        Scope(String name, int level, Scope parent) {
            this.name = name;
            this.level = level;
            this.parent = parent;
        }
    }

    private final List<Symbol> all = new ArrayList<>();
    private Scope current;

    public void init() {
        all.clear();
        current = new Scope("Global", 0, null);
    }

    public void enterScope(String name) {
        String fullName;
        if (current == null) init();
        if (name.startsWith("(")) {
            fullName = current.name + " " + name;
        } else {
            fullName = current.name + "::" + name;
        }
        current = new Scope(fullName, current.level + 1, current);
    }

    public void exitScope() {
        if (current == null || current.parent == null) return;
        for (Symbol symbol : current.symbols.values()) symbol.active = false;
        current = current.parent;
    }

    public int insert(Symbol symbol) {
        if (current == null) init();
        if (current.symbols.containsKey(symbol.name)) return -1;
        symbol.scopeName = current.name;
        symbol.scopeLevel = current.level;
        symbol.bytesSize = sizeOf(symbol.typeName);
        symbol.memAddress = current.offset;
        current.offset += symbol.bytesSize;
        current.symbols.put(symbol.name, symbol);
        all.add(symbol);
        return symbol.memAddress;
    }

    public Symbol lookup(String name) {
        for (Scope s = current; s != null; s = s.parent) {
            Symbol found = s.symbols.get(name);
            if (found != null) return found;
        }
        return null;
    }

    public Symbol lookupCurrent(String name) {
        return current == null ? null : current.symbols.get(name);
    }

    public String currentScopeName() {
        return current == null ? "Global" : current.name;
    }

    public void print() {
        TablePrinter table = new TablePrinter(
                "#", "IDENTIFICADOR", "TIPO_SIMBOLO", "TIPO", "ESCOPO",
                "NIVEL", "ATIVO", "ENDERECO", "TAMANHO", "VALOR", "LINHA", "COLUNA"
        );
        int i = 1;
        for (Symbol s : all) {
            table.addRow(
                    i++,
                    s.name,
                    ptKind(s.kind),
                    s.typeName,
                    s.scopeName,
                    s.scopeLevel,
                    s.active ? "sim" : "nao",
                    String.format("0x%08X", s.memAddress),
                    s.bytesSize,
                    s.assignedValue == null ? "-" : s.assignedValue,
                    s.line,
                    s.column
            );
        }
        table.print();
    }

    private int sizeOf(String type) {
        if (type == null) return 8;
        switch (type.replace("[]", "")) {
            case "boolean": return 1;
            case "byte": return 1;
            case "short": return 2;
            case "char": return 2;
            case "int": return 4;
            case "float": return 4;
            case "long": return 8;
            case "double": return 8;
            default: return 8;
        }
    }

    private String ptKind(SymbolKind kind) {
        switch (kind) {
            case VARIABLE: return "VARIAVEL";
            case METHOD: return "METODO";
            case CLASS: return "CLASSE";
            case INTERFACE: return "INTERFACE";
            case PARAMETER: return "PARAMETRO";
            case FIELD: return "CAMPO";
            case ENUM_CONST: return "ENUM_CONST";
            case CONSTRUCTOR: return "CONSTRUTOR";
            default: return kind.name();
        }
    }
}
