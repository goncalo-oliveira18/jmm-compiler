grammar Javamm;

@header {
    package pt.up.fe.comp2025;
}

/* Keywords */
CLASS : 'class' ;
PUBLIC : 'public' ;
RETURN : 'return' ;
IMPORT: 'import' ;
EXTENDS: 'extends' ;
MAIN: 'main' ;
NEW: 'new' ;
STATIC: 'static' ;
IF: 'if';
ELSE: 'else';
WHILE: 'while';
VOID: 'void';
THIS: 'this';

LENGTH: 'length';

/* Type */
INT : 'int' ;
STRING : 'String' ;
BOOLEAN : 'boolean' ;


INTEGER : '0'
        | [1-9][0-9]*
        ;
BOOL : ('true' | 'false') ;
ID : [a-zA-Z_$][a-zA-Z0-9_$]* ;

WS : [ \t\n\r\f]+ -> skip ;

program
    : (importDecl)* classDecl EOF
    ;

importDecl
    : IMPORT name=ID ('.' name=ID)* ';'
    ;

classDecl
    : CLASS name=ID (EXTENDS name=ID)?
        '{'
        varDecl*
        methodDecl*
        '}'
    ;

varDecl
    : type name=ID ';'
    ;

type
    : INT '[' ']'
    | INT '...'
    | BOOLEAN
    | INT
    | name=ID
    | STRING
    ;

methodDecl locals[boolean isPublic=false]
    : (PUBLIC {$isPublic=true;})?
        type name=ID
        '(' ( param (',' param)* )? ')'
        '{'
            varDecl*
            stmt*
            RETURN expr ';'
        '}'
    | (PUBLIC {$isPublic=true;})? STATIC VOID MAIN
        '(' STRING '[' ']' name=ID ')'
        '{' varDecl* stmt* '}'
    ;

param
    : type name=ID
    ;

stmt
    : '{' (stmt)* '}' #BlockStmt
    | IF '(' expr ')' stmt ELSE stmt  #IfElseStmt
    | WHILE '(' expr ')' stmt #WhileStmt
    | expr ';' #ExprStmt
    | name=ID '=' expr ';' #AssignStmt
    | name=ID '[' expr ']' '=' expr ';' #ArrayElementStmt
    ;

expr
    : '(' expr ')' #ParenExpr //
    | op='!' expr #NotExpr //
    | expr op=('*' | '/') expr #BinaryOp
    | expr op=('+' | '-') expr #BinaryOp
    | expr op=('<=' | '<' | '>' | '>=') expr #BinaryExpr
    | expr op='&&' expr #BinaryExpr
    | value=INTEGER #IntegerLiteral //
    | value=BOOL #BooleanLiteral //
    | name=ID #VarRefExpr //

    | expr op='.' LENGTH #LengthExpr
    | expr '.' name=ID '(' (expr (',' expr)*)?')' #MethodCallExpr
    | expr '[' expr ']' #ArrayAccessExpr
    | NEW INT '[' expr ']' #NewIntArrayExpr
    | NEW name=ID '(' ')' #NewObjectExpr
    | '[' (expr (',' expr)*)? ']' #ArrayExpr
    | THIS #ThisExpr
    ;
