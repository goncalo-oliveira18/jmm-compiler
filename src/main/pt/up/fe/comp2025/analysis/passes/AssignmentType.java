package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import static pt.up.fe.comp2025.ast.TypeUtils.getSyntaxExprType;
import static pt.up.fe.comp2025.ast.TypeUtils.isTypeMatch;

public class AssignmentType extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.ASSIGN_STMT, this::visitAssignStatementExpr);
    }

    // Checks if the data that is being assigned to the variable corresponds to the type asked for
    private Void visitAssignStatementExpr(JmmNode thisExpr, SymbolTable table) {
        var var1Type = getSyntaxExprType(thisExpr.getChild(0), table);
        var var2Type = getSyntaxExprType(thisExpr.getChild(1), table);
        System.out.println("ASSIGN STATEMENT:" + var1Type + " " + var2Type);
        if(!isTypeMatch(var1Type, var2Type, table)){
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    thisExpr.getLine(),
                    thisExpr.getColumn(),
                        String.format("Assignment of type %s to type %s isn't allowed", var1Type.getName(), var2Type.getName()),
                    null
                )
            );
        }

        return null;
    }


}
