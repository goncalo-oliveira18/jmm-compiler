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
//        setDefaultVisit(this::defaultVisit);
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
        String tmp = ollirTypes.nextTemp("tmp") + ".i32";
        var variable = visit(node.getChild(0));
        var expr = visit(node.getChild(1));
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
        if(Objects.equals(jmmNode.get("value"), "False") || Objects.equals(jmmNode.get("value"), "0")) {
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

    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        // code to compute self
        Type resType = types.getSyntaxExprType(node);
        String resOllirType = ollirTypes.toOllirType(resType);
        String code = ollirTypes.nextTemp() + resOllirType;

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        Type type = types.getSyntaxExprType(node);
        computation.append(node.get("op")).append(ollirTypes.toOllirType(type)).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }


    private OllirExprResult visitVarRef(JmmNode node, Void unused) {

        var id = node.get("name");
        Type type = types.getSyntaxExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        String code = id + ollirType;

        return new OllirExprResult(code);
    }

    private OllirExprResult visitMethodCall(JmmNode node, Void unused) {
        var realMethodName = node.hasAttribute("realMethodName") ? node.get("realMethodName") : "";
        if(realMethodName.isEmpty()) {
            return this.visitImportedMethodCall(node, unused);
        }

        var caller = node.getChild(0);
        String callerName;
        if (caller.getKind().equals(THIS_EXPR.toString())) callerName = "this";
        else callerName = caller.get("name");
        var methodName = node.get("name");
        boolean isStatic = table.getImports().contains(callerName);

        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();

        // get the computation for all args expressions
        for (int i = 1; i < node.getNumChildren(); i++) {
            OllirExprResult ollirArgResult = visit(node.getChild(i), null);
            computation.append(ollirArgResult.getComputation());
            node.getChild(i).put("ollirCode", ollirArgResult.getCode());
        }

        var params = table.getParameters(realMethodName);
        int paramsSize = params.size();
        boolean isVarargNotArray = false;
        String tempVarargArray = "";

        if (paramsSize > 0) {
            var lastParamType = params.getLast().getType();
            var lastArgType = types.getSyntaxExprType(node.getChildren().getLast());
            isVarargNotArray = lastParamType.get("isVararg").equals("true") && !lastArgType.isArray();
            String temp;

            if (isVarargNotArray) {
                // create new array and store there all the elements
                String varargOllirType = ollirTypes.toOllirType(lastParamType);
                String varargElementOllirType = ollirTypes.toOllirType(lastArgType);
                int numVarargElems = node.getNumChildren() - params.size();
                temp = ollirTypes.nextTemp();
                tempVarargArray = temp + varargOllirType;

                computation.append(tempVarargArray).append(SPACE).append(ASSIGN).append(varargOllirType).append(" new(array, ").append(numVarargElems).append(".i32)").append(varargElementOllirType).append(END_STMT);

                for (int i = 0; i < numVarargElems; i++) {
                    computation.append(temp).append("[").append(i).append(".i32]").append(varargElementOllirType).append(SPACE).append(ASSIGN).append(varargElementOllirType).append(SPACE).append(node.getChild(i+paramsSize).get("ollirCode")).append(END_STMT);
                }
            }
        }

        boolean assignType = node.getParent().getKind().equals(ASSIGN_STMT.toString());
        var concreteCode = assignType ? code : computation;

        if (isStatic) {
            concreteCode.append("invokestatic(");
            concreteCode.append(callerName);
        }
        else {
            concreteCode.append("invokevirtual(");

            concreteCode.append(callerName).append(ollirTypes.toOllirType(types.getSyntaxExprType(caller)));
        }
        concreteCode.append(", \"").append(methodName).append("\"");

        for (int i = 1; i < paramsSize; i++) {
            concreteCode.append(", ").append(node.getChild(i).get("ollirCode"));
        }

        if (paramsSize > 0) {
            if (!isVarargNotArray) {
                concreteCode.append(", ").append(node.getChild(paramsSize).get("ollirCode"));
            }
            else {
                concreteCode.append(", ").append(tempVarargArray);
            }
        }

        if (assignType) concreteCode.append(").V\n");
        else concreteCode.append(").V;\n");

        return new OllirExprResult(code.toString(), computation);
    }

    private OllirExprResult visitImportedMethodCall(JmmNode node, Void unused) {
        String type = types.getSyntaxExprType(node).getName();
        //Check if the method call is imported
        if (!type.equals("unknown")) {
            throw new IllegalStateException("visitImportedMethodCall called on a non-imported method call");
        }
        var caller = node.getChild(0);
        var callerName = caller.get("name");
        var methodName = node.get("name");
        boolean isStatic = table.getImports().contains(callerName);

        StringBuilder code = new StringBuilder();
        StringBuilder computation = new StringBuilder();
        ArrayList<OllirExprResult> methodArgs = new ArrayList<>();
        for (int i = 1; i < node.getNumChildren(); i++) {
            methodArgs.add(this.visit(node.getChild(i)));
        }
        for(var arg : methodArgs) {
            computation.append(arg.getComputation());
        }
        if (isStatic) {
            computation.append("invokestatic(");
            computation.append(callerName);
        }
        else {
            computation.append("invokevirtual(");
            computation.append(callerName).append(ollirTypes.toOllirType(types.getSyntaxExprType(caller)));
        }
        computation.append(", \"").append(methodName).append("\"");

        for (var arg : methodArgs) {
            computation.append(", ").append(arg.getCode());
        }

        computation.append(").V;\n");

        return new OllirExprResult(code.toString(), computation);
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
