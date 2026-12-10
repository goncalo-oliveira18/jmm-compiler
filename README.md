# Java-- Compiler

A complete compiler, written in Java, for **Java--**, a subset of Java with varargs and array initializers. It goes from source code to runnable **JVM bytecode**: parsing, semantic analysis, an intermediate representation, optimizations and code generation.

Developed for the *Compilers* course at FEUP (grade: 20/20).

---

## Pipeline

```mermaid
%%{init: {'theme': 'neutral'}}%%
flowchart TB
    subgraph front["Frontend"]
        direction LR
        src[".jmm source"] --> parse["Lexer + parser<br/>(ANTLR)"]
        parse --> ast["Annotated AST"]
        ast --> sem["Symbol table +<br/>semantic analysis"]
    end
    subgraph back["Optimization and code generation"]
        direction LR
        astopt["AST optimizations"] --> ollir["OLLIR<br/>(intermediate code)"]
        ollir --> regalloc["Register allocation"]
        regalloc --> jasmin["Jasmin<br/>(JVM assembly)"]
        jasmin --> cls[".class bytecode"]
    end
    front --> back
```

## Features

### Frontend
- **ANTLR grammar** for Java--, with operator precedence encoded in the grammar so the AST is built with the right structure.
- **Annotated AST** with named nodes and attributes (identifiers, operators, values).
- **Symbol table** with imports, the class and its superclass, fields, methods, parameters, return types and local variables.

### Semantic analysis
Separate analysis passes over the AST, each reporting errors without stopping at the first one:
- undeclared identifiers;
- type checking for operators, assignments, conditions and array accesses;
- method calls: argument types, calls to methods of the class, its superclass and imported classes;
- `this` in static methods;
- varargs rules (only as the last parameter) and array initializers (`[1, 2, 3]`).

### Optimizations
- **Constant propagation and constant folding** on the AST, run in a loop until a fixed point is reached (`-o`).
- **Dead code elimination** *(extra)*.
- **Control-flow simplification** *(extra)*: removes branches that can never run, e.g. `if (true) { ... } else { ... }`.
- **Register allocation** (`-r=<n>`): liveness analysis (data flow) and graph colouring, to use as few JVM local variables as possible.

### Code generation
- Translation of the AST to **OLLIR**, an object-oriented low-level intermediate representation.
- Generation of **Jasmin** code from OLLIR, assembled into `.class` files.
- **Specialised low-cost JVM instructions**: `iload_x`/`istore_x`, `iconst`/`bipush`/`sipush`/`ldc`, `iinc` and comparisons against zero (`iflt`, `ifne`, ...).
- Exact `.limit stack` and `.limit locals` for every method.

### Extras
- **Method overloading**: methods are identified by name and parameter types.

## Example

```java
import io;

class Sum {
    public int sum(int... values) {
        int i;
        int total;
        i = 0;
        total = 0;
        while (i < values.length) {
            total = total + values[i];
            i = i + 1;
        }
        return total;
    }

    public static void main(String[] args) {
        Sum s;
        s = new Sum();
        io.println(s.sum(1, 2, 3, 4));
    }
}
```

## How to run

Run the `pt.up.fe.comp2025.Launcher` class (e.g. from IntelliJ) with the program arguments:

```
-i=<path/to/file.jmm> [-o] [-r=<n>]
```

The compiler prints the generated OLLIR and Jasmin code. Compilation stops with an error report if any stage (parsing, semantic analysis, optimization or code generation) fails.

### Options

| Option | Effect |
|---|---|
| `-o` | Enables constant propagation and constant folding |
| `-r=<n>` | Register allocation: `n ≥ 1` uses at most `n` JVM local variables, `n = 0` uses as few as possible, `n = -1` (default) keeps one per OLLIR variable |

## Team

- Filipe Correia
- Gonçalo Nunes
- Pedro Gonçalo Oliveira