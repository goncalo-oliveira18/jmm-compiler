package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;


public class Operations extends AnalysisVisitor {
    @Override
    public void buildVisitor() {
        addVisit(Kind.BINARY_EXPR, this::visitBinaryOperation);
    }

    private Void visitBinaryOperation(JmmNode binaryExp, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        var left = binaryExp.getChild(0);
        var right = binaryExp.getChild(1);
        var op = binaryExp.get("op");
        String message = "";

        Type leftType = typeUtils.getSyntaxExprType(left);
        Type rightType = typeUtils.getSyntaxExprType(right);

        // Checks if the binary operation is being done with arrays. If so, fail.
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

        // Checks if the left and right operand are ints, except on the "&&" operator.
        // TODO: Shouldn't >= and < (and similars) work with variables that are not int? like strings?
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
        // Checks if the operator is "&&", both operands are boolean values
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
}
