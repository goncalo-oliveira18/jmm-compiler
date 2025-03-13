package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;



// TODO: check if type of var is same type of array too (line33) (FILIPE)
// Comment to this TODO. It doesn't look like this is a valid thing to do. As it's now, there is the
// possibility to check if var is an array. We don't need to check anything else here... There is no info if the
// following var is of any kind. The type of var was checked on the TypeUtils, which checks for valid assignments

public class ArrayAccess extends AnalysisVisitor {
    public ArrayAccess(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.ARRAY_ACCESS_EXPR, this::visitArrayAccessExpr);
    }

    // Checks if accesses to arrays are done correctly
    private Void visitArrayAccessExpr(JmmNode thisExpr, SymbolTable table) {
        var currentMethod = thisExpr.getAncestor(Kind.METHOD_DECL).orElseThrow();
        var varType = typeUtils.getSyntaxExprType(thisExpr.getChild(0));
        var indexType = typeUtils.getSyntaxExprType(thisExpr.getChild(1));

        // checks if type of the array is valid
        if(!varType.isArray()){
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
