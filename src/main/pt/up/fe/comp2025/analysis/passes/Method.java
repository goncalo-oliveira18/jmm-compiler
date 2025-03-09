package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;

import static pt.up.fe.comp2025.ast.TypeUtils.getSyntaxExprType;

public class Method extends AnalysisVisitor {
    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethod);
    }

    private Void visitMethod(JmmNode method, SymbolTable table) {
        System.out.println(method);
        System.out.println(method.get("name"));

        var params = method.getChildren(Kind.PARAM);


        if (params.isEmpty()) return null;

        System.out.println("AQUIIII");
        System.out.println(params);
        System.out.println(params.getFirst());

        return null;
    }
}
