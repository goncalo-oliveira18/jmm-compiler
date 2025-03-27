package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class ExpressionStatement extends AnalysisVisitor {
    public ExpressionStatement(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.EXPR_STMT, this::visitExprStmt);
    }

    private Void visitExprStmt(JmmNode exprStmt, SymbolTable table) {
        var expr = exprStmt.getChild(0);
        if (!expr.getKind().equals(Kind.METHOD_CALL.toString())) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            exprStmt.getLine(),
                            exprStmt.getColumn(),
                            "Not a statement",
                            null
                    )
            );
        }

        return null;
    }
}
