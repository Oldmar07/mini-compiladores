package parser.semantic;

import java.util.List;

final class FunctionSignature {
    final String returnType;
    final List<String> parameterTypes;

    FunctionSignature(String returnType, List<String> parameterTypes) {
        this.returnType = returnType;
        this.parameterTypes = parameterTypes;
    }
}
