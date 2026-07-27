package parser.semantic;

import parser.scope.ScopeTable;
import parser.scope.Symbol;

final class ScopeManager {
    private final ScopeTable table = new ScopeTable();

    ScopeManager() { table.init(); }

    void enter(String name) { table.enterScope(name); }
    void exit() { table.exitScope(); }
    Symbol resolve(String name) { return table.lookup(name); }
    Symbol resolveCurrent(String name) { return table.lookupCurrent(name); }
    boolean declare(Symbol symbol) { return table.insert(symbol) != -1; }
}
