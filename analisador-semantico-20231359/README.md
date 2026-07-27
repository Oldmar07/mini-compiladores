# Analisador Semântico

Terceira fase do front-end do mini-compilador. Este módulo percorre a AST
gerada pelo analisador sintático, cria e respeita escopos semânticos, resolve
símbolos e acumula todos os erros encontrados em uma única execução.

O módulo é mantido separadamente em `analisador-semantico-20231359` e depende
do projeto irmão `../analisador-sintatico-2023139`, que fornece a AST, a tabela
de símbolos, o lexer e o ponto de entrada `parser.Main`.

## Estrutura

```text
analisador-semantico-20231359/
├── src/main/java/parser/semantic/
│   ├── SemanticAnalyzer.java  # Visitante e coordenação da análise
│   ├── ScopeManager.java      # Gestão de escopos com ScopeTable existente
│   ├── TypeChecker.java       # Inferência e compatibilidade de tipos
│   ├── FunctionSignature.java # Assinatura de métodos e construtores
│   └── SemanticError.java     # Diagnóstico semântico estruturado
└── tests/
    └── SemanticErrors.java    # Exemplo que produz SEM001 a SEM012
```

## Validações implementadas

| Código | Validação |
| --- | --- |
| SEM001 | Uso de variável não declarada |
| SEM002 | Declaração duplicada no mesmo escopo |
| SEM003 | Tipos incompatíveis em inicialização |
| SEM004 | Atribuição incompatível |
| SEM005 | Chamada de função inexistente |
| SEM006 | Quantidade inválida de argumentos |
| SEM007 | Tipo inválido de argumento |
| SEM008 | Condição não booleana em `if`, `while`, `do-while` e `for` |
| SEM009 | Tipo de retorno incompatível |
| SEM010 | Leitura de variável local antes de receber valor |
| SEM011 | Índice de vetor diferente de `int` |
| SEM012 | Acesso a vetor não declarado |

São aceites sombreamentos entre escopos distintos. Declarações repetidas no
mesmo escopo não são aceites. A análise não é interrompida no primeiro erro.

## Compilação

No diretório que contém as pastas `analisador-sintatico-2023139` e
`analisador-semantico-20231359`, execute no PowerShell:

```powershell
$sources = Get-ChildItem -Recurse -Filter *.java `
  .\analisador-sintatico-2023139\src\main\java, `
  .\analisador-sintatico-2023139\src\compilador, `
  .\analisador-semantico-20231359\src\main\java | ForEach-Object { $_.FullName }

javac -encoding UTF-8 -d .\analisador-sintatico-2023139\out $sources
```

## Execução

Após compilar, execute um ficheiro Java pelo ponto de entrada do analisador
sintático, que invoca o módulo semântico automaticamente:

```powershell
java -cp .\analisador-sintatico-2023139\out parser.Main .\analisador-sintatico-2023139\tests\Fibonacci.java
```

Para ver todos os diagnósticos semânticos disponíveis:

```powershell
java -cp .\analisador-sintatico-2023139\out parser.Main .\analisador-semantico-20231359\tests\SemanticErrors.java
```

O programa apresenta a AST, a tabela de símbolos criada pelo parser e, se
existirem problemas, a tabela `TABELA DE ERROS SEMÂNTICOS` com código,
mensagem, linha e coluna. O processo termina com código `1` quando houver
erros sintáticos ou semânticos; isto é esperado ao executar `SemanticErrors.java`.

## Integração

`parser.Main` importa `parser.semantic.SemanticAnalyzer`, executa
`analyze(ast)` depois do parsing e imprime a lista de `SemanticError` retornada.
O lexer, o parser e os nós da AST não são modificados pelo módulo semântico.
