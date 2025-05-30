package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.ArrayList;
import java.util.Objects;
import java.util.stream.Collectors;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";
    private final String NL = "\n";
    private final String L_BRACKET = " {\n";
    private final String R_BRACKET = "}\n";
    private final String IMPORT = "import ";
    private final String END_LABEL = ":\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    private int IndexIfCount = 0; // to be used on the labels of the if else gotos
    private int IndexWhileCount = 0; // to be used on whiles labels


    private final OllirExprGeneratorVisitor exprVisitor;

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        exprVisitor = new OllirExprGeneratorVisitor(table);
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(IMPORT_DECLARATION, this::visitImportDecl);
        addVisit(VAR_DECL, this::visitVarDecl);
        addVisit(IF_ELSE_STMT, this::visitIfElseStmt);
        addVisit(BLOCK_STMT, this::defaultVisit); // TODO: NEEDS REVIEW
        addVisit(EXPR_STMT, this::visitExpressions);
        addVisit(ARRAY_ELEMENT_STMT, this::visitArrayElementStmt);
        addVisit(WHILE_STMT, this::visitWhile);
        /*
            PROGRAM,
    CLASS_DECL,
    VAR_DECL,
    TYPE,
    METHOD_DECL,
    PARAM,
    STMT,
    ASSIGN_STMT,
    RETURN_STMT,
    EXPR_STMT,
    EXPR,
    BINARY_EXPR,
    INTEGER_LITERAL,
    BOOLEAN_LITERAL,
    NEW_OBJECT_EXPR,
    IF_ELSE_STMT,
    WHILE_STMT,
    THIS_EXPR,
    ARRAY_ACCESS_EXPR,
    VAR_REF_EXPR,
    NEW_INT_ARRAY_EXPR,
    ARRAY_EXPR,
    METHOD_CALL,
    INT_TYPE,
    ID,
    BOOL_TYPE,
    PAREN_EXPR,
    LENGTH_EXPR,
    NOT_EXPR,
    VOID_TYPE,
    IMPORT_DECLARATION;
         */

//        setDefaultVisit(this::defaultVisit);
    }


    private String visitWhile(JmmNode node, Void unused) {
        int whileCount = this.IndexWhileCount;
        this.IndexWhileCount++;
        int ifCount = this.IndexIfCount;
        this.IndexIfCount++;

        StringBuilder result = new StringBuilder();
        result.append("while");
        result.append(whileCount).append(END_LABEL);

        var whileifexpr = exprVisitor.visit(node.getChild(0));
        result.append(whileifexpr.getComputation());

        result.append("if (!.bool ").append(whileifexpr.getCode()).append(") goto endif").append(ifCount).append(END_STMT);

        result.append(visit(node.getChild(1)));

        result.append("goto while").append(whileCount).append(END_STMT);
        result.append("endif").append(ifCount).append(END_LABEL);

        return result.toString();
    }

    private String visitExpressions(JmmNode node, Void unused) {
        var expression = exprVisitor.visit(node);
        return expression.getComputation();
    }

    private String visitArrayElementStmt(JmmNode node, Void unused) {
        String arrayName = node.get("name");
        boolean isField = node.hasAttribute("isField") && Boolean.parseBoolean(node.get("isField"));
        OllirExprResult arrayExpr = exprVisitor.visitVarRef(node, null);
        OllirExprResult indexExpr = exprVisitor.visit(node.getChild(0));
        OllirExprResult valueExpr = exprVisitor.visit(node.getChild(1));

        String type = ".i32";
        String arrayType = ".array.i32";

        StringBuilder computation = new StringBuilder();
        computation.append(arrayExpr.getComputation());
        computation.append(indexExpr.getComputation());
        computation.append(valueExpr.getComputation());

        computation.append(arrayExpr.getCode(), 0, arrayExpr.getCode().indexOf(".")).append("[").append(indexExpr.getCode()).append("]").append(type)
                .append(SPACE).append(ASSIGN).append(type).append(SPACE).append(valueExpr.getCode());
        computation.append(END_STMT);

        return computation.toString();
    }

    private String visitVarDecl(JmmNode node, Void unused) {
        if(Objects.equals(node.getParent().getKind(), "ClassDecl")){
            StringBuilder code = new StringBuilder();
            code.append(".field public");
            code.append(SPACE);
            code.append(node.get("name"));
            code.append(ollirTypes.toOllirType(types.getSyntaxExprType(node.getChild(1))));
            code.append(END_STMT);
            return code.toString();
        }
        return "";
    }

    private String visitImportDecl(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        code.append(IMPORT);
        code.append(SPACE);
        ArrayList<String> path = (ArrayList<String>)node.getObject("path");
        for (String packageName : path) code.append(packageName).append(".");
        code.append(node.get("name"));
        code.append(END_STMT);
        return code.toString();
    }


    private String visitIfElseStmt(JmmNode node, Void unused) {
        int ifCount = this.IndexIfCount;
        this.IndexIfCount++;

        StringBuilder result = new StringBuilder();

        var ifexpr = exprVisitor.visit(node.getChild(0));
        result.append(ifexpr.getComputation());

        // adicionar o primeiro if e goto then+indexifCounter
        result.append("if(");
        result.append(ifexpr.getCode());
        result.append(") goto ");
        result.append("then").append(ifCount).append(END_STMT);


        // por o código dentro do else

        result.append(visit(node.getChild(2)));

        // por no final o goto else+indexIf

        result.append("goto endif").append(ifCount).append(END_STMT);

        // adicionar o then+indexIfCounter + por o codigo do if then

        result.append("then").append(ifCount).append(END_LABEL);

        result.append(visit(node.getChild(1)));

        // adicionar o endif+indexCounter

        result.append("endif").append(ifCount).append(END_LABEL);

        return result.toString();
    }


    private String visitAssignStmt(JmmNode node, Void unused) {
        JmmNode assignee = node.getChild(0);
        JmmNode assignedValue = node.getChild(1);
        var lhs = exprVisitor.visit(assignee);// Left-hand side
        var rhs = exprVisitor.visit(assignedValue); // Right-hand side
        String typeString = ollirTypes.toOllirType(types.getSyntaxExprType(assignee));
        StringBuilder code = new StringBuilder();

        code.append(rhs.getComputation());
        // Check if the lhs is a class field
        if(assignee.hasAttribute("isField")){
            String varName = assignee.get("name");
            // Generate putfield instruction
            code.append("putfield(this").append(", ")
                    .append(varName).append(typeString).append(", ")
                    .append(rhs.getCode()).append(").V").append(END_STMT);
        }
        else {
            code.append(lhs.getCode()).append(SPACE)
                    .append(ASSIGN).append(typeString).append(SPACE)
                    .append(rhs.getCode()).append(END_STMT);
        }

        return code.toString();
    }


    private String visitReturn(JmmNode node, Void unused) {
        // see what is the type of the method
        Type retType = types.getSyntaxExprType(node.getChild(0));

        // here I have retType = [name, isArray]

        StringBuilder code = new StringBuilder();


        var expr = node.getNumChildren() > 0 ? exprVisitor.visit(node.getChild(0)) : OllirExprResult.EMPTY;


        code.append(expr.getComputation());
        code.append("ret");
        code.append(ollirTypes.toOllirType(retType));
        code.append(SPACE);

        code.append(expr.getCode());

        code.append(END_STMT);

        return code.toString();
    }


    private String visitParam(JmmNode node, Void unused) {

        var typeCode = ollirTypes.toOllirType(node.getChild(0));
        var id = node.get("name");

        String code = id + typeCode;

        return code;
    }


    private String visitMethodDecl(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder(".method ");

        boolean isPublic = node.getBoolean("isPublic", false);
        boolean isStatic = node.getBoolean("isStatic", false);

        if (isPublic) {
            code.append("public ");
        }

        if (isStatic) {
            code.append("static ");
        }

        // name
        var name = node.get("name");
        code.append(name);

        // params
        var parameters = node.getChildren(PARAM);
        StringBuilder paramsCode = new StringBuilder();
        for (var param : parameters) {
            paramsCode.append(visit(param));
            paramsCode.append(", ");
        }
        if (!paramsCode.isEmpty() && paramsCode.charAt(paramsCode.length() - 2) == ',') {
            paramsCode.deleteCharAt(paramsCode.length() - 2);
        }
        code.append("(").append(paramsCode).append(")");

        var ollirType = ollirTypes.toOllirType(types.getSyntaxExprType(node.getChild(0)));
        code.append(ollirType);
        code.append(L_BRACKET);
        // rest of its children stmts
        var stmtsCode = node.getChildren(STMT).stream()
                .map(this::visit)
                .collect(Collectors.joining("\n   ", "   ", ""));
        code.append(stmtsCode);

        var returnType = this.table.getReturnType(node.get("completeName"));
        if (returnType.getName().equals("void")) {
            code.append("ret.V;");
        }

        code.append(R_BRACKET);
        code.append(NL);
        return code.toString();
    }


    private String visitClass(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        code.append(NL);
        code.append(table.getClassName());

        if(!table.getSuper().equals("java.lang.Object")){
            code.append(" extends ").append(table.getSuper());
        }


        code.append(L_BRACKET);
        code.append(NL);

        for(var field : table.getFields()){
            code.append(".field public ").append(field.getName()).append(ollirTypes.toOllirType(field.getType())).append(END_STMT);
        }
        code.append(NL);

        code.append(buildConstructor());
        code.append(NL);

        for (var child : node.getChildren(METHOD_DECL)) {
            var result = visit(child);
            code.append(result);
        }

        code.append(R_BRACKET);
        return code.toString();
    }

    private String buildConstructor() {

        return """
                .construct %s().V {
                    invokespecial(this, "<init>").V;
                }
                """.formatted(table.getClassName());
    }


    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);
        return code.toString();
    }

    /**
     * Default visitor. Visits every child node and return an empty string.
     *
     * @param node
     * @param unused
     * @return
     */
        private String defaultVisit(JmmNode node, Void unused) {
            StringBuilder code = new StringBuilder();

            for (var child : node.getChildren()) {
                code.append(visit(child));
            }

            return code.toString();
        }
    }
