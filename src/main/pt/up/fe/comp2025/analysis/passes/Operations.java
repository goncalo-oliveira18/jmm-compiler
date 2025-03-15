package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;



public class Operations extends AnalysisVisitor {
    public Operations(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.BINARY_EXPR, this::visitBinaryOperation);
        addVisit(Kind.NOT_EXPR, this::visitNotExpr);
    }

    private Void visitBinaryOperation(JmmNode binaryExp, SymbolTable table) {
        var left = binaryExp.getChild(0);
        var right = binaryExp.getChild(1);
        var op = binaryExp.get("op");
        String message = "";

        Type leftType = typeUtils.getSyntaxExprType(left);
        Type rightType = typeUtils.getSyntaxExprType(right);

        if (leftType.isArray() || rightType.isArray()) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            binaryExp.getLine(),
                            binaryExp.getColumn(),
                            "Array cannot be used in arithmetic operations",
                            null
                    )
            );
        }

        if (!op.equals("&&") && (!leftType.getName().equals("int") || !rightType.getName().equals("int"))) {
            message = String.format("Operator %s needs to be used with two int. Received %s and %s instead.", op, leftType.getName(), rightType.getName());
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            binaryExp.getLine(),
                            binaryExp.getColumn(),
                            message,
                            null
                    )
            );
        }
        else if (op.equals("&&") && (!leftType.getName().equals("boolean") || !rightType.getName().equals("boolean"))) {
            message = String.format("Operator && needs to be used with booleans. Received %s and %s instead.", leftType.getName(), rightType.getName());
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            binaryExp.getLine(),
                            binaryExp.getColumn(),
                            message,
                            null
                    )
            );
        }

        return null;
    }
    private Void visitNotExpr(JmmNode binaryExp, SymbolTable table) {
        var child = binaryExp.getChild(0);
        String message = "";

        Type childType = typeUtils.getSyntaxExprType(child);

        if (!childType.getName().equals("boolean")) {
            message = String.format("Operator ! needs to be used with booleans. Received %s instead.", childType.getName());
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            binaryExp.getLine(),
                            binaryExp.getColumn(),
                            message,
                            null
                    )
            );
        }

        return null;
    }
}
