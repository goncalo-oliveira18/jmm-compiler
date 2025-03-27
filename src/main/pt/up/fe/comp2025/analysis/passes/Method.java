package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;
import pt.up.fe.comp2025.utils.MethodUtils;

import java.util.ArrayList;
import java.util.List;


public class Method extends AnalysisVisitor {
    public Method(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethod);
        addVisit(Kind.LENGTH_EXPR, this::visitLengthExpr);
    }

    // Checks if vararg argument was used and was not the last argument
    private Void visitMethod(JmmNode method, SymbolTable table) {
        var params = method.getChildren(Kind.PARAM);
        boolean varargFound = false;

        // Check if the method requires a return!
        if(!method.getChild(0).getKind().equals(Kind.VOID_TYPE.toString())){
            // this means that the function requires some output (the return is not null)

            if(!method.getChildren(Kind.RETURN_STMT).isEmpty()){
                // there is some return statement

                if(!typeUtils.getSyntaxExprType(method.getChildren(Kind.RETURN_STMT).getFirst().getChild(0)).equals(typeUtils.getSyntaxExprType(method.getChild(0))) && !typeUtils.getSyntaxExprType(method.getChildren(Kind.RETURN_STMT).getFirst().getChild(0)).getName().equals("unknown")){
                    // means that the return != type the function was created for
                    // we also check that the return is not a unknown
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    method.getLine(),
                                    method.getColumn(),
                                    "Return does not correspond to the return type of method signature",
                                    null
                            )
                    );
                }
            }else{
                // no return statement
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                method.getLine(),
                                method.getColumn(),
                                "No return for a method that requires a return",
                                null
                        )
                );
            }
        }
        // Void Return
        else {
            // Check if there is some kind of return
            if(!method.getChildren(Kind.RETURN_STMT).isEmpty()) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                method.getLine(),
                                method.getColumn(),
                                "Return does not correspond to the return type of method " + method.get("name") + " signature",
                                null
                        )
                );
            }
        }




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

    private Void visitLengthExpr(JmmNode lengthExpr, SymbolTable table) {
        var methodName = lengthExpr.get("name");
        if(!methodName.equals("length")){
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            lengthExpr.getLine(),
                            lengthExpr.getColumn(),
                            String.format("Expected method length, but got a method named %s", methodName),
                            null
                    )
            );
        }

        return null;
    }
}
