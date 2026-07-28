# EXPLAIN.md — Todas as funções do compilador, fase a fase

Este documento lista **todas as funções/métodos** do fluxo realmente
executado pelo mini-compilador (o caminho que começa em
[`parser.Main`](../analisador-sintatico-2023139/src/main/java/parser/Main.java))
e explica o que cada uma faz. Está organizado pelas mesmas 3 fases do
[`FLUXO.md`](FLUXO.md): léxica, sintática e semântica.

---

## FASE 1 — Análise Léxica

### `compilador.AnalisadorLexico`
*(`analisador-sintatico-2023139/src/main/java/compilador/AnalisadorLexico.java`)*

Implementa um lexer artesanal como uma máquina de estados (AFD) que lê o
código carácter a carácter.

| Método | O que faz |
| --- | --- |
| `AnalisadorLexico(String codigoFonte)` | Construtor: guarda o código-fonte e inicializa o cursor (`cursorLexico=0`), a linha (`linhaLida=1`) e a lista de tokens. |
| `lerCaractere()` | Devolve o próximo carácter do código-fonte e avança o cursor; incrementa `linhaLida` ao passar por `\n`. Se já tinha havido um "recuo" (`voltouChar`), devolve o mesmo carácter outra vez em vez de avançar. |
| `voltaCaractere()` | "Devolve" o último carácter lido (lookahead de 1 carácter) — marca `voltouChar = true`, para que a próxima chamada a `lerCaractere()` repita o mesmo carácter; corrige a contagem de linha se o carácter devolvido era `\n`. |
| `gravarTokenLexema(String lexemaBruto, int codigoToken)` | Cria uma `EntradaTabela` (lexema + código do token + linha atual) e acrescenta-a à lista `registroTokens`. |
| `analex()` | O coração do lexer: percorre estados do AFD (0 = inicial, 1 = identificador, 3/4 = número inteiro/real, 32/33 = string, 39/40/41 = char, 43 = comentário de linha, 47/48 = comentário de bloco, 53/54 = anotação `@algo`) até reconhecer um lexema completo, grava-o com `gravarTokenLexema` e devolve o código do token. Cada chamada devolve **um** token. |
| `tokenPalavraReservada(String palavraLida)` | Faz o `switch` que decide se uma sequência de letras é uma palavra reservada (`while`, `if`, `int`, `class`, ...) ou um `IDENTIFICADOR` comum. |
| `tokenizarTudo()` | Chama `analex()` em ciclo até obter `TokenTipo.EOF` — tokeniza o ficheiro inteiro de uma vez. |
| `getTabelaSimbolos()` | Devolve a lista completa de `EntradaTabela` já tokenizadas (usada depois pelo adaptador da fase sintática). |

### `compilador.TokenTipo`
*(constantes inteiras que representam cada tipo de token, ex.: `PR_IF=11`, `MAIS=40`, `ATRIB=50`)*

| Método | O que faz |
| --- | --- |
| `nome(int codigoRecebido)` | Traduz um código numérico de token (ex.: `11`) para o seu nome legível (`"PR_if"`), usado apenas para relatórios/depuração. |

### `compilador.EntradaTabela`
*(um "token" no sentido clássico: lexema + código + linha)*

| Método | O que faz |
| --- | --- |
| `EntradaTabela(String lexemaBruto, int codigoToken, int linhaLida)` | Construtor simples, guarda os 3 campos. |
| `getLexema()` / `getToken()` / `getLinha()` | Getters dos 3 campos. |
| `toString()` | Formata a entrada como uma linha de tabela (`\| lexema \| NOME_TOKEN \| linha \|`) — usado pelo `compilador.Main` legado. |

### `parser.lexer.AdaptadorLexerLegado`
*(faz a ponte entre a Fase 1, orientada a `int`/`EntradaTabela`, e a Fase 2, orientada ao enum `TokenType`/`Token`)*

| Método | O que faz |
| --- | --- |
| `AdaptadorLexerLegado(List<EntradaTabela> tokensLegado)` | Percorre a lista de tokens do lexer legado, ignora comentários (`COM_LINHA`/`COM_BLOCO`), tenta combinar cada token com o seguinte em operadores compostos (via `combinar`) e, se não combinar, mapeia-o individualmente (via `mapear`). Constrói a lista final `List<Token>` que o `Parser` vai consumir. |
| `proximoToken()` | Devolve o próximo `Token` da lista já convertida; se chegou ao fim, devolve sempre um `Token(TokenType.EOF, ...)` repetido (para o parser poder espreitar 2 tokens à frente sem rebentar). |
| `combinar(EntradaTabela primeiro, EntradaTabela segundo)` | Tenta juntar dois tokens legados consecutivos num só token composto (`+=`, `-=`, `++`, `--`, `<<`, `>>`, `->`, `::`); devolve `null` se o par não corresponder a nenhum operador composto conhecido. |
| `mapear(EntradaTabela entrada)` | Converte um único token legado (`TokenTipo.PR_IF`, `TokenTipo.MAIS`, ...) no `TokenType` moderno equivalente (`TokenType.IF`, `TokenType.PLUS`, ...), incluindo distinguir sufixos de literais (`10L` → `LONG_LITERAL`, `1.5f` → `FLOAT_LITERAL`). |
| `palavraChave(String lexema)` | Reconhece palavras-chave modernas que o lexer legado não tinha como palavra reservada própria (`protected`, `interface`, `enum`, `record`, `try`, `catch`, `synchronized`, ...) e devolve o `TokenType` correspondente. |
| `proximoVisivel(List<EntradaTabela> entradas, int inicio)` | A partir de `inicio`, encontra a próxima entrada que não seja comentário — usado para saber com quem tentar `combinar` a seguir. |
| `indiceDe(List<EntradaTabela> entradas, EntradaTabela alvo)` | Encontra o índice de uma entrada específica na lista (comparação por identidade `==`), para o construtor saber quanto avançar depois de combinar dois tokens. |
| `criarToken(TokenType tipo, String lexema, EntradaTabela entrada)` | Fábrica pequena: cria um `Token` novo copiando a linha da `EntradaTabela` de origem. |

### `parser.lexer.Token`, `TokenType`, `TokenSource`

| Elemento | O que faz |
| --- | --- |
| `Token` (classe) | Objeto de valor imutável: `tipo` (`TokenType`), `lexema`, `linha`, `coluna`; `toString()` formata para depuração. |
| `TokenType` (enum) | Todos os tipos de token que o parser moderno entende (palavras-chave, literais, operadores, pontuação). |
| `TokenSource` (interface) | Contrato `Token proximoToken()` — tanto `AdaptadorLexerLegado` como `Lexer` o implementam, para o `Parser` poder trabalhar com qualquer um dos dois sem saber qual está por trás. |

> **Nota:** existe também `parser.lexer.Lexer`, um lexer moderno completo
> (baseado em `String`/posição, não em AFD numerado) que também implementa
> `TokenSource`. **Não é usado no fluxo real** — `parser.Main` usa sempre
> `compilador.AnalisadorLexico` + `AdaptadorLexerLegado`. Está documentado
> por completude: os seus métodos (`proximoToken`, `identificador`,
> `numero`, `textoLiteral`, `blocoTexto`, `caractereLiteral`,
> `ignorarEspacosComentarios`, `observar`, `observarProximo`, `combinar`,
> `avancar`, `estaNoFim`, `pareceDigito`, `criarToken`) seguem o mesmo
> desenho clássico de lexer por posição que se ensina em disciplinas de
> compiladores.

---

## FASE 2 — Análise Sintática

### `parser.parser.Parser`
*(`analisador-sintatico-2023139/src/main/java/parser/parser/Parser.java`, recursive descent, 2 tokens de lookahead — `atual` e `proximo`)*

**Ciclo de vida e utilitários gerais**

| Método | O que faz |
| --- | --- |
| `Parser(TokenSource lexer)` | Construtor: guarda a fonte de tokens, inicializa a `TabelaEscopos` e lê os dois primeiros tokens (`atual`, `proximo`) para ter lookahead pronto. |
| `obterTabelaEscopos()` | Devolve a tabela de símbolos construída durante o parsing. |
| `obterErros()` | Devolve a lista de `ErroParser` (erros sintáticos) acumulados. |
| `verificar(TokenType tipo)` | `true` se o token atual é desse tipo (não consome). |
| `verificarQualquer(TokenType... tipos)` | `true` se o token atual é **algum** dos tipos dados. |
| `combinar(TokenType tipo)` | Se o token atual é desse tipo, consome-o (`avancar()`) e devolve `true`; caso contrário devolve `false` sem consumir. |
| `esperar(TokenType tipo, String mensagem)` | Como `combinar`, mas se o tipo não bater regista um `ErroParser` com a mensagem dada (modo pânico controlado por `ehSincronizacao`). |
| `esperarIdentificador(String mensagem)` | Atalho de `esperar(TokenType.IDENTIFIER, mensagem)`. |
| `esperarPontoVirgula()` | Consome `;`; se não existir, regista erro mas tenta continuar. |
| `anterior()` | Devolve o último token consumido (`tokenAnterior`). |
| `avancar()` | Desloca a janela de lookahead: `tokenAnterior=atual`, `atual=proximo`, e lê um novo `proximo` da fonte de tokens. |
| `ignorarBalanceado(TokenType abre, TokenType fecha)` | Consome tokens até fechar todos os pares abre/fecha balanceados (usado para saltar corpos de anotações e blocos `{}` de enum constants). |
| `sincronizar()` | Modo pânico: avança tokens até encontrar um `;` já consumido ou um token "seguro" (`ehSincronizacao`), para recuperar de um erro sintático e continuar a analisar o resto do ficheiro. |
| `ehSincronizacao(TokenType tipo)` | Lista de tokens considerados pontos seguros para retomar após um erro (`;`, `{`, `}`, `class`, `if`, `return`, ...). |
| `erro(String mensagem)` / `erro(String mensagem, int linha, int coluna)` | Regista um `ErroParser`; para de aceitar novos erros ao atingir `ERROS_MAXIMOS` (256), lançando exceção para não entrar em ciclo infinito. |
| `precedencia(TokenType tipo)` | Tabela de precedência de operadores binários (`\|\|`=1 … `*` `/` `%`=10) usada pelo parser de expressões por precedência de operadores. |
| `ehAtribuicao` / `ehPrimitivo` / `ehInicioTipo` / `ehModificador(TokenType)` | Testes booleanos que classificam um `TokenType` (é operador de atribuição? é tipo primitivo? pode começar um tipo? é modificador como `public`/`static`?). |
| `valorLiteral(ASTNode expressao)` | Se a expressão é um `LITERAL`, devolve o seu texto (usado para guardar o valor inicial de uma variável na tabela de símbolos). |

**Declarações de alto nível**

| Método | O que faz |
| --- | --- |
| `analisarPrograma()` | Ponto de entrada da gramática: `package`? → `import`* → (`class`\|`interface`\|`enum`\|`record`)* até `EOF`. Devolve a raiz da AST. |
| `analisarDeclaracaoPacote()` | Analisa `package nome.qualificado;`. |
| `analisarDeclaracaoImport()` | Analisa `import [static] nome[.{ * }];`. |
| `analisarDeclaracaoTipo()` | Analisa modificadores e decide se é `class`, `interface`, `enum` ou `record`; se não for nenhum, gera um nó `ERROR` e consome o token inválido. |
| `analisarModificadores()` | Consome uma sequência de modificadores (`public`, `static`, `@Anotacao(...)`, ...) e devolve-os como um `MODIFIER_LIST`. |
| `analisarDeclaracaoClasse(modificadores)` | Analisa `class Nome<T> extends X implements Y,Z { corpo }`; regista `Nome` na tabela de símbolos como `CLASS` e abre um novo escopo para o corpo. |
| `analisarDeclaracaoInterface(modificadores)` | Igual para `interface`. |
| `analisarDeclaracaoEnum(modificadores)` | Analisa `enum Nome { CONST1, CONST2(args) ; membros }`; cada constante vira um `Symbol` do tipo `ENUM_CONST`. |
| `analisarDeclaracaoRecord(modificadores)` | Analisa `record Nome(parametros) implements X { corpo }`. |
| `analisarCorpoClasse(no)` | Consome `{` membro* `}`, ignorando `;` soltos. |
| `analisarMembroClasse()` | Decide se o próximo membro é um tipo aninhado, um bloco estático, um construtor (nome igual ao da classe seguido de `(`), um campo ou um método. |
| `analisarDeclaracaoCampo(...)` | Analisa `tipo nome = valor, nome2;` como campo de classe. |
| `analisarDeclaracaoMetodo(...)` | Analisa assinatura + corpo de um método; regista o método na tabela de símbolos e abre escopo próprio para os parâmetros e o corpo. |
| `analisarDeclaracaoConstrutor(...)` | Igual para construtores (`SymbolKind.CONSTRUCTOR`). |
| `analisarParametrosEThrows(dono)` | Analisa `(parametros) throws T1, T2`; guarda a quantidade de parâmetros no `Symbol` do método/construtor (`dono.quantidadeParametros`). |
| `analisarListaParametros(fim)` | Analisa uma lista de parâmetros `tipo nome, tipo nome...`, registando cada um como `Symbol` do tipo `PARAMETER`. |

**Comandos (statements)**

| Método | O que faz |
| --- | --- |
| `analisarBloco(criarEscopo, nomeEscopo)` | Analisa `{ item* }`; abre/fecha um novo escopo só se `criarEscopo` for `true` (evita escopos duplicados quando o chamador já abriu um, p.ex. o corpo de um método). |
| `analisarItemBloco()` | Decide se o próximo item dentro de um bloco é uma declaração de variável local ou um comando comum. |
| `analisarDeclaracaoVariavelLocal(modificadores)` | Analisa `tipo nome = valor, nome2;` dentro de um bloco. |
| `analisarListaDeclaradores(no, tipo, primeiro, categoria)` | Lógica partilhada entre campos e variáveis locais: percorre `nome [= expr], nome2 [= expr2], ...`, cria um `Symbol` por declarador e guarda o valor inicial literal, se existir. |
| `analisarComando()` | O grande `switch` de comandos: bloco, `if`, `while`, `for`, `do`, `switch`, `return`, `break`, `continue`, `throw`, `try`, ou uma expressão solta seguida de `;`. |
| `analisarIf(inicio)` | Analisa `if (cond) então [else senão]`. |
| `analisarWhile(inicio)` | Analisa `while (cond) corpo`. |
| `analisarFor(inicio)` | Analisa tanto o `for` clássico (`init; cond; incremento`) como o for-each (`tipo nome : iteravel`), abrindo um escopo próprio para a variável de controlo. |
| `analisarDo(inicio)` | Analisa `do corpo while (cond);`. |
| `analisarSwitch(inicio)` | Analisa `switch (expr) { case X: ... default: ... }` (aceita `:` ou `->`). |
| `analisarReturn(inicio)` | Analisa `return [expressao];`. |
| `analisarThrow(inicio)` | Analisa `throw expressao;`. |
| `analisarTry(inicio)` | Analisa `try (...) bloco catch(...) bloco* finally bloco?`. |
| `analisarComandoComEscopo(nome)` | Abre um escopo nomeado (ex.: `"(if)"`, `"(while)"`), analisa um único comando ou bloco, e fecha o escopo — usado para o corpo de `if`/`while`/`do` quando não é `{ }` explícito. |
| `comandoSimples(tipo)` | Fábrica para `break;`/`continue;` — consome o `;` e cria o nó do tipo pedido. |

**Expressões (por precedência de operadores)**

| Método | O que faz |
| --- | --- |
| `analisarExpressao()` | Ponto de entrada de qualquer expressão; delega em `analisarAtribuicao()`. |
| `analisarAtribuicao()` | Trata `=`, `+=`, `-=`, etc. (associatividade à direita: `a = b = c`). |
| `analisarCondicional()` | Trata o operador ternário `cond ? a : b`. |
| `analisarBinaria(precMinima)` | Núcleo da precedência de operadores: consome operadores binários enquanto a precedência do token atual for ≥ `precMinima`, chamando-se recursivamente para o lado direito. |
| `analisarUnaria()` | Trata `!`, `~`, unário `-`/`+`, `++x`, `--x`. |
| `analisarPosFixo()` | Trata em cadeia: acesso a membro (`.nome`), chamada de método (`.nome(...)`), chamada direta (`(...)`), acesso a vetor (`[i]`), referência a método (`::nome`) e `x++`/`x--`. |
| `analisarPrimario()` | A base da recursão: literais, `null`, `this`, `super`, identificadores, `new`, ou uma expressão entre parênteses; se nada bater, gera um nó `ERROR`. |
| `analisarNew(inicio)` | Analisa `new Tipo(args)` (criação de objeto) ou `new Tipo[n]` (criação de vetor). |
| `finalizarChamada(alvo, tipo)` / `finalizarChamadaAposAbertura(alvo, tipo, inicio)` | Constroem o nó de chamada (`CALL_EXPR`/`METHOD_CALL`/`OBJECT_CREATION`), consumindo a lista de argumentos separada por vírgulas. |

**Tipos e nomes**

| Método | O que faz |
| --- | --- |
| `analisarNomeTipo()` | Analisa um nome de tipo completo, incluindo genéricos (`Lista<String>`), qualificação por pontos e colchetes de vetor (`int[]`). |
| `analisarTextoArgumentosTipo(sb)` | Consome `<...>` de argumentos de tipo genérico como texto bruto (conta profundidade de `<`/`>`, incluindo `>>` e `>>>`). |
| `analisarNomeQualificado()` | Analisa `a.b.c` (usado em `package`/`import`). |
| `analisarParametrosTipoSeExistir(no)` / `analisarParametrosTipoBruto()` | Analisam parâmetros de tipo genérico de uma declaração (`class Caixa<T extends Comparavel<T>>`) como texto bruto. |
| `analisarListaTipos(no)` | Analisa uma lista de tipos separados por vírgula (usado em `implements`/`extends` de interfaces). |
| `pareceVariavelLocal()` | Heurística: `tipo identificador` (dois identificadores seguidos, ou primitivo seguido de identificador) sugere início de declaração local em vez de uma expressão solta. |
| `inserirSimbolo(simbolo, modificadores)` | Copia os modificadores para o símbolo e tenta inseri-lo na tabela de escopos; se já existir no escopo atual, regista um erro sintático de redeclaração. |

### `parser.parser.ErroParser`
Estrutura simples: `mensagem`, `linha`, `coluna` — um erro sintático.

### `parser.ast.ASTNode`

| Método | O que faz |
| --- | --- |
| `ASTNode(tipo)` / `ASTNode(tipo, valor, linha, coluna)` | Construtores do nó da AST. |
| `adicionar(filho)` | Acrescenta um filho (ignora `null`) e devolve `this`, permitindo encadear chamadas. |
| `imprimir()` / `imprimir(recuo)` | Imprime a árvore com indentação, a vermelho (ANSI) se o nó for `ERROR`. |
| `rotulo()` | Constrói o texto de uma linha da árvore (`tipo: valor` ou só `tipo`). |

### `parser.ast.ASTNodeKind`
Enum com todos os tipos de nó possíveis na AST (`PROGRAM`, `CLASS_DECL`,
`IF_STMT`, `BINARY_EXPR`, `ERROR`, ...) — sem métodos próprios.

### `parser.scope.TabelaEscopos`

| Método | O que faz |
| --- | --- |
| `init()` | Reinicia a tabela e cria o escopo raiz `"Global"`. |
| `entrarEscopo(nome)` | Empilha um novo escopo filho do atual (nome completo tipo `Global::Classe::metodo`). |
| `sairEscopo()` | Marca todos os símbolos do escopo atual como `ativo=false` e volta ao escopo pai. |
| `inserir(simbolo)` | Insere um símbolo no escopo atual; devolve `-1` se já existir um com o mesmo nome nesse escopo (raiz da verificação **b**); caso contrário calcula endereço/tamanho e devolve o endereço atribuído. |
| `procurar(nome)` | Procura um símbolo subindo do escopo atual até à raiz (raiz da verificação **a**). |
| `procurarNoAtual(nome)` | Procura só no escopo atual (sem subir), usado para reencontrar um método já pré-declarado. |
| `nomeEscopoAtual()` | Devolve o nome completo do escopo atual (para mensagens de erro). |
| `imprimir()` | Imprime a tabela de símbolos formatada (via `ImpressoraTabela`). |
| `tamanhoDe(tipo)` | Tamanho em bytes de um tipo primitivo (`boolean`=1, `int`=4, `double`=8, ...), usado para simular endereços de memória. |
| `categoriaPt(categoria)` | Traduz `SymbolKind` para o rótulo em português usado na tabela impressa (`VARIABLE`→`"VARIAVEL"`, ...). |

### `parser.scope.Symbol` / `SymbolKind`
`Symbol` é a estrutura de dados de um símbolo (`nome`, `categoria`, `tipo`,
`nomeEscopo`, `nivelEscopo`, `ativo`, `modificadores`, `quantidadeParametros`,
`linha`, `coluna`, `endereco`, `tamanho`, `valorAtribuido`) — sem lógica além
do construtor. `SymbolKind` é o enum de categorias (`VARIABLE`, `METHOD`,
`CLASS`, `INTERFACE`, `PARAMETER`, `FIELD`, `ENUM_CONST`, `CONSTRUCTOR`).

### `parser.util.ImpressoraTabela`

| Método | O que faz |
| --- | --- |
| `ImpressoraTabela(String... cabecalhos)` | Construtor: guarda os cabeçalhos das colunas. |
| `adicionarLinha(Object... valores)` | Acrescenta uma linha de dados (converte cada valor para `String`, usando `"-"` para `null`). |
| `imprimir()` | Imprime cabeçalho, separador e todas as linhas alinhadas por coluna. |
| `larguras()` | Calcula a largura máxima necessária de cada coluna (olhando cabeçalho + todas as linhas). |
| `imprimirLinha(linha, larguras)` | Imprime uma linha formatada com as larguras calculadas. |
| `imprimirSeparador(larguras)` | Imprime a linha de traços `---` entre cabeçalho e dados. |
| `preencherDireita(valor, largura)` | Preenche uma célula com espaços à direita até à largura da coluna. |
| `repetir(valor, quantidade)` | Utilitário que repete um carácter N vezes (usado para construir o separador). |

---

## FASE 3 — Análise Semântica

### `parser.semantic.AnalisadorSemantico`
*(visitante que percorre a AST inteira uma segunda vez; ver [`FLUXO.md`](FLUXO.md) para o detalhe das verificações a–f)*

| Método | O que faz |
| --- | --- |
| `analisar(raiz)` | Ponto de entrada: limpa erros, pré-declara todos os tipos de topo (classes/interfaces) e depois visita cada declaração; devolve a lista de `ErroSemantico`. |
| `declararTipo(no)` | Regista uma classe/interface de topo na tabela de escopos semântica antes de qualquer visita (para permitir referências para a frente entre classes). |
| `visitar(no)` | Despacho geral: decide qual método `visitarX` chamar conforme o `ASTNodeKind` do nó. |
| `visitarTipo(no)` | Abre escopo da classe/interface/enum/record, pré-declara campos e métodos (para permitir uso antes da declaração textual dentro da própria classe) e depois visita os membros. |
| `predeclararCampos(declaracao)` | Regista cada campo de uma declaração de campo como `Symbol` (`FIELD`) e marca-o como já "atribuído" (campos têm valor por omissão em Java). |
| `predeclararFuncao(no)` | Regista um método/construtor como `Symbol` e guarda a sua `AssinaturaFuncao` (tipo de retorno + tipos dos parâmetros) no mapa `funcoes`. |
| `visitarCampo(no)` | Verificação **c** para campos: compara o tipo declarado com o tipo do inicializador. |
| `visitarMetodo(no)` | Define `tipoRetornoAtual`, abre escopo do método, declara os parâmetros e visita o corpo. |
| `visitarConstrutor(no)` | Igual, mas com `tipoRetornoAtual = "void"`. |
| `declararParametros(parametros)` | Regista cada parâmetro como `Symbol` (`PARAMETER`) e marca-o como já atribuído (parâmetros já têm valor ao entrar no método). |
| `visitarBloco(bloco, novoEscopo)` | Visita cada comando do bloco; abre/fecha escopo próprio se `novoEscopo`. |
| `visitarDeclaracaoLocal(no)` | Verificações **a/b/c** para variáveis locais: regista o símbolo (b), marca se foi atribuída, e compara tipos se houver inicializador (c). |
| `visitarCondicional(no, nome)` | Usado por `if`/`while`: verifica a condição (**f**) e visita os ramos com escopo próprio. |
| `visitarDoWhile(no)` | Verificação **f** para `do...while` (a condição vem depois do corpo). |
| `visitarFor(no)` | Abre escopo próprio para a variável de controlo, trata `for` clássico e for-each, e verifica a condição do meio (**f**) no `for` clássico. |
| `visitarComEscopo(no)` | Auxiliar: visita um comando abrindo um escopo temporário `"(statement)"` se não for já um bloco. |
| `condicao(expressao, dono, nome)` | Implementação central da verificação **f**: tipa a expressão e exige que seja `boolean`. |
| `visitarReturn(no)` | Verifica se o tipo do valor devolvido é compatível com `tipoRetornoAtual` (gera `SEM009`). |
| `tipoExpressao(no, alvoEscrita)` | O "type-checker" da AST: dado qualquer nó de expressão, devolve o seu tipo (e, de caminho, dispara os erros semânticos relevantes). `alvoEscrita` diz se a expressão está a ser escrita (lado esquerdo de `=`) ou lida. |
| `tipoIdentificador(no, alvoEscrita)` | Verificação **a** (SEM001, variável não declarada) e SEM010 (uso antes de receber valor). |
| `tipoAcessoMembro(no)` | Tipo de um acesso `objeto.campo`; trata `System` como caso especial não verificado (`DESCONHECIDO`). |
| `tipoAtribuicao(no)` | Verificação **e** (SEM004): compara tipo do alvo com o tipo do valor atribuído. |
| `tipoAcessoVetor(no)` | Verifica SEM012 (vetor não declarado) e SEM011 (índice não é `int`). |
| `tipoChamada(no)` | Verificação **d** (SEM005 função não declarada, SEM006 nº de argumentos, SEM007 tipo de cada argumento). |
| `declarar(simbolo, em)` | Verificação **b** (SEM002): tenta declarar; se já existir no escopo, regista o erro. |
| `incompatibilidade(codigo, em, esperado, atual)` | Mensagem partilhada para incompatibilidades de tipo (usada por SEM003/SEM009). |
| `erro(codigo, no, mensagem)` / `erro(codigo, linha, coluna, mensagem)` | Registam um `ErroSemantico` na lista de erros. |
| `ehTipo(no)` | `true` se o nó é uma declaração de classe/interface/enum/record. |
| `filhoPorTipo(no, tipo)` | Procura o primeiro filho de um nó com um `ASTNodeKind` específico (ex.: encontrar o `PARAM_LIST` ou o `BLOCK` de um método). |
| `tipoFilho(no)` | Devolve o texto do filho `TYPE_SPECIFIER` de um nó, ou `"void"` se não existir. |
| `tiposParametros(no)` | Extrai a lista de tipos dos parâmetros de uma declaração de método/construtor, a partir do texto `"nome: tipo"` guardado em cada `PARAM`. |

### `parser.semantic.GestorEscopos`
Envolve uma `TabelaEscopos` **própria** da fase semântica (independente da
do `Parser`): `entrar`/`sair` (delegam em `entrarEscopo`/`sairEscopo`),
`resolver`/`resolverAtual` (delegam em `procurar`/`procurarNoAtual`),
`declarar` (delega em `inserir`, devolvendo `true`/`false` em vez do
endereço).

### `parser.semantic.VerificadorTipos`

| Método | O que faz |
| --- | --- |
| `tipoLiteral(no)` | Deduz o tipo de um literal a partir do seu texto (`"..."` → `String`, `'...'` → `char`, `true`/`false` → `boolean`, sufixo `f`/`d`/`l`, ponto ou expoente → `float`/`double`/`long`/`double`, senão `int`). |
| `compativel(esperado, recebido)` | Regra central de compatibilidade: iguais são compatíveis; `DESCONHECIDO`/`null` são sempre compatíveis; caso contrário só numéricos com "rank" menor ou igual. |
| `ehBooleano(tipo)` | `true` se o tipo normalizado é `"boolean"` (usado pela verificação **f**). |
| `ehNumerico(tipo)` | `true` se o tipo tem um rank numérico válido. |
| `tipoBinario(operador, esquerda, direita)` | Tipo do resultado de uma expressão binária: operadores relacionais/lógicos → `boolean`; `+` com pelo menos um `String` → `String`; dois numéricos → o de maior rank; senão `DESCONHECIDO`. |
| `tipoElemento(tipo)` | Remove um `[]` do fim do tipo (tipo do elemento de um vetor). |
| `exibir(tipo)` | Normaliza e passa a maiúsculas, para as mensagens de erro (`"int"` → `"INT"`). |
| `normalizar(tipo)` | Trata `null` como `DESCONHECIDO`, unifica `java.lang.String` com `String`, e `...` (varargs) com `[]`. |
| `rankNumerico(tipo)` | Ordem de "largura" dos tipos numéricos (`byte`=0 … `double`=5); `-1` se não for numérico — usado por `compativel` e `tipoBinario`. |

### `parser.semantic.AssinaturaFuncao`
Estrutura de dados simples: `tipoRetorno` + `tiposParametros` (lista) — sem
lógica além do construtor. Guardada por símbolo de método/construtor no mapa
`funcoes` do `AnalisadorSemantico`.

### `parser.semantic.ErroSemantico`
Estrutura de dados: `codigo` (ex.: `"SEM001"`), `mensagem`, `linha`, `coluna`.
`mensagemFormatada()` devolve `"ERRO SEMÂNTICO [codigo] mensagem"` (método
auxiliar não usado atualmente pela impressão em `parser.Main`, que imprime os
campos diretamente numa tabela).

---

## Orquestração — `parser.Main`

| Passo no `main(String[] args)` | O que faz |
| --- | --- |
| Ler ficheiro (`Files.readAllBytes`) | Lê o `.java` indicado no argumento como texto UTF-8. |
| `AnalisadorLexico` + `tokenizarTudo()` | Executa a **Fase 1**. |
| `new Parser(new AdaptadorLexerLegado(tokens))` + `analisarPrograma()` | Adapta os tokens e executa a **Fase 2**, obtendo a AST. |
| `new AnalisadorSemantico().analisar(ast)` | Executa a **Fase 3**, obtendo a lista de erros semânticos. |
| Impressão das tabelas | Se houver erros sintáticos, imprime `TABELA DE ERROS`; se houver erros semânticos, imprime `TABELA DE ERROS SEMÂNTICOS`; se não houver nenhum, imprime "Código executado sem nenhum erro". |
| `System.exit(...)` | Código de saída `0` se não houve nenhum erro, `1` caso contrário. |

---

## Código legado não utilizado no fluxo principal

Estes ficheiros existem no repositório mas **não fazem parte do caminho de
execução real** (não são chamados a partir de `parser.Main`); estão aqui só
para referência, conforme já documentado nos READMEs do projeto:

- `compilador.AnalisadorSintático` + `compilador.Main` — uma segunda
  implementação completa, mais antiga, de analisador sintático + CLI
  próprios, totalmente independente do `parser.parser.Parser` moderno.
- `parser.lexer.Lexer` — um lexer moderno alternativo (ver nota na Fase 1),
  que nunca é instanciado por `parser.Main`.
