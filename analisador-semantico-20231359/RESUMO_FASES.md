# Resumo das Três Fases do Compilador

Documento de estudo do mini-compilador (front-end): análise **léxica**, **sintática** e
**semântica**. Baseado no código real do projeto.

---

## Visão geral do pipeline

O ponto de entrada é `parser.Main`. Ele encadeia as três fases numa sequência linear:

```
ficheiro .java (texto)
   │
   ▼  ler bytes UTF-8
[1] AnalisadorLexico ─► List<EntradaTabela> (tokens)
   │        (LegacyLexerAdapter converte para Token do parser novo)
   ▼
[2] Parser ─► ASTNode (árvore) + ScopeTable (tabela de símbolos) + List<ParserError>
   │
   ▼
[3] SemanticAnalyzer.analyze(ast) ─► List<SemanticError>
   │
   ▼
Impressão: AST, tabela de símbolos, TABELA DE ERROS, TABELA DE ERROS SEMÂNTICOS
```

Cada fase recebe a saída da anterior. Nenhuma fase modifica a fase anterior — o semântico
**reconstrói** a sua própria tabela de escopos a partir da AST (não reutiliza a do parser).

| Fase | Ficheiro principal | Entrada | Saída |
| --- | --- | --- | --- |
| 1 — Léxica | `AnalisadorLexico.java` (+ `LegacyLexerAdapter`) | `String` (código-fonte) | `List<EntradaTabela>` (tokens) |
| 2 — Sintática | `Parser.java` | tokens | `ASTNode` + `ScopeTable` + `List<ParserError>` |
| 3 — Semântica | `SemanticAnalyzer.java` | `ASTNode` (AST) | `List<SemanticError>` |

---

## Fase 1 — Análise Léxica

**Função:** transformar o texto-fonte (sequência de caracteres) numa sequência de **tokens**
(unidades léxicas com significado).

| Entrada | Saída |
| --- | --- |
| `String codigoFonte` — conteúdo bruto do ficheiro | `List<EntradaTabela>` — cada entrada tem `lexema`, `código do token`, `linha` |

**Como funciona (AFD — Autômato Finito Determinístico):**

- O método `analex()` lê **caractere a caractere** (`lerCaractere()`) e transita entre estados
  numa variável `estadoAfd`.
- **Estado 0** é o inicial: decide o "tipo" pelo primeiro caractere:
  - letra ou `_` → estado 1 (identificador/palavra reservada)
  - dígito → estado 3 (número; estado 4 se aparecer `.` → `NUMERO_REAL`)
  - `"` → estado 32 (string), `'` → estado 39 (char)
  - operadores compostos: `=`→6, `<`→7, `>`→8, `!`→9, `&`→10, `|`→11, `/`→16
    (que ainda distingue `//` comentário de linha, `/*` bloco, ou `/` divisão)
- **Retrocesso (`voltaCaractere()`):** quando o autômato lê um caractere que já não pertence
  ao token (ex.: o espaço depois de `idade`), devolve-o para a próxima leitura. É o mecanismo
  clássico de *lookahead* de 1 caractere.
- **Palavras reservadas:** ao fechar um identificador, `tokenPalavraReservada()` verifica se o
  lexema é `int`, `while`, `class`, etc. Se não for, vira `IDENTIFICADOR`.
- **Erros léxicos:** caracteres não reconhecidos, string/char não fechados → token
  `TokenTipo.ERRO` (ex.: `&` sozinho, string com quebra de linha).

**O adaptador `LegacyLexerAdapter`** faz a ponte para o parser novo:

- descarta comentários (`COM_LINHA`, `COM_BLOCO`);
- **combina** pares que o léxico gerou separados (`+`+`=` → `PLUS_ASSIGN`, `+`+`+` →
  `PLUS_PLUS`, `:`+`:` → `DOUBLE_COLON`, etc.);
- **mapeia** cada `TokenTipo` legado para o `TokenType` rico do parser.

> Nota: existe também um `Lexer.java` mais moderno, mas o **`Main` usa o `AnalisadorLexico`
> legado** + adaptador. É esse o caminho real de execução.

---

## Fase 2 — Análise Sintática

**Função:** verificar se a sequência de tokens obedece à **gramática** da linguagem e construir
a **AST** (árvore sintática) + preencher a **tabela de símbolos** por escopos.

| Entrada | Saída |
| --- | --- |
| tokens (via `TokenSource.nextToken()`) | `ASTNode` raiz, `ScopeTable`, `List<ParserError>` |

**Técnica:** *recursive descent* (descida recursiva) com **2 tokens de lookahead**
(`current` e `next`). Cada regra da gramática é um método: `parseClassDecl`, `parseMethodDecl`,
`parseStatement`, `parseExpression`, etc.

**Expressões** usam *precedence climbing* (`parseBinary(minPrec)` + tabela `precedence()`):
`||`=1 … `*`/`%`=10. Isto garante que `a + b * c` é lido como `a + (b * c)`.

**Tabela de símbolos durante o parsing:** ao encontrar declarações, o parser chama
`insertSymbol()` → `scopes.insert()`. Cada `enterScope`/`exitScope` cria/fecha um nível
(classe, método, `(if)`, `(for)`, `(block)`…). É aqui que o parser **já deteta redeclarações**.

**Erros de tipo do parser:** `expect(tipo, msg)` — se o token atual não é o esperado, grava um
`ParserError` com linha/coluna.

---

## Fase 3 — Análise Semântica

**Função:** verificar o **significado** — o que a gramática não consegue: existência de
variáveis, compatibilidade de tipos, número de argumentos, etc.

| Entrada | Saída |
| --- | --- |
| `ASTNode` raiz (a AST do parser) | `List<SemanticError>` (código SEM001–SEM012, mensagem, linha, coluna) |

**Como funciona:** é um **visitor** que percorre a AST recursivamente (`visit()` faz *switch*
pelo tipo de nó). Mantém 3 estruturas auxiliares:

- `ScopeManager` (própria `ScopeTable` nova) — resolução de nomes por escopo;
- `Map<Symbol, FunctionSignature> functions` — assinaturas (tipo de retorno + tipos dos
  parâmetros) para validar chamadas;
- `Map<Symbol, Boolean> assigned` — se a variável já recebeu valor (para o SEM010).

**Estratégia em duas passagens** (importante):

1. `declare` de todos os **tipos** de topo (`declareType`);
2. dentro de cada tipo, `predeclareFields` e `predeclareFunction` **antes** de visitar os
   corpos → isto permite chamar um método declarado mais abaixo, ou usar um campo antes da sua
   linha física.

O `TypeChecker` centraliza a lógica de tipos: `literalType` (infere tipo de literais),
`compatible` (compatibilidade com *widening* numérico), `binaryType`, `isBoolean`,
`elementType` (tipo do elemento de vetor).

---

## Tabela de erros semânticos (SEM001–SEM012)

| Código | Validação | Onde é gerado (método) |
| --- | --- | --- |
| **SEM001** | Uso de variável **não declarada** | `identifierType` |
| **SEM002** | **Declaração duplicada** no mesmo escopo | `declare` |
| **SEM003** | Tipos incompatíveis em **inicialização** (`int x = 3.5;`) | `visitLocalDeclaration` / `visitField` |
| **SEM004** | **Atribuição** incompatível (`x = 3.5;`) | `assignmentType` |
| **SEM005** | Chamada de **função inexistente** | `callType` |
| **SEM006** | **Quantidade** inválida de argumentos | `callType` |
| **SEM007** | **Tipo** inválido de argumento | `callType` |
| **SEM008** | Condição **não booleana** em `if`, `while`, `do-while`, `for` | `condition` |
| **SEM009** | Tipo de **retorno** incompatível | `visitReturn` |
| **SEM010** | Leitura de variável local **antes de receber valor** | `identifierType` |
| **SEM011** | **Índice de vetor** diferente de `int` | `arrayAccessType` |
| **SEM012** | Acesso a **vetor não declarado** | `arrayAccessType` |

São aceites **sombreamentos** entre escopos distintos. Declarações repetidas no mesmo escopo
não são aceites. A análise **não é interrompida** no primeiro erro.

---

## Fluxo completo: de um caractere até a tabela de erros semânticos

Seguindo a linha `int x = 3.5;` (atribuição de `double` a `int`):

1. **Léxico** lê `i`,`n`,`t` (estado 1) → ao ler o espaço faz `voltaCaractere()` →
   `tokenPalavraReservada("int")` → token `PR_INT`. Depois `x`→`IDENTIFICADOR`, `=`→`ATRIB`,
   `3.5` (estado 3→4)→`NUMERO_REAL`, `;`→`PONTO_VIRGULA`. Tudo gravado em `EntradaTabela`.
2. **Adaptador** mapeia: `PR_INT`→`INT`, `IDENTIFICADOR`→`IDENTIFIER`, `ATRIB`→`ASSIGN`,
   `NUMERO_REAL`→`DOUBLE_LITERAL`, `PONTO_VIRGULA`→`SEMICOLON`.
3. **Parser** (`parseBlockItem`→`parseLocalVarDecl`) reconhece uma declaração local: tipo
   `"int"`, declarador `x` com filho = expressão `3.5` (nó `LITERAL`). Cria o nó
   `LOCAL_VAR_DECL` e insere o símbolo `x` na tabela.
4. **Semântico** (`visit`→`visitLocalDeclaration`): resolve o tipo real da expressão via
   `expressionType` → `TypeChecker.literalType("3.5")` = `"double"`. Declara `x` como `int`.
   Chama `types.compatible("int", "double")`.
5. `compatible` retorna **false** (`numericRank(double)=5 > numericRank(int)=2` → não cabe).
   Logo `mismatch("SEM003", …)` adiciona um `SemanticError` à lista `errors`.
6. **Main** vê `semanticErrors` não-vazio e imprime a `=== TABELA DE ERROS SEMÂNTICOS ===` com
   código, mensagem, linha, coluna; sai com código `1`.

---

## Modo Pânico (recuperação de erros do parser)

O **modo pânico** é a estratégia de **recuperação de erros do parser** — evita que um erro
sintático provoque uma cascata de erros falsos.

**Mecanismo:** quando o parser encontra um token inesperado, ele:

1. **grava o erro** (`error()`), mas **não para**;
2. **descarta tokens** até chegar a um ponto de "sincronização" seguro, e retoma dali.

Há duas peças:

- **`synchronize()`** — usado após um erro de declaração de tipo em `parseProgram`. Avança até:
  - logo depois de um `;` (fim de instrução), **ou**
  - um token de `isSync()` — pontos de recomeço confiáveis: `;`, `{`, `}`, `class`,
    `interface`, `enum`, `if`, `while`, `for`, `do`, `return`, `import`, `package`, `public`,
    `private`, `protected`, `EOF`.
- **`expect()` / `expectSemicolon()`** — recuperação local: se o token esperado não vier, grava
  o erro e **só avança se o token atual não for de sincronização**
  (`if (!isSync(t.type)) advance();`). Isto evita "comer" um `}` ou `;` que serve para realinhar.

**Limite de segurança:** `MAX_ERRORS = 256` — se ultrapassar, lança exceção (evita loop
infinito de erros).

**Consequência importante:** graças ao modo pânico, o parser **acumula vários erros numa só
execução** e ainda produz uma AST utilizável. Por isso a fase semântica consegue rodar mesmo
com erros sintáticos presentes. O semântico segue a mesma filosofia: **nunca interrompe no
primeiro erro**, acumula tudo em `errors`.

---

## Variáveis: declaradas, não declaradas e redeclaradas

**Variável NÃO declarada (SEM001)** — `identifierType()`:

```java
Symbol symbol = scopes.resolve(node.value);
if (symbol == null) { error("SEM001", …, "Variável 'x' utilizada antes da sua declaração."); ... }
```

`scopes.resolve` sobe a cadeia de escopos (`ScopeTable.lookup`, pai a pai). Se não encontra em
nenhum nível → SEM001.

- Variante para vetores: acesso `v[i]` a vetor não declarado → **SEM012** (`arrayAccessType`).
- Chamada a função inexistente → **SEM005** (`callType`).

**Variável JÁ declarada / redeclaração (SEM002)** — `declare()`:

```java
if (scopes.declare(symbol)) return true;   // insert devolve -1 se já existe no MESMO escopo
error("SEM002", at, "A variável 'x' já foi declarada neste escopo.");
```

A chave é `ScopeTable.insert` → `current.symbols.containsKey(name)` — só compara **dentro do
escopo atual**. Por isso:

- **Sombreamento (shadowing) é permitido:** declarar `x` num bloco interno quando já existe `x`
  num bloco externo é aceite (escopos diferentes).
- **Redeclaração no mesmo escopo é erro.**

> A redeclaração é detetada **duas vezes por caminhos diferentes** — o parser gera um
> `ParserError` ("Redeclaração…") e o semântico gera o SEM002. São tabelas de erros distintas.

**Uso antes de receber valor (SEM010)** — o `Map assigned` marca `true` quando a variável
recebe valor (na declaração com `=`, numa atribuição, ou por ser parâmetro/campo). Ao **ler**
(`writeTarget=false`) uma variável/parâmetro com `assigned=false` → SEM010. Escrever nela (lado
esquerdo de `=`) não dispara o erro e passa a marcá-la como atribuída (`assignmentType`).

---

## Atribuição / inicialização de tipos diferentes

Toda a compatibilidade passa por `TypeChecker.compatible(expected, received)`:

```java
if (UNKNOWN, ou received==null-like, ou "null") → true      // permissivo, evita falsos positivos
if (normalize(expected) == normalize(received)) → true       // mesmo tipo
return isNumeric(...) && numericRank(received) <= numericRank(expected);  // widening
```

**Ranking numérico** (`numericRank`):
`byte`0 < `short`/`char`1 < `int`2 < `long`3 < `float`4 < `double`5.

- **Permitido (widening):** `double d = 3;` (int→double, 2≤5) ✔
- **Erro:** `int x = 3.5;` (double→int, 5≤2 falso) ✘

Os códigos por contexto:

| Situação | Código | Onde |
| --- | --- | --- |
| Inicialização `int x = 3.5;` | **SEM003** | `visitLocalDeclaration` / `visitField` |
| Atribuição `x = 3.5;` | **SEM004** | `assignmentType` |
| `return` de tipo errado | **SEM009** | `visitReturn` (usa `currentReturnType`) |
| Argumento de tipo errado | **SEM007** | `callType` |

A mensagem de SEM004 usa `types.display(...)` que devolve o tipo em MAIÚSCULAS (ex.: "…do tipo
DOUBLE à variável 'x' do tipo INT").

---

## Outros pontos importantes

- **Condição não-booleana (SEM008):** `if`, `while`, `do-while`, `for` — `condition()` exige que
  a expressão resulte em `boolean`. Operadores relacionais/lógicos (`==`, `<`, `&&`…) já
  retornam `boolean` via `binaryType`.
- **Chamadas de função:** `callType` valida em cascata — existência (SEM005), **nº de
  argumentos** (SEM006, via `FunctionSignature.parameterTypes.size()`), e **tipo de cada
  argumento** (SEM007). Só verifica tipos até `min(dados, esperados)` para não rebentar.
- **Índice de vetor (SEM011):** `v[i]` exige `i` do tipo `int`.
- **Concatenação com String:** `binaryType` trata `+` com String como String — evita marcar
  `"x=" + n` como erro.
- **Design tolerante:** o tipo `UNKNOWN` (`<unknown>`) e o tratamento de `null` tornam o
  `compatible` deliberadamente permissivo — a filosofia é **não gerar falsos positivos** quando
  o analisador não tem informação suficiente (ex.: acesso a membros de objetos, `System.out`).
- **Separação de responsabilidades:** `SemanticAnalyzer` (orquestração/visita), `ScopeManager`
  (escopos), `TypeChecker` (regras de tipo), `FunctionSignature` (assinaturas), `SemanticError`
  (diagnóstico). Facilita manutenção e teste.
- **Resultado final:** o programa termina com código de saída `0` só se **não houver** erros
  sintáticos **nem** semânticos; caso contrário, `1`.
