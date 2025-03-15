package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;


public class Array extends AnalysisVisitor {
    public Array(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_EXPR, this::visitArrayExpr);
        addVisit(Kind.ARRAY_ACCESS_EXPR, this::visitArrayAccessExpr);
        addVisit(Kind.NEW_INT_ARRAY_EXPR, this::visitNewIntArrayExpr);
    }

    // Checks if all elements of the array are of the type of the array
    private Void visitArrayExpr(JmmNode arrayExpr, SymbolTable table) {
        if (arrayExpr.getChildren().isEmpty()) return null;

        Type firstType = typeUtils.getSyntaxExprType(arrayExpr.getChildren().getFirst());

        for (var child : arrayExpr.getChildren()) {
            Type currentType = typeUtils.getSyntaxExprType(child);
            if (!currentType.equals(firstType)) {
                String message = String.format("Array elements must be of the same type. Multiple found: %s and %s", firstType.getName(), currentType.getName());
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                arrayExpr.getLine(),
                                arrayExpr.getColumn(),
                                message,
                                null
                        )
                );
            }
        }

        return null;
    }

    // Checks if accesses to arrays are done correctly
    private Void visitArrayAccessExpr(JmmNode arrayAccessExpr, SymbolTable table) {
        var varType = typeUtils.getSyntaxExprType(arrayAccessExpr.getChild(0));
        var indexType = typeUtils.getSyntaxExprType(arrayAccessExpr.getChild(1));

        // checks if type of the array is valid
        if (!varType.isArray()) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            arrayAccessExpr.getLine(),
                            arrayAccessExpr.getColumn(),
                            "Array access must be done on an array.",
                            null
                    )
            );
        }
        // checks if the index type is an int
        if (!indexType.equals(TypeUtils.newIntType())) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            arrayAccessExpr.getLine(),
                            arrayAccessExpr.getColumn(),
                            " Array access index must be an integer.",
                            null
                    )
            );
        }

        return null;
    }

    // Checks if the size of a new array expression is an integer
    private Void visitNewIntArrayExpr(JmmNode newArrayExpr, SymbolTable table) {
        var sizeType = typeUtils.getSyntaxExprType(newArrayExpr.getChild(0));

        // Ensure the array size is an integer
        if (!sizeType.equals(TypeUtils.newIntType())) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            newArrayExpr.getLine(),
                            newArrayExpr.getColumn(),
                            "Array size must be an integer.",
                            null
                    )
            );
        }

        return null;
    }
}
