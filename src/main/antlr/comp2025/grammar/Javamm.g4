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


INTEGER : [0-9] ;
BOOL : ('true' | 'false') ;
ID : [a-zA-Z]+ ;

WS : [ \t\n\r\f]+ -> skip ;

program
    : classDecl EOF
    ;


classDecl
    : CLASS name=ID
        '{'
        methodDecl*
        '}'
    ;

varDecl
    : type name=ID ';'
    ;

type
    : name= INT ;

methodDecl locals[boolean isPublic=false]
    : (PUBLIC {$isPublic=true;})?
        type name=ID
        '(' param ')'
        '{' varDecl* stmt* '}'
    ;

param
    : type name=ID
    ;

stmt
    : expr '=' expr ';' #AssignStmt //
    | RETURN expr ';' #ReturnStmt
    ;

expr
    : '(' expr ')' #ParenExpr //
    | op='!' expr #NotExpr //
    | expr op=('*' | '/') expr #BinaryOp
    | expr op=('*' | '-') expr #BinaryOp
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
