package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.specs.util.SpecsCheck;

public class ThisInStaticMethod extends AnalysisVisitor {
    public ThisInStaticMethod(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.THIS_EXPR, this::visitThis);
    }

    // Checks if usage of this is not done in static methods
    private Void visitThis(JmmNode thisExpr, SymbolTable table) {
        var currentMethod = thisExpr.getAncestor(Kind.METHOD_DECL).orElseThrow();

        if(Boolean.parseBoolean(currentMethod.get("isStatic"))){
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    thisExpr.getLine(),
                    thisExpr.getColumn(),
                    "Cannot use 'this' in a static method.",
                    null
                )
            );
        }
        return null;
    }


}
