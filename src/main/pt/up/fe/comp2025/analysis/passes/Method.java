package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import static pt.up.fe.comp2025.ast.TypeUtils.getSyntaxExprType;

public class Method extends AnalysisVisitor {
    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethod);
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
    }

    private Void visitMethod(JmmNode method, SymbolTable table) {
        var params = method.getChildren(Kind.PARAM);
        boolean varargFound = false;

        for (var param : params) {
            if (varargFound) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                method.getLine(),
                                method.getColumn(),
                                "A vararg type when used, must always be the type of the last parameter in a method declaration",
                                null
                        )
                );
            }

            varargFound = Boolean.parseBoolean(param.getChildren(Kind.TYPE).getFirst().get("isVararg"));
        }

        return null;
    }

    private JmmNode getMethod(JmmNode methodCall) {
        var classDecl = methodCall.getAncestor(Kind.CLASS_DECL).orElseThrow();
        var methods = classDecl.getChildren(Kind.METHOD_DECL);

        for (var method : methods) {
            if (method.get("name").equals(methodCall.get("name"))) {
                return method;
            }
        }

        return null;
    }

    private Void visitMethodCall(JmmNode methodCall, SymbolTable table) {
        System.out.println("AQUIII");
        //System.out.println(methodCall.getChildren(Kind.EXPR));
        var method_params = table.getParameters(methodCall.get("name"));

        if (method_params == null) {
            String message = String.format("Method %s is not defined", methodCall.get("name"));
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            methodCall.getLine(),
                            methodCall.getColumn(),
                            message,
                            null
                    )
            );

            return null;
        }

        System.out.println(method_params);
        System.out.println("Fora");

        //var method = getMethod(methodCall);



        return null;
    }
}
