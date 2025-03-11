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

public class ArrayAccess extends AnalysisVisitor {

    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_ACCESS_EXPR, this::visitArrayAccessExpr);
    }

    // Checks if accesses to arrays are done correctly
    private Void visitArrayAccessExpr(JmmNode thisExpr, SymbolTable table) {
        var currentMethod = thisExpr.getAncestor(Kind.METHOD_DECL).orElseThrow();
        var varType = getSyntaxExprType(thisExpr.getChild(0), table);
        var indexType = getSyntaxExprType(thisExpr.getChild(1), table);

        // checks if type of the array is valid
        if(!varType.equals(TypeUtils.newArrayType())){
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    thisExpr.getLine(),
                    thisExpr.getColumn(),
                    "Array access must be done on an array.",
                    null
                )
            );
        }
        // checks if the index type is an int
        if(!indexType.equals(TypeUtils.newIntType())){
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            thisExpr.getLine(),
                            thisExpr.getColumn(),
                            " Array access index must be an integer.",
                            null
                    )
            );
        }

        return null;
    }


}
