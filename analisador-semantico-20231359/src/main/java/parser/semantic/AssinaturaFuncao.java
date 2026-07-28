package parser.semantic;

import java.util.List;

final class AssinaturaFuncao {
    final String tipoRetorno;
    final List<String> tiposParametros;

    AssinaturaFuncao(String tipoRetorno, List<String> tiposParametros) {
        this.tipoRetorno = tipoRetorno;
        this.tiposParametros = tiposParametros;
    }
}
