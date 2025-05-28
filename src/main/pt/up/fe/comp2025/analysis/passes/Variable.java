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
import pt.up.fe.specs.util.SpecsCheck;

import java.util.List;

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
        addVisit(Kind.VAR_DECL, this::visitVarDeclExpr);
        addVisit(Kind.METHOD_DECL, this::visitMethodDecl);
        addVisit(Kind.VAR_REF_EXPR, this::visitVarRefExpr);
        addVisit(Kind.ASSIGN_STMT, this::visitAssignStatementExpr);
    }

    public Void visitMethodDecl(JmmNode method, SymbolTable table) {
        currentMethod = MethodUtils.getMethodName(method);
        return null;
    }

    public Void visitVarRefExpr(JmmNode varRefExpr, SymbolTable table) {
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

            //var type = table.getLocalVariables(currentMethod);
            var localType = table.getLocalVariables(currentMethod).stream()
                    .filter(varDecl -> varDecl.getName().equals(varRefName))
                    .findFirst().get().getType();

            boolean localIsInit = localType.get("isInit").equals("true");
            var parentNode = varRefExpr.getParent();

            // local não init E não é um assign
            // local não é init, é assign, mas estamos do lado direito do assign
            if (!localIsInit && (!parentNode.getKind().equals(Kind.ASSIGN_STMT.toString()) || parentNode.getChild(0) != varRefExpr)) {
                addReport(Report.newError(
                        Stage.SEMANTIC,
                        varRefExpr.getLine(),
                        varRefExpr.getColumn(),
                        "Using not initialized variable " + varRefName,
                        null)
                );
            }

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

    private Void visitAssignStatementExpr(JmmNode assignStmt, SymbolTable table) {
        var leftNode = assignStmt.getChild(0);
        var rightNode = assignStmt.getChild(1);

        if (table.getLocalVariables(currentMethod).stream()
                .noneMatch(varDecl -> varDecl.getName().equals(leftNode.get("name")))) return null;

        var var1TableType = table.getLocalVariables(currentMethod).stream()
                .filter(varDecl -> varDecl.getName().equals(leftNode.get("name")))
                .findFirst().get().getType();

        if (rightNode.getKind().equals(Kind.NEW_OBJECT_EXPR.toString())) {
            var1TableType.put("isInit", "true");
        } else if (rightNode.getKind().equals(Kind.VAR_REF_EXPR.toString()) && table.getLocalVariables(currentMethod).stream()
                .anyMatch(varDecl -> varDecl.getName().equals(rightNode.get("name")))) {
            var var2TableType = table.getLocalVariables(currentMethod).stream()
                    .filter(varDecl -> varDecl.getName().equals(rightNode.get("name")))
                    .findFirst().get().getType();

            var1TableType.put("isInit", var2TableType.get("isInit"));
        } else {
            var1TableType.put("isInit", "true");
        }

        return null;
    }
}