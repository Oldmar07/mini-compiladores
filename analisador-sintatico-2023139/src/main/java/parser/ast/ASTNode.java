package parser.ast;

import java.util.ArrayList;
import java.util.List;

public class ASTNode {
    private static final String RED = "\u001B[31m";
    private static final String RESET = "\u001B[0m";

    public final ASTNodeKind kind;
    public final String value;
    public final int line;
    public final int column;
    public final List<ASTNode> children = new ArrayList<>();

    public ASTNode(ASTNodeKind kind) {
        this(kind, null, -1, -1);
    }

    public ASTNode(ASTNodeKind kind, String value, int line, int column) {
        this.kind = kind;
        this.value = value;
        this.line = line;
        this.column = column;
    }

    public ASTNode add(ASTNode child) {
        if (child != null) children.add(child);
        return this;
    }

    public void print() {
        print(0);
    }

    private void print(int indent) {
        String label = label();
        if (kind == ASTNodeKind.ERROR) label = RED + label + RESET;
        System.out.println("  ".repeat(indent) + label);
        for (ASTNode child : children) child.print(indent + 1);
    }

    private String label() {
        String base = kind.name().toLowerCase();
        return value == null || value.isEmpty() ? base : base + ": " + value;
    }
}
