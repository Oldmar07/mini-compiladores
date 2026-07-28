# FLUXO.md — Como as verificações semânticas funcionam nas 3 fases

Este documento explica, com código real do repositório, como as 6 verificações
semânticas pedidas (a–f) atravessam as três fases do mini-compilador: **léxica
→ sintática → semântica**. O ponto de entrada de tudo é
[`parser.Main`](../analisador-sintatico-2023139/src/main/java/parser/Main.java).

## 0. Visão geral do pipeline

```text
código-fonte (.java)
        │
        ▼
FASE 1 — LÉXICA        compilador.AnalisadorLexico
        │               (tokeniza carácter a carácter, DFA)
        ▼
        List<EntradaTabela>  (tokens "brutos": lexema + código numérico + linha)
        │
        ▼
        parser.lexer.AdaptadorLexerLegado
        (converte para Token/TokenType modernos, junta operadores
         compostos como "+=", descarta comentários)
        │
        ▼
FASE 2 — SINTÁTICA      parser.parser.Parser
        │               (parser recursive descent, 2 tokens de lookahead)
        ▼
        ASTNode (AST)  +  TabelaEscopos (tabela de símbolos "sintática":
                          regista onde cada nome foi declarado, deteta
                          redeclaração no mesmo escopo)
        │
        ▼
FASE 3 — SEMÂNTICA      parser.semantic.AnalisadorSemantico
        │               (percorre a AST com GestorEscopos — uma NOVA tabela
        │                de escopos própria da fase semântica — e
        │                VerificadorTipos para decidir compatibilidade)
        ▼
        List<ErroSemantico>  (SEM001 … SEM012)
```

Ponto importante: a fase semântica **não reutiliza** a `TabelaEscopos` que o
`Parser` construiu durante o parsing. `AnalisadorSemantico` cria o seu
próprio `GestorEscopos` (linha 14 de
[`AnalisadorSemantico.java`](src/main/java/parser/semantic/AnalisadorSemantico.java))
e volta a percorrer a AST do zero, declarando os símbolos outra vez à medida
que visita cada nó. É por isso que uma variável usada antes de qualquer
declaração (fase sintática já teria aceite a expressão, sintaticamente é
válida) só é apanhada nesta terceira fase.

Todos os exemplos abaixo usam o ficheiro real de testes
[`analisador-semantico-20231359/tests/SemanticErrors.java`](tests/SemanticErrors.java):

```java
public class SemanticErrors {
    int soma(int a, int b) { return "erro"; }

    void exemplo() {
        x = 10;
        int idade;
        idade = "João";
        float idade;
        int outro = "texto";
        boolean ativo;
        ativo = 10;
        calcularMedia();
        soma("abc");
        if ("texto") { }
        while (25) { }
        int[] idades;
        idades["abc"];
        nomes[0];
        int nome;
        System.out.println(nome);
    }
}
```

Executando:

```powershell
java -cp .\analisador-sintatico-2023139\out parser.Main .\analisador-semantico-20231359\tests\SemanticErrors.java
```

---

## a) Verificação de variável não declarada

**Fase semântica**, em
[`AnalisadorSemantico.tipoIdentificador`](src/main/java/parser/semantic/AnalisadorSemantico.java#L208-L214):

```java
private String tipoIdentificador(ASTNode no, boolean alvoEscrita) {
    Symbol simbolo = escopos.resolver(no.valor);
    if (simbolo == null) { erro("SEM001", no, "Variável '" + no.valor + "' utilizada antes da sua declaração."); return VerificadorTipos.DESCONHECIDO; }
    ...
}
```

`escopos.resolver(nome)` é [`GestorEscopos.resolver`](src/main/java/parser/semantic/GestorEscopos.java#L13),
que delega em [`TabelaEscopos.procurar`](../analisador-sintatico-2023139/src/main/java/parser/scope/TabelaEscopos.java#L63-L69),
que sobe a cadeia de escopos pais (`Escopo.pai`) à procura do nome.

**Rasto completo com `x = 10;` (linha 5 do exemplo):**

1. *Léxica*: `AnalisadorLexico.analex()` lê `x`, cai no estado 1 (identificador),
   não bate com nenhuma palavra reservada em `tokenPalavraReservada`, devolve
   `TokenTipo.IDENTIFICADOR`.
2. *Sintática*: `Parser.analisarComando()` não reconhece `x` como início de
   declaração local (não é seguido de outro identificador), cai em
   `analisarExpressao()` → `analisarAtribuicao()`, que cria um
   `ASTNode(ASTNodeKind.ASSIGNMENT_EXPR, "=", ...)` com filho
   `ASTNode(ASTNodeKind.IDENTIFIER, "x", ...)`. **Nada é inserido na tabela de
   símbolos aqui** — atribuição não é declaração.
3. *Semântica*: `visitar` → `tipoExpressao` (`EXPR_STMT`) → `tipoAtribuicao`
   (linha 223) → `tipoExpressao(alvo, true)` → `tipoIdentificador` →
   `escopos.resolver("x")` devolve `null` → **`SEM001`**.

Saída real do programa: `Variável 'x' utilizada antes da sua declaração.`

---

## b) Verificação de variável declarada duas vezes no mesmo escopo

**Fase semântica**, no par
[`AnalisadorSemantico.declarar`](src/main/java/parser/semantic/AnalisadorSemantico.java#L267-L271):

```java
private boolean declarar(Symbol simbolo, ASTNode em) {
    if (escopos.declarar(simbolo)) return true;
    erro("SEM002", em, "A variável '" + simbolo.nome + "' já foi declarada neste escopo.");
    return false;
}
```

`escopos.declarar` é [`GestorEscopos.declarar`](src/main/java/parser/semantic/GestorEscopos.java#L15),
que chama [`TabelaEscopos.inserir`](../analisador-sintatico-2023139/src/main/java/parser/scope/TabelaEscopos.java#L50-L61):

```java
public int inserir(Symbol simbolo) {
    if (atual == null) init();
    if (atual.simbolos.containsKey(simbolo.nome)) return -1;   // <- já existe neste escopo
    ...
}
```

`inserir` devolve `-1` se o `HashMap` do escopo **atual** já tem uma chave com
esse nome — note que isto só olha para `atual.simbolos`, não para os escopos
pais, por isso *sombreamento* entre escopos diferentes é permitido (uma
variável local pode ter o mesmo nome de um campo da classe).

**Rasto com `int idade; ... float idade;` (linhas 6 e 8):**

1. *Léxica/Sintática*: cada `int idade;` / `float idade;` vira um
   `ASTNode(ASTNodeKind.LOCAL_VAR_DECL, ...)` com um `DECLARATOR` filho
   chamado `idade`. O `Parser` já regista os dois na **sua** `TabelaEscopos`
   sintática (e já rejeitaria a segunda ali, mas isso é outra tabela).
2. *Semântica*: `visitarDeclaracaoLocal` (linha 125) cria um novo `Symbol`
   para cada declarador e chama `declarar(simbolo, declarador)`. Na primeira
   `idade`, `escopos.declarar` insere com sucesso. Na segunda `idade` (mesmo
   escopo `exemplo`), `TabelaEscopos.inserir` encontra a chave já ocupada →
   `-1` → `declarar` devolve `false` → **`SEM002`**.

Saída real: `A variável 'idade' já foi declarada neste escopo.`

---

## c) Incompatibilidade de tipos de dados

**Fase semântica**, verificada em dois pontos que chamam
[`VerificadorTipos.compativel`](src/main/java/parser/semantic/VerificadorTipos.java#L21-L25):

- [`visitarCampo`](src/main/java/parser/semantic/AnalisadorSemantico.java#L79-L84) (campos de classe)
- [`visitarDeclaracaoLocal`](src/main/java/parser/semantic/AnalisadorSemantico.java#L125-L134) (variáveis locais, gera **SEM003**)

```java
boolean compativel(String esperado, String recebido) {
    if (DESCONHECIDO.equals(esperado) || DESCONHECIDO.equals(recebido) || "null".equals(recebido)) return true;
    if (normalizar(esperado).equals(normalizar(recebido))) return true;
    return ehNumerico(esperado) && ehNumerico(recebido) && rankNumerico(recebido) <= rankNumerico(esperado);
}
```

A regra é: tipos iguais são compatíveis; caso contrário só são compatíveis se
ambos forem numéricos e o tipo recebido tiver um "rank" (`byte<short/char<int
<long<float<double`) menor ou igual ao esperado (permite `int x = 5;` mas não
`int x = 5.5;`).

**Rasto com `int outro = "texto";` (linha 9):**

1. *Léxica*: `"texto"` cai no estado 32 do AFD (string), devolve
   `TokenTipo.STRING_LIT`.
2. *Sintática*: `analisarListaDeclaradores` (linha 298) guarda a expressão do
   inicializador como filho do `DECLARATOR`.
3. *Semântica*: `visitarDeclaracaoLocal` chama
   `tipoExpressao(declarador.filhos.get(0), false)` → cai no caso `LITERAL` →
   `VerificadorTipos.tipoLiteral` (linha 8) vê que o valor começa por `"` →
   devolve `"String"`. Depois `tipos.compativel("int", "String")` → tipos
   diferentes e `"String"` não é numérico → `false` → **`SEM003`**.

Saída real: `Incompatibilidade de tipos. Esperado: INT. Recebido: STRING.`

---

## d) Verificação de tipos nos argumentos das funções (métodos)

**Fase semântica**, em
[`AnalisadorSemantico.tipoChamada`](src/main/java/parser/semantic/AnalisadorSemantico.java#L246-L265),
apoiada por [`AssinaturaFuncao`](src/main/java/parser/semantic/AssinaturaFuncao.java)
(guarda tipo de retorno + lista de tipos de parâmetros, construída em
`predeclararFuncao`, linha 72, a partir da assinatura do método na AST):

```java
AssinaturaFuncao assinatura = funcoes.get(simbolo);
int recebidos = no.filhos.size() - 1;
if (assinatura != null && assinatura.tiposParametros.size() != recebidos)
    erro("SEM006", chamado, "Quantidade de argumentos inválida ...");   // quantidade errada
...
for (int i = 0; i < recebidos; i++) {
    String atual = tipoExpressao(no.filhos.get(i + 1), false);
    if (i < verificados && !tipos.compativel(assinatura.tiposParametros.get(i), atual))
        erro("SEM007", ..., "Argumento " + (i + 1) + " incompatível ...");  // tipo errado
}
```

**Rasto com `soma("abc");` (linha 13)**, sabendo que `soma` foi declarada
como `int soma(int a, int b)`:

1. *Sintática*: `analisarPosFixo` (linha 525) vê `IDENTIFIER soma` seguido de
   `(`, chama `finalizarChamada` → `ASTNode(CALL_EXPR)` com filhos
   `[IDENTIFIER soma, LITERAL "abc"]`.
2. *Semântica*: `tipoChamada` resolve `soma` (é `SymbolKind.METHOD`),
   `funcoes.get(simbolo)` devolve a assinatura `(int, int) -> int`.
   `recebidos = 1`, `assinatura.tiposParametros.size() = 2` → **`SEM006`**
   ("Quantidade de argumentos inválida... Esperado: 2. Recebido: 1."). Depois,
   ainda dentro do ciclo, o único argumento dado (`"abc"`, tipo `String`) é
   comparado com o primeiro parâmetro esperado (`int`) → incompatível →
   **`SEM007`** também dispara para esse argumento.

Isto mostra que (d) na prática cobre **duas** verificações complementares:
quantidade de argumentos (SEM006) e tipo de cada argumento (SEM007). O caso
`calcularMedia();` (linha 12, função nunca declarada) cai antes, em
`SEM005` ("A função ... não foi declarada."), porque `escopos.resolver`
nem encontra o símbolo.

---

## e) Verificação de atribuição de um tipo incompatível para outra variável

**Fase semântica**, em
[`AnalisadorSemantico.tipoAtribuicao`](src/main/java/parser/semantic/AnalisadorSemantico.java#L223-L232):

```java
private String tipoAtribuicao(ASTNode no) {
    ASTNode alvo = no.filhos.get(0);
    String esperado = tipoExpressao(alvo, true);          // tipo da variável-alvo
    String atual = tipoExpressao(no.filhos.get(1), false); // tipo do valor atribuído
    if (!tipos.compativel(esperado, atual))
        erro("SEM004", no, "Não é possível atribuir um valor do tipo " + tipos.exibir(atual)
                + " à variável '" + alvo.valor + "' do tipo " + tipos.exibir(esperado) + ".");
    ...
}
```

Este é o análogo de (c), mas para **atribuições** (`x = valor;`) em vez de
**inicializações na declaração** (`int x = valor;`) — por isso tem o seu
próprio código de erro (`SEM004`) e a sua própria função.

**Rasto com `idade = "João";` (linha 7)**, sabendo que `idade` foi declarada
`int`:

1. *Sintática*: vira `ASTNode(ASSIGNMENT_EXPR, "=")` com filhos
   `[IDENTIFIER idade, LITERAL "João"]`.
2. *Semântica*: `tipoExpressao(alvo, true)` chama `tipoIdentificador(alvo,
   true)` — repara no `true` (`alvoEscrita`): isto marca que estamos a
   **escrever** em `idade`, não a lê-la, por isso não dispara SEM010 mesmo
   que `idade` ainda não tenha valor. Devolve `"int"` (o tipo declarado do
   símbolo). O valor `"João"` é tipado como `"String"`.
   `tipos.compativel("int", "String")` → `false` → **`SEM004`**.
   No fim, `atribuidos.put(simbolo, true)` marca `idade` como já tendo
   recebido um valor (mesmo com o erro, para não gerar SEM010 depois).

Saída real:
`Não é possível atribuir um valor do tipo STRING à variável 'idade' do tipo INT.`

---

## f) Verificação nos argumentos das estruturas de controlo (condição)

**Fase semântica**, numa única função central,
[`AnalisadorSemantico.condicao`](src/main/java/parser/semantic/AnalisadorSemantico.java#L167-L172),
reutilizada por **todas** as estruturas de controlo:

```java
private void condicao(ASTNode expressao, ASTNode dono, String nome) {
    String atual = tipoExpressao(expressao, false);
    if (!VerificadorTipos.DESCONHECIDO.equals(atual) && !tipos.ehBooleano(atual)) {
        erro("SEM008", dono.linha, dono.coluna, "A condição do " + nome + " deve resultar num valor BOOLEAN.");
    }
}
```

Quem chama `condicao`:

| Estrutura | Método que chama | Nome passado |
| --- | --- | --- |
| `if` | [`visitarCondicional`](src/main/java/parser/semantic/AnalisadorSemantico.java#L136-L139) | `"IF"` |
| `while` | [`visitarCondicional`](src/main/java/parser/semantic/AnalisadorSemantico.java#L136-L139) | `"WHILE"` |
| `do...while` | [`visitarDoWhile`](src/main/java/parser/semantic/AnalisadorSemantico.java#L141-L144) | `"DO-WHILE"` |
| `for` (clássico, condição do meio) | [`visitarFor`](src/main/java/parser/semantic/AnalisadorSemantico.java#L146-L161) | `"FOR"` |

Do lado sintático, `Parser.analisarIf` / `analisarWhile` / `analisarFor` /
`analisarDo` (linhas 340, 350, 359, 399) tratam a condição apenas como uma
`analisarExpressao()` qualquer — a fase sintática **não sabe nem verifica**
que tipo a expressão vai ter; ela só garante que é uma expressão
gramaticalmente válida entre parênteses. A verificação de que o *resultado*
tem de ser `boolean` é inteiramente da fase semântica.

**Rasto com `if ("texto") { }` (linha 14):**

1. *Sintática*: `analisarIf` (linha 340) chama `analisarExpressao()` e obtém
   um `ASTNode(LITERAL, "\"texto\"")`, guarda-o como primeiro filho do
   `IF_STMT`.
2. *Semântica*: `visitarCondicional(no, "IF")` → `condicao(no.filhos.get(0),
   no, "IF")` → `tipoExpressao` → `tipoLiteral` devolve `"String"` →
   `tipos.ehBooleano("String")` é `false` → **`SEM008`**.

Saída real: `A condição do IF deve resultar num valor BOOLEAN.` (e o mesmo
para `while (25) { }`, com `"WHILE"`).

---

## Resumo dos códigos de erro por alínea

| Alínea | Código(s) SEM | Função principal |
| --- | --- | --- |
| a) variável não declarada | SEM001 | `tipoIdentificador` |
| b) variável declarada duas vezes | SEM002 | `declarar` / `TabelaEscopos.inserir` |
| c) incompatibilidade de tipos | SEM003 | `visitarCampo` / `visitarDeclaracaoLocal` + `VerificadorTipos.compativel` |
| d) tipos dos argumentos de funções | SEM005, SEM006, SEM007 | `tipoChamada` |
| e) atribuição de tipo incompatível | SEM004 | `tipoAtribuicao` |
| f) argumentos das estruturas de controlo | SEM008 | `condicao` |

(SEM009–SEM012 — retorno, uso antes de atribuição, índice de vetor e vetor
não declarado — existem no código mas não foram pedidos nas alíneas a–f;
estão documentados no [README.md](README.md) do módulo.)
