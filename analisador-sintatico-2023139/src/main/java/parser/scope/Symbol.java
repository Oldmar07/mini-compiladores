package parser.scope;

import java.util.ArrayList;
import java.util.List;

public class Symbol {
    public String name;
    public SymbolKind kind;
    public String typeName;
    public String scopeName;
    public int scopeLevel;
    public boolean active = true;
    public List<String> modifiers = new ArrayList<>();
    public int paramCount;
    public int line;
    public int column;
    public int memAddress;
    public int bytesSize;
    public String assignedValue;

    public Symbol(String name, SymbolKind kind, String typeName, int line, int column) {
        this.name = name;
        this.kind = kind;
        this.typeName = typeName == null ? "-" : typeName;
        this.line = line;
        this.column = column;
    }
}
