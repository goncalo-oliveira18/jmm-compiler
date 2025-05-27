package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmNode;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends AJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;

    private int IndexShortCircuitCount = 0;


    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
    }


    @Override
    protected void buildVisitor() {
        addVisit(METHOD_CALL, this::visitMethodCall);
        addVisit(PAREN_EXPR, this::visitParenExpr);
        addVisit(VAR_REF_EXPR, this::visitVarRef);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit(BOOLEAN_LITERAL, this::visitBooleanLit);
        addVisit(EXPR_STMT, this::defaultVisit); // TODO: REVIEW. WE may remove this later
        addVisit(NEW_INT_ARRAY_EXPR, this::visitNewIntArrayExpr);
        addVisit(LENGTH_EXPR, this::visitLengthExpr);
        addVisit(ARRAY_ACCESS_EXPR, this::visitArrayAccessExpr);
        addVisit(NEW_OBJECT_EXPR, this::visitNewObjectExpr);
        addVisit(THIS_EXPR, this::visitThisExpr);
        addVisit(ARRAY_EXPR, this::visitArrayExpr);
        addVisit(NOT_EXPR, this::visitNotExpr);
//        setDefaultVisit(this::defaultVisit);
    }

    private  OllirExprResult visitNotExpr(JmmNode node, Void unused) {
        StringBuilder computation = new StringBuilder();
        String type = ".bool";
        var temp = ollirTypes.nextTemp("tmp") + type;
        OllirExprResult expr = visit(node.getChild(0));

        computation.append(expr.getComputation());
        computation.append(temp).append(SPACE).append(ASSIGN).append(type).append(SPACE).append("!").append(type).append(SPACE);
        computation.append(expr.getCode()).append(END_STMT);

        return new OllirExprResult(temp, computation);
    }
    private OllirExprResult visitArrayExpr(JmmNode node, Void unused) {
        StringBuilder computation = new StringBuilder();
        String tmp = ollirTypes.nextTemp("tmp");
        int size = node.getChildren().size();
        computation.append(tmp).append(".array.i32").append(SPACE).append(ASSIGN).append(".array.i32");
        computation.append(" new(array, ").append(size).append(".i32).array.i32");
        computation.append(END_STMT);
        for(int i = 0; i < size; i++) {
            OllirExprResult exprResult = visit(node.getChild(i));
            computation.append(tmp).append("[").append(i).append(".i32]").append(".i32").append(SPACE);
            computation.append(ASSIGN).append(".i32").append(SPACE).append(exprResult.getCode()).append(END_STMT);
        }
        return new OllirExprResult(tmp + ".array.i32", computation.toString());
    }

    private OllirExprResult visitClassField(JmmNode node, String varRef) {
        StringBuilder computation = new StringBuilder();
        String type = ollirTypes.toOllirType(types.getSyntaxExprType(node));
        var temp = ollirTypes.nextTemp("tmp") + type;
        computation.append(temp).append(SPACE).append(ASSIGN).append(type);
        computation.append(SPACE).append("getfield(");
        computation.append("this").append(",").append(SPACE).append(varRef).append(")").append(type);
        computation.append(END_STMT);
        return new OllirExprResult(temp, computation);
    }

    private OllirExprResult visitNewObjectExpr(JmmNode node, Void unused) {
        StringBuilder computation = new StringBuilder();
        var objectType = node.get("name");
        var temp = ollirTypes.nextTemp("tmp") + "." + objectType;
        computation.append(temp).append(SPACE).append(ASSIGN).append(".").append(objectType);
        computation.append(SPACE).append("new(").append(objectType).append(").").append(objectType);
        computation.append(END_STMT);

        computation.append("invokespecial(").append(temp);
        computation.append(", \"<init>\"").append(").V");
        computation.append(END_STMT);

        return new OllirExprResult(temp, computation);
    }

    private OllirExprResult visitArrayAccessExpr(JmmNode node, Void unused) {
        var variable = visit(node.getChild(0));
        var expr = visit(node.getChild(1));
        String tmp = ollirTypes.nextTemp("tmp") + ".i32";
        StringBuilder computation = new StringBuilder();

        computation.append(variable.getComputation());
        computation.append(expr.getComputation());
        computation.append(tmp).append(SPACE).append(ASSIGN).append(".i32");
        computation.append(SPACE).append(variable.getCode());
        computation.append("[").append(expr.getCode()).append("]").append(".i32");
        computation.append(END_STMT);

        return new OllirExprResult(tmp, computation);
    }

    private OllirExprResult visitLengthExpr(JmmNode node, Void unused) {
        String tmp = ollirTypes.nextTemp("tmp") + ".i32";
        var expr = visit(node.getChild(0));
        StringBuilder computation = new StringBuilder();

        computation.append(expr.getComputation());
        computation.append(tmp).append(SPACE).append(ASSIGN).append(".i32");
        computation.append(" arraylength(").append(expr.getCode()).append(").i32");
        computation.append(END_STMT);

        return new OllirExprResult(tmp, computation);
    }

    private OllirExprResult visitNewIntArrayExpr(JmmNode node, Void unused) {
        String tmp = ollirTypes.nextTemp("tmp") + ".array.i32";
        var expr = visit(node.getChild(0));
        StringBuilder computation = new StringBuilder();

        computation.append(expr.getComputation());
        computation.append(tmp).append(SPACE).append(ASSIGN).append(".array.i32");
        computation.append(" new(array, ").append(expr.getCode()).append(").array.i32");
        computation.append(END_STMT);

        return new OllirExprResult(tmp, computation);
    }


    private OllirExprResult visitBooleanLit(JmmNode jmmNode, Void unused) {
        String ollirBoolType = ollirTypes.toOllirType(jmmNode.getObject("type", Type.class));
        if(Objects.equals(jmmNode.get("value"), "false") || Objects.equals(jmmNode.get("value"), "0")) {
            return new OllirExprResult("0" + ollirBoolType);
        }else{
            return new OllirExprResult("1" + ollirBoolType);
        }
    }


    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.newIntType();
        String ollirIntType = ollirTypes.toOllirType(intType);
        String code = node.get("value") + ollirIntType;
        return new OllirExprResult(code);
    }

    private OllirExprResult visitParenExpr(JmmNode node, Void unused) {
        return this.visit(node.getChild(0));
    }

    private OllirExprResult visitShortCircuitExpr(JmmNode node, Void unused) {
        int shortCircuitCount = this.IndexShortCircuitCount;
        this.IndexShortCircuitCount++;

        StringBuilder computation = new StringBuilder();
        String code;

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        code = ollirTypes.nextTemp() + ".bool";

        computation.append(lhs.getComputation());
        computation.append("if(").append(lhs.getCode()).append(") goto sc_then").append(shortCircuitCount).append(END_STMT);
        computation.append(code).append(" :=.bool 0.bool;\ngoto sc_endif").append(shortCircuitCount).append(END_STMT);

        computation.append("\nsc_then").append(shortCircuitCount).append(":\n");
        computation.append(rhs.getComputation());
        computation.append(code).append(" :=.bool ").append(rhs.getCode()).append(END_STMT);

        computation.append("\nsc_endif").append(shortCircuitCount).append(":\n");

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {
        var operator = node.get("op");
        // if the operator is "&&" we need to do a different visit from others binary expressions
        if (operator.equals("&&")) return visitShortCircuitExpr(node, unused);

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        Type type = types.getSyntaxExprType(node);

        // in case no computation needed, we don't need temps
        if (computation.toString().isEmpty() && node.getParent().getKind().equals("AssignStmt")) {
            return new OllirExprResult(lhs.getCode() + SPACE + node.get("op") + ollirTypes.toOllirType(type) + SPACE + rhs.getCode(), computation);
        }

        // code to compute self
        Type resType = types.getSyntaxExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        computation.append(node.get("op")).append(ollirTypes.toOllirType(type)).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    //ToDo Fix this Public? Used by visitArrayElementStmt for the array reference (26/05/2025)
    public OllirExprResult visitVarRef(JmmNode node, Void unused) {
        var id = node.get("name");
        Type type = types.getSyntaxExprType(node);
        String ollirType = ollirTypes.toOllirType(type);
        String code = id + ollirType;

        // Check if the variable is a class field
        if(node.hasAttribute("isField")){
            // Generate the getfield instruction
            return visitClassField(node, code);
        }

        // If not a class field, return the variable reference
        return new OllirExprResult(code);
    }

    private OllirExprResult visitThisExpr(JmmNode node, Void unused) {
        Type type = types.getSyntaxExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        String code = "this" + ollirType;

        return new OllirExprResult(code);
    }

    private OllirExprResult visitMethodCall(JmmNode node, Void unused) {
        boolean simpleAssignStatement = node.getParent().getKind().equals(ASSIGN_STMT.toString()) || node.getParent().getKind().equals(ARRAY_ELEMENT_STMT.toString());
        boolean valueUsed = simpleAssignStatement || !(node.getParent().getParent().getKind().equals(METHOD_DECL.toString()));

        String currentMethod = node.getAncestor(METHOD_DECL).get().get("completeName");
        String realMethodName = node.getAttributes().contains("realMethodName") ? node.get("realMethodName") : "";
        String methodName = node.get("name");
        JmmNode caller = node.getChild(0);
        StringBuilder computation = new StringBuilder();
        OllirExprResult callerResult = visit(caller);
        computation.append(callerResult.getComputation());

        String callerName = caller.getKind().equals(THIS_EXPR.toString()) ? "this" : callerResult.getCode();
        String onlyCallerName = callerName.equals("this") ? "this" : callerName.substring(0, callerName.indexOf('.'));
        boolean isStatic = table.getImports().contains(onlyCallerName) && !table.getLocalVariables(currentMethod).contains(onlyCallerName); // imported static or not
        String returnType = ollirTypes.toOllirType(types.getSyntaxExprType(node));
        String code;
        StringBuilder callExpr = new StringBuilder();

        // evaluate all args and build computation
        List<OllirExprResult> argResults = new ArrayList<>();
        for (int i = 1; i < node.getNumChildren(); i++) {
            var child = node.getChild(i);
            OllirExprResult argResult = visit(node.getChild(i));
            computation.append(argResult.getComputation());
            argResults.add(argResult);
        }

        // handle varargs if needed
        String tempVarargArray = null;
        if (!realMethodName.isEmpty()) {
            var params = table.getParameters(realMethodName);
            if (!params.isEmpty()) {
                var lastParamType = params.getLast().getType();
                var lastArgType = types.getSyntaxExprType(node.getChildren().getLast());

                boolean isVarargNotArray = lastParamType.get("isVararg").equals("true") && !lastArgType.isArray();

                if (isVarargNotArray) {
                    String varargOllirType = ollirTypes.toOllirType(lastParamType);
                    String varargElementOllirType = ollirTypes.toOllirType(lastArgType);
                    int numVarargElems = node.getNumChildren() - params.size();
                    String paramTemp = ollirTypes.nextTemp();
                    tempVarargArray = paramTemp + varargOllirType;
                    computation.append(tempVarargArray)
                            .append(SPACE).append(ASSIGN).append(varargOllirType)
                            .append(" new(array, ").append(numVarargElems).append(".i32)")
                            .append(varargElementOllirType).append(END_STMT);
                    for (int i = 0; i < numVarargElems; i++) {
                        computation.append(paramTemp)
                                .append("[").append(i).append(".i32]").append(varargElementOllirType)
                                .append(" :=").append(varargElementOllirType)
                                .append(" ").append(argResults.get(i + params.size() - 1).getCode())
                                .append(END_STMT);
                    }
                }
            }
        }

        // build method call expression
        if (isStatic) {
            callExpr.append("invokestatic(").append(onlyCallerName);
        } else {
            callExpr.append("invokevirtual(").append(callerName);
        }
        callExpr.append(", \"").append(methodName).append("\"");
        // append args
        for (int i = 0; i < argResults.size(); i++) {
            if (tempVarargArray != null && i >= table.getParameters(realMethodName).size() - 1) break;
            callExpr.append(", ").append(argResults.get(i).getCode());
        }
        // append vararg array if it was built
        if (tempVarargArray != null) {
            callExpr.append(", ").append(tempVarargArray);
        }
        callExpr.append(")").append(returnType);
        // decide where the call expression goes
        if (valueUsed) {
            String temp = ollirTypes.nextTemp() + returnType;
            computation.append(temp).append(SPACE).append(ASSIGN).append(returnType).append(SPACE).append(callExpr).append(END_STMT);
            return new OllirExprResult(temp, computation.toString());
        }
        else {
            // its value is not used → whole thing is computation
            computation.append(callExpr).append(END_STMT);
            return new OllirExprResult("", computation.toString());
        }
    }


    /**
     * Default visitor. Visits every child node and return an empty result.
     *
     * @param node
     * @param unused
     * @return
     */
    private OllirExprResult defaultVisit(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        for (var child : node.getChildren()) {
            OllirExprResult ollirRes = visit(child);
            code.append(ollirRes.getCode());
            computation.append(ollirRes.getComputation());
        }

        return new OllirExprResult(code.toString(), computation.toString());
    }

}
