# Explicacao do analisador sintatico

Este documento responde aos principais pontos sobre o funcionamento do analisador sintatico do projeto. A implementacao principal esta em `src/main/java/parser`, com entrada em `parser.Main`, parser em `parser.parser.Parser` e adaptacao do analisador lexico em `parser.lexer.LegacyLexerAdapter`.

## 1. Fluxo completo do analisador

O fluxo completo comeca no metodo `main` da classe `parser.Main`.

1. O programa recebe o caminho de um ficheiro `.java` pela linha de comando.
2. O conteudo do ficheiro e lido como texto UTF-8.
3. Esse texto e enviado ao `AnalisadorLexico`, vindo do projeto lexico.
4. O lexico executa `tokenizarTudo()` e gera uma lista de `EntradaTabela`.
5. Essa lista ainda esta no formato antigo do lexico, por isso e passada para `LegacyLexerAdapter`.
6. O `LegacyLexerAdapter` converte cada `EntradaTabela` em um `Token` usado pelo parser novo.
7. O `Parser` recebe esse `TokenSource` e inicia a analise com `parseProgram()`.
8. Durante a analise, o parser constroi uma AST e tambem preenche a tabela de simbolos.
9. No final, o programa imprime:
   - a AST;
   - a tabela de simbolos;
   - a tabela de erros, se existirem erros sintaticos ou redeclaracoes.
10. O processo termina com codigo `0` se nao houver erros e `1` se houver erros.

O ponto central do fluxo e `parseProgram()`. Ele reconhece a estrutura geral de um programa Java:

```text
programa = package opcional + imports + declaracoes de tipo
```

Na pratica, o parser tenta reconhecer primeiro `package`, depois varios `import`, e depois continua lendo declaracoes de tipo ate encontrar `EOF`.

## 2. Como o lexer e consumido

O parser nao consome diretamente a lista `EntradaTabela` gerada pelo analisador lexico. Entre o lexico e o parser existe o adaptador `LegacyLexerAdapter`.

Esse adaptador implementa a interface `TokenSource`, cujo papel e fornecer tokens por meio do metodo:

```java
Token nextToken();
```

O parser trabalha sempre com dois tokens em memoria:

```java
current = lexer.nextToken();
next = lexer.nextToken();
```

O token `current` representa o token atual da analise. O token `next` funciona como lookahead, ou seja, permite olhar um token a frente para decidir qual producao da gramatica deve ser usada.

Quando o parser chama `advance()`, acontece o seguinte:

```java
previousToken = current;
current = next;
next = lexer.nextToken();
```

Assim, o fluxo de tokens avanca um por um. O parser usa metodos auxiliares para consumir tokens de forma controlada:

- `check(tipo)`: verifica se o token atual tem determinado tipo.
- `match(tipo)`: verifica e consome se o tipo bater.
- `expect(tipo, mensagem)`: exige um token especifico; se nao encontrar, registra erro.
- `expectIdentifier(mensagem)`: caso especial para identificadores.
- `expectSemicolon()`: exige `;` e aplica recuperacao se necessario.

O `LegacyLexerAdapter` tambem faz alguns ajustes importantes antes de entregar os tokens ao parser:

- ignora comentarios de linha e comentarios de bloco;
- converte tokens antigos (`TokenTipo`) para tokens novos (`TokenType`);
- reconhece palavras-chave que podem ter vindo como identificadores;
- combina pares de simbolos em operadores compostos, como `+=`, `++`, `<<`, `>>`, `->` e `::`;
- gera `EOF` quando a lista acaba.

Isso permite que o parser tenha uma visao mais limpa e uniforme da entrada.

## 3. Ha modo panico? Como ele e tratado?

Sim. O parser possui recuperacao de erro em modo panico.

Modo panico e uma estrategia de recuperacao sintatica em que, depois de encontrar um erro, o parser descarta tokens ate chegar a um ponto considerado seguro para retomar a analise.

Na implementacao principal, isso aparece principalmente em dois pontos:

```java
synchronize()
isSync(TokenType type)
```

O metodo `isSync` define quais tokens sao pontos de sincronizacao. Entre eles estao:

- `;`
- `{`
- `}`
- `class`
- `interface`
- `enum`
- `if`
- `while`
- `for`
- `do`
- `return`
- `import`
- `package`
- modificadores como `public`, `private`, `protected`
- `EOF`

Quando uma declaracao de tipo resulta em um no de erro, `parseProgram()` chama `synchronize()`. Esse metodo avanca os tokens ate encontrar um ponto seguro. A ideia e evitar que um erro pequeno contamine toda a analise restante.

Tambem existe uma forma local de recuperacao em `expect` e `expectSemicolon`. Quando um token esperado nao aparece, o parser:

1. registra o erro com linha e coluna;
2. verifica se o token atual ja e um ponto de sincronizacao;
3. se nao for, consome um token para tentar continuar.

Portanto, o analisador nao para no primeiro erro. Ele tenta continuar e acumular varios erros para exibir uma tabela mais util ao usuario.

Existe ainda uma classe antiga em `src/compilador/AnalisadorSintatico.java` que tambem aplica uma estrategia parecida: quando uma declaracao ou comando falha, ela consome tokens ate encontrar `;`, `}` ou `EOF`. Essa tambem e uma forma de modo panico, mas a implementacao principal usada pelo README e a de `parser.parser.Parser`.

## 4. Como a gramatica foi implementada

A gramatica foi implementada por descida recursiva.

Nesse estilo, cada metodo do parser representa uma parte da gramatica. Por exemplo:

- `parseProgram()` reconhece o programa completo.
- `parsePackageDecl()` reconhece declaracao de pacote.
- `parseImportDecl()` reconhece import.
- `parseTypeDecl()` escolhe entre classe, interface, enum e record.
- `parseClassDecl()` reconhece classes.
- `parseInterfaceDecl()` reconhece interfaces.
- `parseEnumDecl()` reconhece enums.
- `parseRecordDecl()` reconhece records.
- `parseClassMember()` reconhece campos, metodos, construtores, blocos e tipos aninhados.
- `parseStatement()` reconhece comandos.
- `parseExpression()` reconhece expressoes.

O parser usa decisoes com `check`, `match` e o token `next` para escolher qual caminho seguir. Por exemplo, dentro de blocos, ele precisa diferenciar uma declaracao local de uma expressao. Para isso usa:

```java
isTypeStart(current.type) && looksLikeLocalVar()
```

Ou seja, se o token atual parece inicio de tipo e o proximo token confirma formato de declaracao, ele trata como variavel local. Caso contrario, trata como comando/expressao.

### Expressoes

As expressoes foram implementadas com precedencia de operadores.

O fluxo principal e:

```text
parseExpression
  -> parseAssignment
  -> parseConditional
  -> parseBinary
  -> parseUnary
  -> parsePostfix
  -> parsePrimary
```

A funcao `precedence()` define a prioridade dos operadores binarios. Operadores como `*`, `/` e `%` tem precedencia maior que `+` e `-`, que por sua vez tem precedencia maior que comparacoes, igualdade, `&&` e `||`.

A atribuicao e tratada separadamente em `parseAssignment()` e e associativa a direita. Assim, uma expressao como:

```java
a = b = c
```

e interpretada como:

```text
a = (b = c)
```

O operador ternario `?:` tambem tem um metodo proprio, `parseConditional()`.

### Tipos e generics

Tipos sao reconhecidos em `parseTypeName()`. O parser aceita:

- tipos primitivos, como `int`, `float`, `double`, `boolean`;
- tipos por identificador, como `String`, `Conta`, `List`;
- nomes qualificados, como `java.util.List`;
- arrays, como `int[]` ou `String[][]`;
- argumentos genericos em texto, como `List<String>`.

Os generics sao preservados no nome do tipo, mas nao recebem uma validacao semantica profunda.

## 5. AST

Durante a analise, o parser constroi uma arvore sintatica abstrata, representada por `ASTNode`.

Cada no possui:

- um tipo, definido por `ASTNodeKind`;
- um valor textual opcional;
- linha e coluna;
- lista de filhos.

Exemplos de tipos de nos:

- `PROGRAM`
- `CLASS_DECL`
- `METHOD_DECL`
- `FIELD_DECL`
- `BLOCK`
- `IF_STMT`
- `FOR_STMT`
- `RETURN_STMT`
- `BINARY_EXPR`
- `ASSIGNMENT_EXPR`
- `METHOD_CALL`
- `ERROR`

Quando ha erro sintatico, o parser pode criar um no `ERROR`, permitindo que a AST ainda represente parcialmente o codigo lido.

## 6. Tabela de simbolos e escopos

A tabela de simbolos e mantida pela classe `ScopeTable`.

O parser insere simbolos quando reconhece elementos declaraveis, como:

- classes;
- interfaces;
- metodos;
- construtores;
- campos;
- variaveis locais;
- parametros;
- constantes de enum.

Cada simbolo guarda informacoes como:

- nome;
- categoria;
- tipo;
- escopo;
- linha e coluna;
- modificadores;
- valor literal atribuido, quando aplicavel.

O parser cria e fecha escopos conforme entra e sai de estruturas. Por exemplo:

- ao entrar em uma classe;
- ao entrar em um metodo;
- ao entrar em um construtor;
- ao entrar em blocos locais;
- ao analisar `if`, `else`, `while`, `for`, `try`, `catch` e `finally`.

Tambem ha verificacao de redeclaracao no escopo atual. Se um simbolo ja existe no mesmo escopo, o parser registra erro:

```text
Redeclaracao de '<nome>' no escopo '<escopo>'
```

## 7. Pontos importantes da implementacao

O parser foi construido para reconhecer um subconjunto amplo de Java, nao necessariamente toda a especificacao oficial da linguagem.

Entre os recursos suportados estao:

- `package` e `import`;
- classes, interfaces, enums e records;
- modificadores como `public`, `private`, `protected`, `static`, `final`, `abstract`;
- campos, metodos e construtores;
- parametros e `throws`;
- variaveis locais;
- blocos;
- `if/else`;
- `while`;
- `do/while`;
- `for` tradicional;
- `for-each`;
- `switch`;
- `return`, `break`, `continue`, `throw`;
- `try/catch/finally`;
- chamadas de metodo;
- acesso a membros com `.`;
- acesso a arrays;
- criacao de objetos e arrays com `new`;
- operadores aritmeticos, relacionais, logicos, bit a bit e atribuicoes compostas.

Algumas decisoes importantes:

- comentarios sao ignorados antes de chegar ao parser;
- o parser usa um token de lookahead;
- a gramatica foi organizada para evitar recursividade direta a esquerda;
- expressoes sao resolvidas por precedencia;
- erros nao encerram imediatamente a analise;
- o modo panico tenta continuar a partir de tokens seguros;
- a AST e a tabela de simbolos sao produzidas na mesma passagem;
- a analise sintatica faz algumas verificacoes simples de escopo, mas nao faz analise semantica completa de tipos.

## 8. Limitacoes

Algumas limitacoes naturais da implementacao:

- nao cobre 100% da gramatica formal do Java;
- generics complexos sao preservados, mas pouco validados;
- casts ambiguos e lambdas podem nao ser tratados em todos os casos;
- a resolucao completa de tipos, overloads, heranca e compatibilidade de atribuicao nao faz parte do escopo;
- a coluna dos tokens vindos do adaptador legado aparece simplificada como `1`;
- a recuperacao de erro e util, mas pode descartar tokens validos ao tentar reencontrar um ponto seguro.

Mesmo com essas limitacoes, o analisador implementa uma arquitetura clara: lexico legado, adaptador de tokens, parser de descida recursiva, AST, tabela de simbolos e recuperacao de erros.
