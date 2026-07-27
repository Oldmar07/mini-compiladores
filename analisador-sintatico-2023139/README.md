# Parser Java

Analisador sintatico recursive descent para um subconjunto amplo da linguagem Java, escrito em Java puro.

## Como compilar

Entre primeiro na pasta do analisador sintatico:

```powershell
cd analisador-sintatico-2023139
```

```sh
javac -d out \
  ../analisador-lexico-20231359/src/compilador/TokenTipo.java \
  ../analisador-lexico-20231359/src/compilador/EntradaTabela.java \
  ../analisador-lexico-20231359/src/compilador/AnalisadorLexico.java \
  $(find src/main/java -name '*.java')
```

## Como executar

```sh
java -cp out parser.Main tests/Conta.java
```

Ou usando o script:

```sh
sh build.sh tests/Conta.java
```

No Windows/PowerShell:

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1 tests\Conta.java
```

Se estiver na pasta pai `compilador`, execute assim:

```powershell
powershell -ExecutionPolicy Bypass -File .\analisador-sintatico-2023139\build.ps1 analisador-sintatico-2023139\tests\Conta.java
```

## Saida

O programa imprime:

- `AST`, com nos de erro em vermelho via ANSI.
- `TABELA DE SIMBOLOS`, com identificador, tipo de simbolo, tipo, escopo, endereco, tamanho, valor literal, linha e coluna.
- `TABELA DE ERROS`, apenas quando houver erros.

O ponto de entrada `parser.Main` usa o `AnalisadorLexico` do projeto irmao `../analisador-lexico-20231359` e adapta os tokens para o parser recursive descent.

## Limitacoes conhecidas

- O parser e LL recursivo e cobre declaracoes, blocos, comandos comuns, expressoes por precedencia, classes, interfaces, enums e records, mas nao pretende implementar toda a especificacao formal do Java.
- Generics complexos sao preservados no nome do tipo, mas nao recebem validacao semantica profunda.
- Lambdas e casts ambiguos sao aceites parcialmente pela gramatica de expressoes comum.
- A tabela de simbolos detecta redeclaracao no escopo atual; verificacoes de tipos e resolucao completa de overloads ficam fora do escopo.
