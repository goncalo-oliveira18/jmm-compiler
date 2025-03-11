package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import static pt.up.fe.comp2025.ast.TypeUtils.getSyntaxExprType;


public class Array extends AnalysisVisitor {
    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_EXPR, this::visitArrayExpr);
    }

    // Checks if all elements of the array are of the type of the array
    private Void visitArrayExpr(JmmNode thisExpr, SymbolTable table) {
        if (thisExpr.getChildren().isEmpty()) return null;

        Type firstType = getSyntaxExprType(thisExpr.getChildren().getFirst(), table);

        for (var child : thisExpr.getChildren()) {
            Type currentType = getSyntaxExprType(child, table);
            if (!currentType.equals(firstType)) {
                String message = String.format("Array elements must be of the same type. Multiple found: %s and %s", firstType.getName(), currentType.getName());
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                thisExpr.getLine(),
                                thisExpr.getColumn(),
                                message,
                                null
                        )
                );
            }
        }

        return null;
    }
}
