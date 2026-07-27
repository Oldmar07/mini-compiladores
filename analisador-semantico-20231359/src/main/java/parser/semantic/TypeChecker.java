package parser.semantic;

import parser.ast.ASTNode;

final class TypeChecker {
    static final String UNKNOWN = "<unknown>";

    String literalType(ASTNode node) {
        String value = node.value == null ? "" : node.value;
        if (value.startsWith("\"") || value.startsWith("\"\"\"")) return "String";
        if (value.startsWith("'")) return "char";
        if ("true".equals(value) || "false".equals(value)) return "boolean";
        String lower = value.toLowerCase();
        if (lower.endsWith("f")) return "float";
        if (lower.endsWith("d")) return "double";
        if (lower.endsWith("l")) return "long";
        if (value.contains(".") || value.contains("e") || value.contains("E")) return "double";
        return "int";
    }

    boolean compatible(String expected, String received) {
        if (UNKNOWN.equals(expected) || UNKNOWN.equals(received) || "null".equals(received)) return true;
        if (normalize(expected).equals(normalize(received))) return true;
        return isNumeric(expected) && isNumeric(received) && numericRank(received) <= numericRank(expected);
    }

    boolean isBoolean(String type) { return "boolean".equals(normalize(type)); }
    boolean isNumeric(String type) { return numericRank(type) >= 0; }

    String binaryType(String operator, String left, String right) {
        if ("==".equals(operator) || "!=".equals(operator) || "<".equals(operator) || "<=".equals(operator)
                || ">".equals(operator) || ">=".equals(operator) || "&&".equals(operator) || "||".equals(operator)
                || "instanceof".equals(operator)) return "boolean";
        if ("+".equals(operator) && ("String".equals(normalize(left)) || "String".equals(normalize(right)))) return "String";
        if (isNumeric(left) && isNumeric(right)) return numericRank(left) >= numericRank(right) ? normalize(left) : normalize(right);
        return UNKNOWN;
    }

    String elementType(String type) { return type != null && type.endsWith("[]") ? type.substring(0, type.length() - 2) : UNKNOWN; }
    String display(String type) { return normalize(type).toUpperCase(); }

    private String normalize(String type) {
        if (type == null) return UNKNOWN;
        if ("java.lang.String".equals(type)) return "String";
        return type.replace("...", "[]");
    }

    private int numericRank(String type) {
        switch (normalize(type)) {
            case "byte": return 0;
            case "short": case "char": return 1;
            case "int": return 2;
            case "long": return 3;
            case "float": return 4;
            case "double": return 5;
            default: return -1;
        }
    }
}
