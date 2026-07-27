package parser.semantic;

public final class SemanticError {
    public final String code;
    public final String message;
    public final int line;
    public final int column;

    public SemanticError(String code, String message, int line, int column) {
        this.code = code;
        this.message = message;
        this.line = line;
        this.column = column;
    }

    public String formattedMessage() {
        return "ERRO SEMÂNTICO [" + code + "] " + message;
    }
}
