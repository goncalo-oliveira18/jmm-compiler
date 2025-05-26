package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.comp2025.utils.MethodUtils;
import pt.up.fe.specs.util.SpecsCheck;

/**
 * Checks if the type of the expression in a return statement is compatible with the method return type.
 *
 * @author JBispo
 */
public class Variable extends AnalysisVisitor {
    private String currentMethod;

    public Variable(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.VAR_REF_EXPR, this::visitVarRefExpr);
        addVisit(Kind.VAR_DECL, this::visitVarDeclExpr);
        addVisit(Kind.ARRAY_ELEMENT_STMT, this::visitArrayElementStatement);
    }

    private Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = MethodUtils.getMethodName(method);
        return null;
    }

    private Void visitVarRefExpr(JmmNode varRefExpr, SymbolTable table) {
        SpecsCheck.checkNotNull(currentMethod, () -> "Expected current method to be set");

        // Check if exists a parameter or variable declaration with the same name as the variable reference
        var varRefName = varRefExpr.get("name");

        // Var is a parameter, return
        if (table.getParameters(currentMethod).stream()
                .anyMatch(param -> param.getName().equals(varRefName))) {
            return null;
        }

        // Var is a declared variable, return
        if (table.getLocalVariables(currentMethod).stream()
                .anyMatch(varDecl -> varDecl.getName().equals(varRefName))) {
            return null;
        }

        // Var is a field, return
        if (table.getFields().stream()
                .anyMatch(param -> param.getName().equals(varRefName))) {

            var currentMethod = varRefExpr.getAncestor(Kind.METHOD_DECL).orElseThrow();

            if(Boolean.parseBoolean(currentMethod.get("isStatic"))) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        varRefExpr.getLine(),
                        varRefExpr.getColumn(),
                        "Cannot use fields in static methods",
                        null)
                );
            }
            varRefExpr.put("isField", "true");

            return null;
        }

        if(table.getImports().contains(varRefName)) {
            return null;
        }


        // Create error report
        var message = String.format("Variable '%s' does not exist.", varRefName);
        addReport(Report.newError(
                Stage.SEMANTIC,
                varRefExpr.getLine(),
                varRefExpr.getColumn(),
                message,
                null)
        );

        return null;
    }

    private Void visitArrayElementStatement(JmmNode arrayElement, SymbolTable table) {
        visitVarRefExpr(arrayElement, table);
        var varType = typeUtils.getVarRefType(arrayElement);
        var indexType = typeUtils.getSyntaxExprType(arrayElement.getChild(0));
        var valueType = typeUtils.getSyntaxExprType(arrayElement.getChild(1));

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
        if (!valueType.getName().equals(varType.getName()) || valueType.isArray()) {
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

        return null;
    }

    //For variables with ID as type, check if they exist in the symbol table
    private Void visitVarDeclExpr(JmmNode varDeclExpr, SymbolTable table) {
        var varType = varDeclExpr.getChild(0).getKind();
        var varTypeName = typeUtils.getSyntaxExprType(varDeclExpr).getName();

        if(varTypeName.equals("void")) {
            // If the user is trying to create a variable void, refuse.
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    varDeclExpr.getLine(),
                    varDeclExpr.getColumn(),
                    "Not possible to create a void variable",
                    null)
            );
        }

        if(varType.equals("Id")){
            if(table.getImports().contains(varTypeName)) {
                return null;
            }
            if(table.getClassName().equals(varTypeName)) {
                return null;
            }
            System.out.println("VarTypeName: " + varTypeName + " ClassName: " + table.getClassName());
            var message = String.format("Type '%s' does not exist.", varTypeName);
            addReport(Report.newError(
                    Stage.SEMANTIC,
                    varDeclExpr.getLine(),
                    varDeclExpr.getColumn(),
                    message,
                    null)
            );
        }
        return null;
    }


}
