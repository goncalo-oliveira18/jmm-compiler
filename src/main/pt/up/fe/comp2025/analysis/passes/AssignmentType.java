package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.comp2025.utils.MethodUtils;

public class AssignmentType extends AnalysisVisitor {
    private JmmNode methodDeclaration;

    public AssignmentType(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.ASSIGN_STMT, this::visitAssignStatementExpr);
        addVisit(Kind.ARRAY_ELEMENT_STMT, this::visitArrayElementStatement);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
    }

    public Void visitMethodDecl(JmmNode method, SymbolTable table) {
        methodDeclaration = method;
        return null;
    }
    // Checks if the data that is being assigned to the variable corresponds to the type asked for
    private Void visitAssignStatementExpr(JmmNode assignStmt, SymbolTable table) {
        var var1Type = typeUtils.getSyntaxExprType(assignStmt.getChild(0));
        var var2Type = typeUtils.getSyntaxExprType(assignStmt.getChild(1));
        if(var1Type.getName().equals("unknown") || (var2Type.getName().equals("unknown"))) {
            assignStmt.getChild(1).putObject("type", var1Type);

            return null; // for the cases where it's impossible to know the return type of a certain method, for example (or when we just dont know the type
        }

        if(!typeUtils.isTypeMatch(var1Type, var2Type)){
            addReport(
                Report.newError(
                    Stage.SEMANTIC,
                    assignStmt.getLine(),
                    assignStmt.getColumn(),
                        String.format("Assignment of type %s to type %s isn't allowed", var1Type, var2Type),
                    null
                )
            );
        }

        return null;
    }
    private Void visitArrayElementStatement(JmmNode arrayElement, SymbolTable table) {
        Variable variable = new Variable(table);
        variable.visitMethodDecl(methodDeclaration, table);
        variable.visitVarRefExpr(arrayElement, table);
        var varType = typeUtils.getVarRefType(arrayElement);
        var indexType = typeUtils.getSyntaxExprType(arrayElement.getChild(0));
        var valueType = typeUtils.getSyntaxExprType(arrayElement.getChild(1));
        boolean arrayIsLocal = table.getLocalVariables(methodDeclaration.get("completeName")).stream()
                .anyMatch(varDecl -> varDecl.getName().equals(arrayElement.get("name")));

        if (arrayIsLocal) {
            var localType = table.getLocalVariables(methodDeclaration.get("completeName")).stream()
                    .filter(varDecl -> varDecl.getName().equals(arrayElement.get("name")))
                    .findFirst().get().getType();

            boolean isArrayInit = localType.get("isInit").equals("true");

            if (!isArrayInit) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                arrayElement.getLine(),
                                arrayElement.getColumn(),
                                "Using not initialized array " + arrayElement.get("name"),
                                null
                        )
                );
            }
        }


        // checks if type of the array is valid
        if (!varType.isArray()) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            arrayElement.getLine(),
                            arrayElement.getColumn(),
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
                            arrayElement.getLine(),
                            arrayElement.getColumn(),
                            " Array access index must be an integer.",
                            null
                    )
            );
        }
        // checks if the value type is the same as the array type
        if ((!valueType.getName().equals(varType.getName()) || valueType.isArray()) && !valueType.getName().equals("unknown")) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            arrayElement.getLine(),
                            arrayElement.getColumn(),
                            String.format("Assignment of type %s to array of type %s isn't allowed", valueType, varType),
                            null
                    )
            );
        }

        if (valueType.getName().equals("unknown")) {
            arrayElement.getChild(1).putObject("type", TypeUtils.newIntType());
        }

        return null;
    }

}
