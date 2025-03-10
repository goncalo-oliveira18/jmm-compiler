package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

public class ControlFlowTypeChecking  extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.IF_ELSE_STMT, this::visitIfElseStmt);
        addVisit(Kind.WHILE_STMT, this::visitWhileStmt);
    }

    // Checks if the expression in the if(XX) is a boolean result
    private Void visitIfElseStmt(JmmNode thisExpr, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        var conditionType = typeUtils.getSyntaxExprType(thisExpr.getChild(0));
        if(!conditionType.equals(TypeUtils.newBooleanType())) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            thisExpr.getLine(),
                            thisExpr.getColumn(),
                            String.format("If Condition of type %s isn't allowed", conditionType.getName()),
                            null
                    )
            );
        }
        return null;
    }

    // Checks if the expression in the while loop is a boolean
    private Void visitWhileStmt(JmmNode thisExpr, SymbolTable table) {
        TypeUtils typeUtils = new TypeUtils(table);
        var conditionType = typeUtils.getSyntaxExprType(thisExpr.getChild(0));
        if(!conditionType.equals(TypeUtils.newBooleanType())) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            thisExpr.getLine(),
                            thisExpr.getColumn(),
                            String.format("While Condition of type %s isn't allowed", conditionType.getName()),
                            null
                    )
            );
        }
        return null;
    }

}