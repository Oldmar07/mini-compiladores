# Parser Java

Analisador sintatico recursive descent para um subconjunto amplo da linguagem Java, escrito em Java puro.

## Estrutura

```text
analisador-sintatico-2023139/
├── src/main/java/
│   ├── compilador/          # Analisador lexico legado (AnalisadorLexico, TokenTipo, EntradaTabela)
│   └── parser/               # Parser moderno (o realmente usado em execucao)
│       ├── Main.java          # Ponto de entrada
│       ├── ast/               # ASTNode, ASTNodeKind
│       ├── lexer/             # Token, TokenType, TokenSource, Lexer, AdaptadorLexerLegado
│       ├── parser/            # Parser, ErroParser
│       ├── scope/             # TabelaEscopos, Symbol, SymbolKind
│       └── util/              # ImpressoraTabela
├── tests/                    # Ficheiros Java de exemplo para compilar
└── out/                      # Classes compiladas (.class)
```

## Como compilar

A partir da raiz do repositorio:

```powershell
$sources = Get-ChildItem -Recurse -Filter *.java .\analisador-sintatico-2023139\src\main\java | ForEach-Object { $_.FullName }
javac -encoding UTF-8 -d .\analisador-sintatico-2023139\out $sources
```

## Como executar

```powershell
java -cp .\analisador-sintatico-2023139\out parser.Main .\analisador-sintatico-2023139\tests\Conta.java
```

## Saida

O programa imprime:

- `TABELA DE SIMBOLOS`, com identificador, tipo de simbolo, tipo, escopo, endereco, tamanho, valor literal, linha e coluna.
- `TABELA DE ERROS`, apenas quando houver erros sintaticos.
- `TABELA DE ERROS SEMANTICOS`, apenas quando houver erros semanticos (ver modulo `analisador-semantico-20231359`).

O ponto de entrada `parser.Main` usa o `compilador.AnalisadorLexico` (pacote legado, em `src/main/java/compilador`) e adapta os tokens, atraves de `parser.lexer.AdaptadorLexerLegado`, para o parser recursive descent em `parser.parser.Parser`.

## Limitacoes conhecidas

- O parser e LL recursivo e cobre declaracoes, blocos, comandos comuns, expressoes por precedencia, classes, interfaces, enums e records, mas nao pretende implementar toda a especificacao formal do Java.
- Generics complexos sao preservados no nome do tipo, mas nao recebem validacao semantica profunda.
- Lambdas e casts ambiguos sao aceites parcialmente pela gramatica de expressoes comum.
- A tabela de simbolos detecta redeclaracao no escopo atual; verificacoes de tipos e resolucao completa de overloads ficam fora do escopo (ver modulo semantico para verificacao de tipos).
