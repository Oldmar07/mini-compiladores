# Mini-Compiladores

Mini-compilador Java, dividido em duas entregas de faculdade separadas, cada
uma correspondendo a uma fase do front-end de um compilador:

- **[analisador-sintatico-2023139](analisador-sintatico-2023139/README.md)** —
  analisador léxico (legado, pacote `compilador`) + analisador sintático
  recursive descent (pacote `parser`). É aqui que vive o ponto de entrada
  `parser.Main`.
- **[analisador-semantico-20231359](analisador-semantico-20231359/README.md)** —
  analisador semântico (pacote `parser.semantic`), que depende da AST e da
  tabela de símbolos produzidas pelo módulo anterior.

Cada pasta tem o seu próprio README com detalhes de estrutura, compilação e
validações. Ver secção abaixo para compilar e executar tudo de uma vez.

## Compilar e executar (terminal do VSCode)

Abra o terminal integrado do VSCode (PowerShell) na raiz do repositório e
corra:

```powershell
$sources = Get-ChildItem -Recurse -Filter *.java `
  .\analisador-sintatico-2023139\src\main\java, `
  .\analisador-semantico-20231359\src\main\java | ForEach-Object { $_.FullName }

javac -encoding UTF-8 -d .\analisador-sintatico-2023139\out $sources
```

Depois, execute qualquer ficheiro `.java` de exemplo através do ponto de
entrada `parser.Main`:

```powershell
java -cp .\analisador-sintatico-2023139\out parser.Main .\analisador-sintatico-2023139\tests\Fibonacci.java
```

O programa imprime a tabela de símbolos, a tabela de erros sintáticos (se
houver) e a tabela de erros semânticos (se houver), terminando com código de
saída `0` se tudo estiver correto ou `1` se houver erros.
