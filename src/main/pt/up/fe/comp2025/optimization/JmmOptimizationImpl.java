package pt.up.fe.comp2025.optimization;

import org.w3c.dom.Node;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmNode;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.CompilerConfig;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.Collections;

import  java.lang.Enum.EnumDesc;
import java.util.HashMap;

import static pt.up.fe.comp2025.ast.Kind.*;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

        //System.out.println("\nOLLIR:\n\n" + ollirCode);

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }

    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {

        //TODO: Do your AST-based optimizations here
        var semanticsResultConfig = semanticsResult.getConfig();

       // if(CompilerConfig.getOptimize(semanticsResultConfig)) {
            while(propagate(semanticsResult.getRootNode(), semanticsResult.getSymbolTable()) || fold(semanticsResult.getRootNode(), semanticsResult.getSymbolTable()));
                //System.out.println("Propagated");
        //}

        return semanticsResult;
    }

    /**
     * Propagates constants in the AST.
     * @param rootNode The root node of the AST.
     * @param symbolTable The symbol table of the program.
     * @return True if any constant was propagated, false otherwise.
     */
    private boolean propagate(JmmNode rootNode, SymbolTable symbolTable) {
        boolean propagated = false;
        var methods = rootNode.getChildren(CLASS_DECL).getFirst().getChildren(METHOD_DECL);
        for(var method : methods) {
            propagated |= propagateMethod(method, symbolTable);
        }
        return propagated;
    }

    /**
     * Propagates constants in a method.
     * @param methodNode The method node.
     * @param symbolTable The symbol table of the program.
     * @return True if any constant was propagated, false otherwise.
     */
    private boolean propagateMethod(JmmNode methodNode, SymbolTable symbolTable) {
        HashMap<String, Integer> integerVariables = new HashMap<>();
        HashMap<String, Boolean> booleanVariables = new HashMap<>();
        boolean propagated = false;
        var statements = methodNode.getChildren(STMT);
        for(var statement : methodNode.getChildren(STMT) ) {
            //System.out.println(statement);
            if(statement.isInstance(ASSIGN_STMT)){
                var variable = statement.getChild(0).get("name");
                var expression = statement.getChild(1);
                propagated |= analyzeAndPropagateConstants(variable, expression, integerVariables, booleanVariables, true);
            }
            else if(statement.isInstance(RETURN_STMT)){
                var expression = statement.getChild(0);
                propagated |= simplifyExpression(expression, integerVariables, booleanVariables);
            }
            else if(statement.isInstance(IF_ELSE_STMT)){
                propagated |= processIfStatement(statement, integerVariables, booleanVariables);
                propagated |= simplifyExpression(statement.getChild(0), integerVariables, booleanVariables);
            }
            else if(statement.isInstance(WHILE_STMT)){
                propagated |= processWhileStatement(statement, integerVariables, booleanVariables);
                propagated |= simplifyExpression(statement.getChild(0), integerVariables, booleanVariables);
            }
        }
        return propagated;
    }
    private boolean processWhileStatement(JmmNode whileStmt,
                                          HashMap<String, Integer> globalIntVars,
                                          HashMap<String, Boolean> globalBoolVars) {
        boolean changed = false;
        JmmNode body = whileStmt.getChild(1);
        // Create copies of the global variable maps for the body
        HashMap<String, Integer> bodyIntVars = new HashMap<>(globalIntVars);
        HashMap<String, Boolean> bodyBoolVars = new HashMap<>(globalBoolVars);
        // Propagate inside the body of the while statement
        for (JmmNode stmt : body.getChildren()) {
            changed |= propagateInStatement(stmt, bodyIntVars, bodyBoolVars);
        }
        // Any variable that might be updated in the loop body should be removed from the global set
        globalIntVars.keySet().removeIf(var ->
                !bodyIntVars.containsKey(var) || !bodyIntVars.get(var).equals(globalIntVars.get(var)));
        globalBoolVars.keySet().removeIf(var ->
                !bodyBoolVars.containsKey(var) || !bodyBoolVars.get(var).equals(globalBoolVars.get(var)));
        return changed;
    }

    private boolean processIfStatement(JmmNode ifStmt,
                                       HashMap<String, Integer> globalIntVars,
                                       HashMap<String, Boolean> globalBoolVars) {
        boolean changed = false;

        JmmNode ifBranch = ifStmt.getChild(1);
        JmmNode elseBranch = ifStmt.getChild(2);

        // Local constant maps for each branch
        HashMap<String, Integer> ifIntVars = new HashMap<>(globalIntVars);
        HashMap<String, Boolean> ifBoolVars = new HashMap<>(globalBoolVars);
        HashMap<String, Integer> elseIntVars = new HashMap<>(globalIntVars);
        HashMap<String, Boolean> elseBoolVars = new HashMap<>(globalBoolVars);

        // Propagate inside 'if' branch
        for (JmmNode stmt : ifBranch.getChildren()) {
            changed |= propagateInStatement(stmt, ifIntVars, ifBoolVars);
        }

        // Propagate inside 'else' branch
        for (JmmNode stmt : elseBranch.getChildren()) {
            changed |= propagateInStatement(stmt, elseIntVars, elseBoolVars);
        }

        // Merge the remaining constants (keep only those present and equal in both branches)
        globalIntVars.keySet().removeIf(var ->
                !ifIntVars.containsKey(var) || !elseIntVars.containsKey(var) ||
                        !ifIntVars.get(var).equals(elseIntVars.get(var)));

        globalBoolVars.keySet().removeIf(var ->
                !ifBoolVars.containsKey(var) || !elseBoolVars.containsKey(var) ||
                        !ifBoolVars.get(var).equals(elseBoolVars.get(var)));

        return changed;
    }

    private boolean propagateInStatement(JmmNode stmt,
                                         HashMap<String, Integer> intVars,
                                         HashMap<String, Boolean> boolVars) {
        boolean changed = false;

        if (stmt.isInstance(ASSIGN_STMT)) {
            String varName = stmt.getChild(0).get("name");
            JmmNode valueExpr = stmt.getChild(1);
            changed |= analyzeAndPropagateConstants(varName, valueExpr, intVars, boolVars, true);
        } else {
            changed |= simplifyExpression(stmt, intVars, boolVars);
        }

        return changed;
    }


    /**
     * Analyzes an expression and propagates constants.
     * @param targetVar The variable being assigned to.
     * @param expression The expression being analyzed.
     * @param integerVariables The map of integer variables.
     * @param booleanVariables The map of boolean variables.
     * @param isTopLevel
     * @return
     */
    private boolean analyzeAndPropagateConstants(String targetVar, JmmNode expression,
                                                 HashMap<String, Integer> integerVariables,
                                                 HashMap<String, Boolean> booleanVariables,
                                                 boolean isTopLevel) {

        // If the expression is a literal, store it as a constant
        switch(expression.getKind()){
            case "IntegerLiteral":
                if (isTopLevel) {
                    integerVariables.put(targetVar, Integer.parseInt(expression.get("value")));
                    return false;
                }
                break;
            case "BooleanLiteral":
                if (isTopLevel) {
                    booleanVariables.put(targetVar, Boolean.parseBoolean(expression.get("value")));
                    return false;
                }
                break;
            case "ParenExpr":
            case "NotExpr":
                // Recurse into the child of a parenthesis or a negate expression
                return analyzeAndPropagateConstants(targetVar, expression.getChild(0), integerVariables, booleanVariables, false);
            case "BinaryExpr":
                // Recurse into both sides of a binary expression
                boolean leftChanged = analyzeAndPropagateConstants(targetVar, expression.getChild(0), integerVariables, booleanVariables, false);
                boolean rightChanged = analyzeAndPropagateConstants(targetVar, expression.getChild(1), integerVariables, booleanVariables, false);
                return leftChanged || rightChanged;
            case "VarRefExpr":
                // Attempt to replace variable references with constant values
                String referencedVar = expression.get("name");

                // Skip if the expression refers to itself (e.g., x = x + 1)
                if (targetVar.equals(referencedVar)) {
                    return false;
                }
                // Attempt to replace variable references with constant values
                return replaceVariableWithConstant(expression, integerVariables, booleanVariables);
            default:
                // No constants found or replaced
                return false;
        }

        return false;
    }

    private boolean simplifyExpression(JmmNode expression,
                                       HashMap<String, Integer> integerVariables,
                                       HashMap<String, Boolean> booleanVariables) {

        switch(expression.getKind()) {
            case "IntegerLiteral":
            case "BooleanLiteral":
                return false;

            case "ParenExpr":
            case "NotExpr":
                return simplifyExpression(expression.getChild(0), integerVariables, booleanVariables);

            case "BinaryExpr":
                boolean leftChanged = simplifyExpression(expression.getChild(0), integerVariables, booleanVariables);
                boolean rightChanged = simplifyExpression(expression.getChild(1), integerVariables, booleanVariables);
                return leftChanged || rightChanged;

            case "VarRefExpr":
                return replaceVariableWithConstant(expression, integerVariables, booleanVariables);

            default:
                boolean changed = false;
                for (var child : expression.getChildren()) {
                    changed |= simplifyExpression(child, integerVariables, booleanVariables);
                }
                return changed;
        }
    }


    private boolean replaceVariableWithConstant(JmmNode expression,
                                                HashMap<String, Integer> integerVariables,
                                                HashMap<String, Boolean> booleanVariables) {
        String variableName = expression.get("name");
        AJmmNode constantNode;

        // Check if the variable has a known constant integer value
        if (integerVariables.containsKey(variableName)) {
            constantNode = new JmmNodeImpl(Collections.singletonList(INTEGER_LITERAL.toString()));
            constantNode.put("value", integerVariables.get(variableName).toString());
            constantNode.putObject("type", TypeUtils.newIntType());
        }
        // Or a known constant boolean value
        else if (booleanVariables.containsKey(variableName)) {
            constantNode = new JmmNodeImpl(Collections.singletonList(BOOLEAN_LITERAL.toString()));
            constantNode.put("value", booleanVariables.get(variableName).toString());
            constantNode.putObject("type", TypeUtils.newBooleanType());
        }
        // If no constant known, do nothing
        else {
            return false;
        }

        expression.replace(constantNode);
        return true;
    }


    private boolean fold(JmmNode node, SymbolTable symbolTable) {
        boolean folded = false;
        var kind = node.getKind();
        if(kind.equals("AssignStmt") || kind.equals("ArrayElementStmt")){
            folded |= foldExpression(node.getChild(node.getNumChildren() - 1), symbolTable);
        }
        var children = node.getChildren();
        for(var child : children) {
            folded |= fold(child, symbolTable);
        }
        return folded;
    }

    private boolean foldExpression(JmmNode expressionNode, SymbolTable symbolTable){
        boolean folded = false;
        if(!allowsEvaluation(expressionNode)) return false;
        if(expressionNode.getKind().equals("IntegerLiteral") || expressionNode.getKind().equals("BooleanLiteral")) return false;

        TypeUtils typeUtils = new TypeUtils(symbolTable);
        Type expressionType = typeUtils.getSyntaxExprType(expressionNode);

        AJmmNode constantNode;
        int result = evaluateExpression(expressionNode);

        if(expressionType.equals(TypeUtils.newBooleanType())){
            constantNode = new JmmNodeImpl(Collections.singletonList(BOOLEAN_LITERAL.toString()));
            constantNode.put("value", result == 1 ? "true" : "false");
            constantNode.putObject("type", TypeUtils.newBooleanType());
        }
        else{
            constantNode = new JmmNodeImpl(Collections.singletonList(INTEGER_LITERAL.toString()));
            constantNode.put("value", String.valueOf(result));
            constantNode.putObject("type", TypeUtils.newIntType());
        }
        expressionNode.replace(constantNode);
        return folded;
    }

    private boolean allowsEvaluation(JmmNode expression){
        switch (expression.getKind()){
            case "IntegerLiteral", "BooleanLiteral":
                return true;
            case "ParenExpr", "NotExpr":
                return allowsEvaluation(expression.getChild(0));
            case "BinaryExpr":
                boolean validLeftEvaluation = allowsEvaluation(expression.getChild(0));
                boolean validRightEvaluation = allowsEvaluation(expression.getChild(1));
                return validLeftEvaluation && validRightEvaluation;
            default:
                return false;
        }
    }

    private int evaluateExpression(JmmNode expression){
        switch(expression.getKind()){
            case "IntegerLiteral":
                return Integer.parseInt(expression.get("value"));
            case "BooleanLiteral":
                return expression.get("value").equals("true") ? 1 : 0;
            case "ParenExpr", "NotExpr":
                return evaluateExpression(expression.getChild(0));
            case "BinaryExpr":
                String operator = expression.get("op");
                int leftValue = evaluateExpression(expression.getChild(0));
                int rightValue = evaluateExpression(expression.getChild(1));
                return switch (operator) {
                    case "*" -> leftValue * rightValue;
                    case "/" -> leftValue / rightValue;
                    case "+" -> leftValue + rightValue;
                    case "-" -> leftValue - rightValue;
                    case "<=" -> {
                        if (leftValue <= rightValue) yield 1;
                        yield 0;
                    }
                    case "<" -> {
                        if (leftValue < rightValue) yield 1;
                        yield 0;
                    }
                    case ">" -> {
                        if (leftValue > rightValue) yield 1;
                        yield 0;
                    }
                    case ">=" -> {
                        if (leftValue >= rightValue) yield 1;
                        yield 0;
                    }
                    case "&&" -> {
                        if (leftValue == 1 && rightValue == 1) yield 1;
                        yield 0;
                    }
                    default -> 0;
                };
            default:
                return 0;
        }
    }


    @Override
    public OllirResult optimize(OllirResult ollirResult) {

        //TODO: Do your OLLIR-based optimizations here

        return ollirResult;
    }


}
