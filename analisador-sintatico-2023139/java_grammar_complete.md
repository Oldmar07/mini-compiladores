# Gramática Java — BNF Completa, Sem Ambiguidade e Sem Recursividade Directa

> **Convenções:**
> - `::=` — define uma produção
> - `|` — alternativa
> - `( … )*` — zero ou mais repetições (iteração)
> - `( … )+` — uma ou mais repetições
> - `( … )?` — zero ou uma ocorrência (opcional)
> - `ε` — palavra vazia (produção nula)
> - Terminais entre aspas: `"class"`, `";"`, etc.

---

## 1. Estrutura do Programa

```
<program>
    ::= <packageDeclaration>? <importDeclaration>* <typeDeclaration>*

<packageDeclaration>
    ::= "package" <qualifiedName> ";"

<importDeclaration>
    ::= "import" <qualifiedName> ( "." "*" )? ";"

<typeDeclaration>
    ::= <classDeclaration>
      | <interfaceDeclaration>
      | ";"
```

---

## 2. Nomes Qualificados

```
<qualifiedName>
    ::= <identifier> ( "." <identifier> )*
```

---

## 3. Declarações de Tipo

### 3.1 Classe

```
<classDeclaration>
    ::= <classModifier>* "class" <identifier>
        ( "extends" <classType> )?
        ( "implements" <interfaceTypeList> )?
        <classBody>

<classModifier>
    ::= "public" | "protected" | "private"
      | "abstract" | "static" | "final" | "strictfp"

<interfaceTypeList>
    ::= <classType> ( "," <classType> )*

<classBody>
    ::= "{" <classMember>* "}"

<classMember>
    ::= <fieldDeclaration>
      | <methodDeclaration>
      | <constructorDeclaration>
      | <classDeclaration>
      | <interfaceDeclaration>
      | <staticInitializer>
      | ";"
```

### 3.2 Interface

```
<interfaceDeclaration>
    ::= <interfaceModifier>* "interface" <identifier>
        ( "extends" <interfaceTypeList> )?
        "{" <interfaceMember>* "}"

<interfaceModifier>
    ::= "public" | "protected" | "private" | "abstract" | "static" | "strictfp"

<interfaceMember>
    ::= <constantDeclaration>
      | <abstractMethodDeclaration>
      | ";"
```

---

## 4. Membros de Classe

### 4.1 Campo (Field)

```
<fieldDeclaration>
    ::= <fieldModifier>* <type> <variableDeclaratorList> ";"

<fieldModifier>
    ::= "public" | "protected" | "private"
      | "static" | "final" | "transient" | "volatile"

<variableDeclaratorList>
    ::= <variableDeclarator> ( "," <variableDeclarator> )*

<variableDeclarator>
    ::= <identifier> ( "[" "]" )*  ( "=" <variableInitializer> )?

<variableInitializer>
    ::= <expression>
      | <arrayInitializer>

<arrayInitializer>
    ::= "{" ( <variableInitializer> ( "," <variableInitializer> )* ","? )? "}"
```

### 4.2 Método

```
<methodDeclaration>
    ::= <methodModifier>* <resultType> <identifier>
        "(" <formalParameterList>? ")"
        ( "[" "]" )*
        ( <throwsClause> )?
        ( <block> | ";" )

<methodModifier>
    ::= "public" | "protected" | "private"
      | "abstract" | "static" | "final"
      | "synchronized" | "native" | "strictfp"

<resultType>
    ::= <type>
      | "void"

<formalParameterList>
    ::= <formalParameter> ( "," <formalParameter> )*

<formalParameter>
    ::= "final"? <type> <identifier> ( "[" "]" )*

<throwsClause>
    ::= "throws" <classType> ( "," <classType> )*
```

### 4.3 Construtor

```
<constructorDeclaration>
    ::= <constructorModifier>* <identifier>
        "(" <formalParameterList>? ")"
        ( <throwsClause> )?
        <constructorBody>

<constructorModifier>
    ::= "public" | "protected" | "private"

<constructorBody>
    ::= "{" <explicitConstructorInvocation>? <blockStatement>* "}"

<explicitConstructorInvocation>
    ::= "this"  "(" <argumentList>? ")" ";"
      | "super" "(" <argumentList>? ")" ";"
```

### 4.4 Método Principal

```
<mainMethod>
    ::= "public" "static" "void" "main"
        "(" "String" "[" "]" <identifier> ")"
        <block>
```

### 4.5 Inicializador Estático

```
<staticInitializer>
    ::= "static" <block>
```

### 4.6 Membro de Interface

```
<constantDeclaration>
    ::= <fieldModifier>* <type> <variableDeclaratorList> ";"

<abstractMethodDeclaration>
    ::= <methodModifier>* <resultType> <identifier>
        "(" <formalParameterList>? ")"
        ( "[" "]" )*
        ( <throwsClause> )?
        ";"
```

---

## 5. Tipos

```
<type>
    ::= <primitiveType> ( "[" "]" )*
      | <classType>     ( "[" "]" )*

<primitiveType>
    ::= "byte" | "short" | "int" | "long"
      | "float" | "double"
      | "char" | "boolean"

<classType>
    ::= <qualifiedName>

<returnType>
    ::= <type>
      | "void"
```

---

## 6. Instruções (Statements)

```
<block>
    ::= "{" <blockStatement>* "}"

<blockStatement>
    ::= <localVariableDeclaration> ";"
      | <statement>

<localVariableDeclaration>
    ::= "final"? <type> <variableDeclaratorList>

<statement>
    ::= <block>
      | <emptyStatement>
      | <expressionStatement>
      | <ifStatement>
      | <whileStatement>
      | <doStatement>
      | <forStatement>
      | <enhancedForStatement>
      | <switchStatement>
      | <returnStatement>
      | <breakStatement>
      | <continueStatement>
      | <throwStatement>
      | <tryStatement>
      | <synchronizedStatement>
      | <labeledStatement>

<emptyStatement>
    ::= ";"

<expressionStatement>
    ::= <statementExpression> ";"

<statementExpression>
    ::= <assignment>
      | <preIncrementExpression>
      | <preDecrementExpression>
      | <postIncrementExpression>
      | <postDecrementExpression>
      | <methodInvocation>
      | <classInstanceCreationExpression>

<labeledStatement>
    ::= <identifier> ":" <statement>
```

### 6.1 if / else

```
<ifStatement>
    ::= "if" "(" <expression> ")" <statement>
        ( "else" <statement> )?
```

> **Desambiguação do "dangling else":**
> O `else` associa-se sempre ao `if` mais próximo que ainda não tem `else`
> (regra padrão das linguagens de descendência recursiva; implementada
> na gramática real pela separação entre `statementNoShortIf` e `statement`,
> omitida aqui para clareza — adoptar em implementação se necessário).

### 6.2 while / do-while

```
<whileStatement>
    ::= "while" "(" <expression> ")" <statement>

<doStatement>
    ::= "do" <statement> "while" "(" <expression> ")" ";"
```

### 6.3 for / for-each

```
<forStatement>
    ::= "for" "(" <forInit>? ";" <expression>? ";" <forUpdate>? ")" <statement>

<forInit>
    ::= <localVariableDeclaration>
      | <statementExpressionList>

<forUpdate>
    ::= <statementExpressionList>

<statementExpressionList>
    ::= <statementExpression> ( "," <statementExpression> )*

<enhancedForStatement>
    ::= "for" "(" "final"? <type> <identifier> ":" <expression> ")" <statement>
```

### 6.4 switch

```
<switchStatement>
    ::= "switch" "(" <expression> ")" "{" <switchBlock> "}"

<switchBlock>
    ::= <switchBlockStatementGroup>*

<switchBlockStatementGroup>
    ::= <switchLabel>+ <blockStatement>+

<switchLabel>
    ::= "case" <expression> ":"
      | "default"            ":"
```

### 6.5 Controlo de Fluxo

```
<returnStatement>
    ::= "return" <expression>? ";"

<breakStatement>
    ::= "break" <identifier>? ";"

<continueStatement>
    ::= "continue" <identifier>? ";"

<throwStatement>
    ::= "throw" <expression> ";"
```

### 6.6 try / catch / finally

```
<tryStatement>
    ::= "try" <block> <catchClause>* <finallyClause>?
      | "try" <block> <finallyClause>

<catchClause>
    ::= "catch" "(" "final"? <catchType> <identifier> ")" <block>

<catchType>
    ::= <classType> ( "|" <classType> )*

<finallyClause>
    ::= "finally" <block>
```

### 6.7 synchronized

```
<synchronizedStatement>
    ::= "synchronized" "(" <expression> ")" <block>
```

---

## 7. Expressões

> A hierarquia abaixo elimina ambiguidade de precedência e associatividade.
> Cada nível chama o nível imediatamente abaixo, garantindo que a gramática
> é LL(1) por construção (sem recursividade à esquerda).

```
<expression>
    ::= <assignmentExpression>

<assignmentExpression>
    ::= <conditionalExpression>
        ( <assignmentOperator> <conditionalExpression> )*

<assignmentOperator>
    ::= "=" | "+=" | "-=" | "*=" | "/=" | "%="
      | "&=" | "|=" | "^=" | "<<=" | ">>=" | ">>>="

<conditionalExpression>
    ::= <conditionalOrExpression>
        ( "?" <expression> ":" <conditionalExpression> )?

<conditionalOrExpression>
    ::= <conditionalAndExpression>
        ( "||" <conditionalAndExpression> )*

<conditionalAndExpression>
    ::= <inclusiveOrExpression>
        ( "&&" <inclusiveOrExpression> )*

<inclusiveOrExpression>
    ::= <exclusiveOrExpression>
        ( "|" <exclusiveOrExpression> )*

<exclusiveOrExpression>
    ::= <andExpression>
        ( "^" <andExpression> )*

<andExpression>
    ::= <equalityExpression>
        ( "&" <equalityExpression> )*

<equalityExpression>
    ::= <relationalExpression>
        ( ( "==" | "!=" ) <relationalExpression> )*

<relationalExpression>
    ::= <shiftExpression>
        ( ( "<" | ">" | "<=" | ">=" ) <shiftExpression>
        | "instanceof" <classType>
        )*

<shiftExpression>
    ::= <additiveExpression>
        ( ( "<<" | ">>" | ">>>" ) <additiveExpression> )*

<additiveExpression>
    ::= <multiplicativeExpression>
        ( ( "+" | "-" ) <multiplicativeExpression> )*

<multiplicativeExpression>
    ::= <unaryExpression>
        ( ( "*" | "/" | "%" ) <unaryExpression> )*
```

### 7.1 Expressões Unárias

```
<unaryExpression>
    ::= <preIncrementExpression>
      | <preDecrementExpression>
      | "+" <unaryExpression>
      | "-" <unaryExpression>
      | <unaryExpressionNotPlusMinus>

<preIncrementExpression>
    ::= "++" <unaryExpression>

<preDecrementExpression>
    ::= "--" <unaryExpression>

<unaryExpressionNotPlusMinus>
    ::= "~" <unaryExpression>
      | "!" <unaryExpression>
      | <castExpression>
      | <postfixExpression>

<castExpression>
    ::= "(" <primitiveType> ( "[" "]" )* ")" <unaryExpression>
      | "(" <classType>     ( "[" "]" )* ")" <unaryExpressionNotPlusMinus>
```

### 7.2 Expressões Pós-fixas

```
<postfixExpression>
    ::= <primary>
        ( "++" | "--"
        | "." <identifier>
        | "." "class"
        | "[" <expression> "]"
        | <methodInvocationSuffix>
        )*

<postIncrementExpression>
    ::= <postfixExpression> "++"

<postDecrementExpression>
    ::= <postfixExpression> "--"

<methodInvocationSuffix>
    ::= "." <identifier> "(" <argumentList>? ")"
      | "." "new" <identifier> "(" <argumentList>? ")" <classBody>?
```

### 7.3 Primário

```
<primary>
    ::= <literal>
      | "this"
      | "super"
      | <qualifiedName>
      | "(" <expression> ")"
      | <classInstanceCreationExpression>
      | <arrayCreationExpression>

<classInstanceCreationExpression>
    ::= "new" <classType> "(" <argumentList>? ")" <classBody>?

<arrayCreationExpression>
    ::= "new" <primitiveType> <dimExprs> ( "[" "]" )*
      | "new" <classType>     <dimExprs> ( "[" "]" )*
      | "new" <primitiveType> ( "[" "]" )+ <arrayInitializer>
      | "new" <classType>     ( "[" "]" )+ <arrayInitializer>

<dimExprs>
    ::= ( "[" <expression> "]" )+

<argumentList>
    ::= <expression> ( "," <expression> )*

<methodInvocation>
    ::= <qualifiedName> "(" <argumentList>? ")"
      | "super"         "." <identifier> "(" <argumentList>? ")"
```

---

## 8. Literais

```
<literal>
    ::= <integerLiteral>
      | <longLiteral>
      | <floatLiteral>
      | <doubleLiteral>
      | <booleanLiteral>
      | <charLiteral>
      | <stringLiteral>
      | <nullLiteral>

<integerLiteral>
    ::= <decimalIntegerLiteral>
      | <hexIntegerLiteral>
      | <octalIntegerLiteral>
      | <binaryIntegerLiteral>

<decimalIntegerLiteral>   ::= [1-9] ([0-9_]* [0-9])?  |  "0"
<hexIntegerLiteral>       ::= ("0x" | "0X") [0-9a-fA-F] ([0-9a-fA-F_]* [0-9a-fA-F])?
<octalIntegerLiteral>     ::= "0" [0-7]+
<binaryIntegerLiteral>    ::= ("0b" | "0B") [01] ([01_]* [01])?
<longLiteral>             ::= <integerLiteral> ("l" | "L")

<floatLiteral>
    ::= <digits> "." <digits>? <exponentPart>? ("f" | "F")
      | "." <digits> <exponentPart>? ("f" | "F")
      | <digits> <exponentPart> ("f" | "F")
      | <digits> ("f" | "F")

<doubleLiteral>
    ::= <digits> "." <digits>? <exponentPart>? ("d" | "D")?
      | "." <digits> <exponentPart>? ("d" | "D")?
      | <digits> <exponentPart> ("d" | "D")?

<exponentPart>   ::= ("e" | "E") ("+" | "-")? <digits>
<digits>         ::= [0-9] ([0-9_]* [0-9])?

<booleanLiteral> ::= "true" | "false"
<nullLiteral>    ::= "null"
<charLiteral>    ::= "'" <singleCharacter> "'"
<stringLiteral>  ::= '"' <stringCharacter>* '"'

<singleCharacter>  ::= qualquer caractere Unicode excepto '\' e "'"  | <escapeSequence>
<stringCharacter>  ::= qualquer caractere Unicode excepto '\' e '"'  | <escapeSequence>

<escapeSequence>
    ::= "\b" | "\t" | "\n" | "\f" | "\r"
      | "\"" | "\'" | "\\"
      | "\" [0-7] [0-7]? | "\" [0-3] [0-7] [0-7]
```

---

## 9. Identificador

```
<identifier>
    ::= <javaLetter> <javaLetterOrDigit>*

<javaLetter>        ::= [a-zA-Z_$]
<javaLetterOrDigit> ::= [a-zA-Z0-9_$]
```

> **Restrição semântica (não capturável em BNF):**
> Um `<identifier>` não pode ser palavra reservada Java.

---

## 10. Palavras Reservadas (referência)

```
abstract  assert    boolean   break     byte      case      catch
char      class     const*    continue  default   do        double
else      enum      extends   final     finally   float     for
goto*     if        implements import   instanceof int       interface
long      native    new       package   private   protected public
return    short     static    strictfp  super     switch    synchronized
this      throw     throws    transient try       void      volatile
while
```
`*` — reservadas mas não utilizadas em Java.

---

## Resumo das Decisões de Projecto

| Problema | Solução adoptada |
|---|---|
| Recursividade à esquerda em expressões | Substituída por repetição `( op fator )*` |
| Ambiguidade do *dangling else* | Regra: `else` liga ao `if` interior mais próximo |
| Operadores de atribuição como expressão | Separados num nível próprio (`assignmentExpression`) |
| Cast ambíguo `(T) expr` | Dois casos distintos: tipo primitivo vs. tipo de classe |
| Declaração vs. expressão em `for` | `forInit` cobre ambos os casos explicitamente |
| Multi-catch `catch (A \| B e)` | Capturado em `<catchType>` com `( "\|" <classType> )*` |
| Arrays multidimensionais | `<dimExprs>` para dimensões com expressão; `( "[" "]" )*` para dimensões omissas |
