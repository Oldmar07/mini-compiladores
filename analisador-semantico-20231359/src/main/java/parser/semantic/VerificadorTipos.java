package parser.semantic;

import parser.ast.ASTNode;

final class VerificadorTipos {
    static final String DESCONHECIDO = "<unknown>";

    String tipoLiteral(ASTNode no) {
        String valor = no.valor == null ? "" : no.valor;
        if (valor.startsWith("\"") || valor.startsWith("\"\"\"")) return "String";
        if (valor.startsWith("'")) return "char";
        if ("true".equals(valor) || "false".equals(valor)) return "boolean";
        String minusculo = valor.toLowerCase();
        if (minusculo.endsWith("f")) return "float";
        if (minusculo.endsWith("d")) return "double";
        if (minusculo.endsWith("l")) return "long";
        if (valor.contains(".") || valor.contains("e") || valor.contains("E")) return "double";
        return "int";
    }

    boolean compativel(String esperado, String recebido) {
        if (DESCONHECIDO.equals(esperado) || DESCONHECIDO.equals(recebido) || "null".equals(recebido)) return true;
        if (normalizar(esperado).equals(normalizar(recebido))) return true;
        return ehNumerico(esperado) && ehNumerico(recebido) && rankNumerico(recebido) <= rankNumerico(esperado);
    }

    boolean ehBooleano(String tipo) { return "boolean".equals(normalizar(tipo)); }
    boolean ehNumerico(String tipo) { return rankNumerico(tipo) >= 0; }

    String tipoBinario(String operador, String esquerda, String direita) {
        if ("==".equals(operador) || "!=".equals(operador) || "<".equals(operador) || "<=".equals(operador)
                || ">".equals(operador) || ">=".equals(operador) || "&&".equals(operador) || "||".equals(operador)
                || "instanceof".equals(operador)) return "boolean";
        if ("+".equals(operador) && ("String".equals(normalizar(esquerda)) || "String".equals(normalizar(direita)))) return "String";
        if (ehNumerico(esquerda) && ehNumerico(direita)) return rankNumerico(esquerda) >= rankNumerico(direita) ? normalizar(esquerda) : normalizar(direita);
        return DESCONHECIDO;
    }

    String tipoElemento(String tipo) { return tipo != null && tipo.endsWith("[]") ? tipo.substring(0, tipo.length() - 2) : DESCONHECIDO; }
    String exibir(String tipo) { return normalizar(tipo).toUpperCase(); }

    private String normalizar(String tipo) {
        if (tipo == null) return DESCONHECIDO;
        if ("java.lang.String".equals(tipo)) return "String";
        return tipo.replace("...", "[]");
    }

    private int rankNumerico(String tipo) {
        switch (normalizar(tipo)) {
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
