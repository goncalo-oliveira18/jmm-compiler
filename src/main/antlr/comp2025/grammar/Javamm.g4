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
//STRING : 'String' ;
BOOLEAN : 'boolean' ;


INTEGER : '0'
        | [1-9][0-9]*
        ;
BOOL : ('true' | 'false') ;
ID : [a-zA-Z_$][a-zA-Z0-9_$]* ;

LINE_COMMENT : '//' ~[\r\n]* -> skip ;
BLOCK_COMMENT : '/*' .*? '*/' -> skip ;
WS : [ \t\n\r\f]+ -> skip ;

program
    : (importDecl)* classDecl EOF
    ;

importDecl
    : IMPORT name=ID ('.' ID)* ';' #ImportDeclaration
    ;

classDecl
    : CLASS name=ID (EXTENDS ext=ID)?
        '{'
        varDecl*
        methodDecl*
        '}' #ClassDeclaration
    ;

varDecl
    : typename=type name=(ID | LENGTH) ';'
    ;

type locals[boolean isArray=false, boolean isVararg=false]
    : name=INT '[' ']' {$isArray=true;} #IntType
    | name=INT '...' {$isArray=true;} {$isVararg=true;} #IntType
    | name=BOOLEAN #BoolType
    | name=INT #IntType
    | name=VOID #VoidType
    | name=ID ('[' ']' {$isArray=true;})? #Id
    ;

methodDecl locals[boolean isPublic=false, boolean isStatic=false]
    : (PUBLIC {$isPublic=true;})?
        (STATIC {$isStatic=true;})?
        type name=ID
        '(' ( param (',' param)* )? ')'
        '{'
            varDecl*
            stmt*
        '}'
    ;

param
    : typename=type name=(ID | LENGTH)
    ;

stmt
    : '{' (stmt)* '}' #BlockStmt
    | IF '(' expr ')' stmt ELSE stmt  #IfElseStmt
    | WHILE '(' expr ')' stmt #WhileStmt
    | RETURN expr ';' #ReturnStmt
    | expr ';' #ExprStmt
    | expr '=' expr ';' #AssignStmt
    | name=ID '[' expr ']' '=' expr ';' #ArrayElementStmt
    ;

expr
    : '(' expr ')' #ParenExpr
    | NEW INT '[' expr ']' #NewIntArrayExpr
    | NEW name=ID '(' ')' #NewObjectExpr
    | expr '[' expr ']' #ArrayAccessExpr
    | name=(ID | LENGTH) #VarRefExpr
    | expr op='.' LENGTH #LengthExpr
    | expr '.' name=ID '(' (expr (',' expr)*)?')' #MethodCall
    | '[' (expr (',' expr)*)? ']' #ArrayExpr
    | op='!' expr #NotExpr
    | expr op=('*' | '/') expr #BinaryExpr
    | expr op=('+' | '-') expr #BinaryExpr
    | expr op=('<=' | '<' | '>' | '>=') expr #BinaryExpr
    | expr op='&&' expr #BinaryExpr
    | value=INTEGER #IntegerLiteral
    | value=BOOL #BooleanLiteral
    | THIS #ThisExpr
    ;
