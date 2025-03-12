package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

public class AssignmentType extends AnalysisVisitor {

    public AssignmentType(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.ASSIGN_STMT, this::visitAssignStatementExpr);
    }

    // Checks if the data that is being assigned to the variable corresponds to the type asked for
    private Void visitAssignStatementExpr(JmmNode thisExpr, SymbolTable table) {
        var var1Type = typeUtils.getSyntaxExprType(thisExpr.getChild(0));
        var var2Type = typeUtils.getSyntaxExprType(thisExpr.getChild(1));
        System.out.println("ASSIGN STATEMENT:" + var1Type + " " + var2Type);
        if(var1Type.getName().equals("unknown") || (var2Type.getName().equals("unknown"))) {
            return null; // for the cases where it's impossible to know the return type of a certain method, for example (or when we just dont know the type
        }
        if(!typeUtils.isTypeMatch(var1Type, var2Type)){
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
