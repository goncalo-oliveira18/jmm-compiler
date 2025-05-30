package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.ArrayOperand;
import org.specs.comp.ollir.inst.AssignInstruction;
import org.specs.comp.ollir.inst.Instruction;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.ArrayType;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmNode;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.CompilerConfig;
import pt.up.fe.comp2025.ConfigOptions;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCollections;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static pt.up.fe.comp2025.ast.Kind.*;

public class JmmOptimizationImpl implements JmmOptimization {
    Pattern varNamePattern = Pattern.compile("Operand: ([a-zA-Z_][a-zA-Z0-9_]*)\\.");
    Pattern tagsPattern = Pattern.compile("^\\s*\\w+:$");

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

        //System.out.println("\nOLLIR:\n\n" + ollirCode);
        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }


    private boolean changesBetweenInOutSets(ArrayList<HashSet<String>> inSetsList, ArrayList<HashSet<String>> outSetsList, ArrayList<HashSet<String>> inSetsLineList, ArrayList<HashSet<String>> outSetsLineList) {
        for (int i = 0; i < outSetsList.size(); i++) {
            if ((inSetsList.get(i).size() != inSetsLineList.get(i).size()) || (outSetsList.get(i).size() != outSetsLineList.get(i).size()))
                return true;
        }

        return false;
    }

    private String getVarName(String operand) {
        Matcher matcher = varNamePattern.matcher(operand);
        if (matcher.find()) return matcher.group(1);
        return null;
    }

    private void getAllVarNames(TreeNode node, HashSet<String> set) {
        String nodeStr = node.toString();
        if (nodeStr.startsWith("Operand: ") && !nodeStr.contains(".CLASS")) set.add(getVarName(nodeStr));

        else {
            for (TreeNode child : node.getChildren()) {
                getAllVarNames(child, set);
            }
        }
    }

    private String getDef(Instruction instruction) {
        if (!instruction.getInstType().toString().equals("ASSIGN")) return null;
        return getVarName(instruction.getChildren().getFirst().toString());
    }

    private HashSet<String> getUseSet(Instruction instruction) {
        HashSet<String> useSet = new HashSet<>();

        if (instruction.getInstType().toString().equals("ASSIGN")) {
            getAllVarNames(instruction.getChildren().get(1), useSet);

            AssignInstruction assignInstruction = (AssignInstruction) instruction;

            if (assignInstruction.getDest() instanceof ArrayOperand) {
                useSet.add(((ArrayOperand) assignInstruction.getDest()).getName());
            }
        } else {
            for (TreeNode child : instruction.getChildren()) {
                getAllVarNames(child, useSet);
            }
        }

        return useSet;
    }

    private String removeInstructions(String code, String methodName, HashSet<Integer> instructionsToDeleteNumbers) {
        String[] lines = code.split("\n");
        StringBuilder result = new StringBuilder();

        boolean inMethod = false;
        int instructionNumber = 0;

        for (int i = 0; i < lines.length; i++) {
            String line = lines[i];
            String trimmedLine = line.trim();

            if (!inMethod) {
                // Check if we are already inside the method
                if (trimmedLine.startsWith(".method") && trimmedLine.contains(" " + methodName + "(")) {
                    inMethod = true;
                }
                result.append(line).append("\n");
            } else {
                // We are already inside the method
                if (trimmedLine.startsWith("}")) {
                    inMethod = false;
                    result.append(line).append("\n");
                } else {
                    Matcher matcher = tagsPattern.matcher(trimmedLine);
                    if (!trimmedLine.isEmpty() && !matcher.find()) {
                        if (instructionsToDeleteNumbers.contains(instructionNumber)) {
                            instructionNumber++;
                            continue;
                        }
                        instructionNumber++;
                    }
                    result.append(line).append("\n");
                }
            }
        }

        return result.toString();
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {

        //TODO: Do your OLLIR-based optimizations here

        boolean regAllocOpt = ollirResult.getConfig().get("registerAllocation") != null && !ollirResult.getConfig().get("registerAllocation").equals("-1");
        boolean deadCodeEliminationOpt = ollirResult.getConfig().get("extra") != null && ollirResult.getConfig().get("extra").equals("true");

        // Register Allocation Optimization
        if (regAllocOpt || deadCodeEliminationOpt) {
            System.out.println("Optimizing " + ollirResult.getConfig().get("registerAllocation"));

            ollirResult.getOllirClass().buildCFGs();

            int methodIterator = 0;
            while (methodIterator < ollirResult.getOllirClass().getMethods().size()) {
                var method = ollirResult.getOllirClass().getMethods().get(methodIterator);

                // Liveness Analysis

                ArrayList<HashSet<String>> inSetsList = new ArrayList<>();
                ArrayList<HashSet<String>> outSetsList = new ArrayList<>();
                ArrayList<HashSet<String>> inSetsLineList = new ArrayList<>();
                ArrayList<HashSet<String>> outSetsLineList = new ArrayList<>();

                ArrayList<String> defs = new ArrayList<>();
                ArrayList<HashSet<String>> useSets = new ArrayList<>();

                ArrayList<Instruction> instructions = method.getInstructions();
                int numberOfInstructions = instructions.size();

                HashSet<Integer> instructionsToDeleteIndexes = new HashSet<>();

                for (int i = 0; i < numberOfInstructions; i++) {
                    // Initialize in and out sets
                    inSetsList.add(new HashSet<>());
                    outSetsList.add(new HashSet<>());
                    inSetsLineList.add(new HashSet<>());
                    outSetsLineList.add(new HashSet<>());

                    // Calculate def
                    String def = getDef(instructions.get(i));
                    defs.add(def);

                    // Calculate use set
                    HashSet<String> useSet = getUseSet(instructions.get(i));
                    useSets.add(useSet);
                }

                do {
                    for (int i = numberOfInstructions - 1; i >= 0; i--) {
                        // Copy the present sets to check differences in the final
                        inSetsLineList.set(i, new HashSet<>(inSetsList.get(i)));
                        outSetsLineList.set(i, new HashSet<>(outSetsList.get(i)));

                        // Get def and useSet
                        String def = defs.get(i);
                        HashSet<String> useSet = useSets.get(i);

                        // Calculate new live OUT
                        for (var succ : instructions.get(i).getSuccessors()) {
                            if (succ.getId() != 0) outSetsList.get(i).addAll(inSetsList.get(succ.getId() - 1));
                        }

                        // Calculate new live IN
                        boolean useSetContainsDef = (def != null) && useSet.contains(def);
                        inSetsList.get(i).clear();
                        inSetsList.get(i).addAll(useSet);
                        inSetsList.get(i).addAll(outSetsList.get(i));
                        if (!useSetContainsDef) inSetsList.get(i).remove(def);
                    }
                }
                while (changesBetweenInOutSets(inSetsList, outSetsList, inSetsLineList, outSetsLineList));

                // Dead code elimination

                if (deadCodeEliminationOpt) {

                    // Check if a given instruction is useful or not. If not the instruction will be deleted next

                    for (int i = 0; i < numberOfInstructions; i++) {
                        if (defs.get(i) == null) continue;

                        String def = defs.get(i);
                        if (!outSetsList.get(i).contains(def)) {
                            instructionsToDeleteIndexes.add(i);
                        }
                    }

                    // Delete dead code from ollir result

                    if (!instructionsToDeleteIndexes.isEmpty()) {
                        List<Report> saveReports = ollirResult.getReports();
                        ollirResult = new OllirResult(removeInstructions(ollirResult.getOllirCode(), method.getMethodName(), instructionsToDeleteIndexes), ollirResult.getConfig());
                        SpecsCollections.concat(ollirResult.getReports(), saveReports);
                        ollirResult.getOllirClass().buildCFGs();

                        // these continue is to not reach the instruction "methodIterator++;"
                        // can happen that there is some code that only appears to do useful things because of the code that is already eliminated
                        // it will run the algorithm again to check if now there is some other code that can be eliminated
                        continue;
                    }
                }

                // Goes inside only if we are doing regAllocOpt
                if (regAllocOpt) {

                    // Interference Graph

                    // Preventing dead variables
                    for (int i = 0; i < numberOfInstructions; i++) {
                        outSetsLineList.get(i).add(defs.get(i));
                    }

                    // Creating the graph
                    HashMap<String, HashSet<String>> graph = new HashMap<>();
                    var methodVars = method.getVarTable();

                    for (String varName : methodVars.keySet()) {
                        if (methodVars.get(varName).toString().startsWith("LOCAL") && !methodVars.get(varName).toString().startsWith("LOCAL THIS(this)")) {
                            graph.put(varName, new HashSet<>());
                        }
                    }

                    // Finding all interferences and put them as edges in graph
                    for (int i = 0; i < numberOfInstructions; i++) {
                        HashSet<String> inSet = inSetsList.get(i);
                        HashSet<String> outSet = outSetsList.get(i);

                        for (String varName : graph.keySet()) {
                            if (inSet.contains(varName)) {
                                for (String otherVar : inSet) {
                                    if (!otherVar.equals(varName) && graph.containsKey(otherVar)) {
                                        graph.get(varName).add(otherVar);
                                    }
                                }
                            }

                            if (outSet.contains(varName)) {
                                for (String otherVar : outSet) {
                                    if (!otherVar.equals(varName) && graph.containsKey(otherVar)) {
                                        graph.get(varName).add(otherVar);
                                    }
                                }
                            }
                        }
                    }

                    // Graph Coloring

                    int firstFreeRegister = methodVars.size() - graph.size();
                    int nextReg = firstFreeRegister;
                    HashMap<String, Integer> registers = new HashMap<>();

                    for (String varName : graph.keySet()) {
                        HashSet<Integer> conflicts = new HashSet<>();

                        for (String edge : graph.get(varName)) {
                            if (registers.containsKey(edge)) {
                                conflicts.add(registers.get(edge));
                            }
                        }

                        boolean allocated = false;
                        int possibleRegister = firstFreeRegister;

                        while (possibleRegister <= nextReg) {
                            if (!conflicts.contains(possibleRegister)) {
                                registers.put(varName, possibleRegister);
                                allocated = true;
                                break;
                            }
                            possibleRegister++;
                        }

                        if (!allocated) {
                            registers.put(varName, ++nextReg);
                        }
                    }

                    // Update Registers

                    for (var varName : registers.keySet()) {
                        methodVars.get(varName).setVirtualReg(registers.get(varName));
                    }

                    int maxAllowedNumberOfRegisters = Integer.parseInt(ollirResult.getConfig().get("registerAllocation"));
                    if (maxAllowedNumberOfRegisters != 0 && maxAllowedNumberOfRegisters < nextReg) {
                        ollirResult.getReports().add(Report.newError(Stage.OPTIMIZATION, -1, -1, "Not enough registers to store every variable. The minimum required would be " + nextReg + " registers.", new RuntimeException()));
                    }

                }

                methodIterator++;
            }
        }

        if(ollirResult.getConfig().get("extra") != null){
        var optDeadIfs = ollirResult.getConfig().get("extra") != null && ollirResult.getConfig().get("extra").equals("true");

        if(optDeadIfs){
            // search for "if(1.bool) goto XXXX"
            // store XXXX
            // delete everything from if to XXXX:


            // removes unneeded while(false) and if(true) - The "endifX" and "endwhileX" are not removed for simplicity.
            var code = ollirResult.getOllirCode();
            Pattern deadIfpattern = Pattern.compile(
                    "if.?\\((1\\.bool|!\\.bool 0\\.bool)\\) goto (\\w+?);([\\S\\s]+?)\\2:"
                    , Pattern.DOTALL);

            Matcher matcher = deadIfpattern.matcher(code);

            // removes unneeded if(false)

            String modifiedCode = matcher.replaceAll("");


            modifiedCode = modifiedCode.replaceAll(
                    "if\\(0\\.bool\\) goto then(\\d+?);\n" +
                            "([\\S\\s]+?)\n" +
                            "goto ([\\S\\s]+?)" +
                            "then\\1:\n" +
                            "([\\S\\s]+?)\n" +
                            "endif\\1:",
                    "$2"
            );

            ollirResult = new OllirResult(modifiedCode, ollirResult.getConfig());
        }
        }

        return ollirResult;
    }


    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {


        //TODO: Do your AST-based optimizations here
        var semanticsResultConfig = semanticsResult.getConfig();
        System.out.println(semanticsResultConfig);
        if(CompilerConfig.getOptimize(semanticsResultConfig)) {
            boolean optimized = true;
            while (optimized) {
                optimized = propagate(semanticsResult.getRootNode(), semanticsResult.getSymbolTable());
                optimized |= fold(semanticsResult.getRootNode(), semanticsResult.getSymbolTable());
            }
        }

        return semanticsResult;
    }

    /**
     * Propagates constants in the AST.
     *
     * @param rootNode    The root node of the AST.
     * @param symbolTable The symbol table of the program.
     * @return True if any constant was propagated, false otherwise.
     */
    private boolean propagate(JmmNode rootNode, SymbolTable symbolTable) {
        boolean propagated = false;
        var methods = rootNode.getChildren(CLASS_DECL).getFirst().getChildren(METHOD_DECL);
        for (var method : methods) {
            propagated |= propagateMethod(method, symbolTable);
        }
        return propagated;
    }

    /**
     * Propagates constants in a method.
     *
     * @param methodNode  The method node.
     * @param symbolTable The symbol table of the program.
     * @return True if any constant was propagated, false otherwise.
     */
    private boolean propagateMethod(JmmNode methodNode, SymbolTable symbolTable) {
        HashMap<String, Integer> integerVariables = new HashMap<>();
        HashMap<String, Boolean> booleanVariables = new HashMap<>();
        boolean propagated = false;
        var statements = methodNode.getChildren(STMT);
        for (var statement : methodNode.getChildren(STMT)) {
            //System.out.println(statement);
            if (statement.isInstance(ASSIGN_STMT)) {
                var variable = statement.getChild(0).get("name");
                var expression = statement.getChild(1);
                propagated |= analyzeAndPropagateConstants(variable, expression, integerVariables, booleanVariables, true);
            } else if (statement.isInstance(RETURN_STMT)) {
                var expression = statement.getChild(0);
                propagated |= simplifyExpression(expression, integerVariables, booleanVariables);
            } else if (statement.isInstance(IF_ELSE_STMT)) {
                propagated |= simplifyExpression(statement.getChild(0), integerVariables, booleanVariables);
                propagated |= processIfStatement(statement, integerVariables, booleanVariables);
            } else if (statement.isInstance(WHILE_STMT)) {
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
        // Create copies of the global variable maps for the body, without the vars that are reassigned inside the While Body
        HashMap<String, Integer> bodyIntVars = filterChangedVars(globalIntVars, body);
        HashMap<String, Boolean> bodyBoolVars = filterChangedVars(globalBoolVars, body);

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


    private <T> HashMap<String, T> filterChangedVars(HashMap<String, T> globalVars, JmmNode body) {
        HashMap<String, T> filtered = new HashMap<>();
        for (var entry : globalVars.entrySet()) {
            if (!varReassigned(body, entry.getKey())) {
                filtered.put(entry.getKey(), entry.getValue());
            }
        }
        return filtered;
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

    //Check if a variable has been reassigned inside a Block Statement
    private boolean varReassigned(JmmNode node, String varName) {
        if (node.isInstance(BLOCK_STMT)) {
            boolean reassigned = false;
            for (var child : node.getChildren()) {
                reassigned |= varReassigned(child, varName);
            }
            return reassigned;
        }
        String kind = Kind.fromString(node.getKind()).toString();
        if(kind.equals("AssignStmt") || kind.equals("ArrayElementStmt")) {
            return node.getChild(0).get("name").equals(varName);
        }
        return false;
    }


    /**
     * Analyzes an expression and propagates constants.
     *
     * @param targetVar        The variable being assigned to.
     * @param expression       The expression being analyzed.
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
        switch (expression.getKind()) {
            case "IntegerLiteral":
                if (isTopLevel) {
                    if(integerVariables.containsKey(targetVar)) {
                        integerVariables.replace(targetVar, Integer.parseInt(expression.get("value")));
                    }
                    else integerVariables.put(targetVar, Integer.parseInt(expression.get("value")));
                    return false;
                }
                break;
            case "BooleanLiteral":
                if (isTopLevel) {
                    if(booleanVariables.containsKey(targetVar)) {
                        booleanVariables.replace(targetVar, Boolean.parseBoolean(expression.get("value")));
                    }
                    else booleanVariables.put(targetVar, Boolean.parseBoolean(expression.get("value")));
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
                boolean changed = replaceVariableWithConstant(expression, integerVariables, booleanVariables);
                // if the expression refers to itself (e.g., x = x + 1), remove it from constant variables list
                if (targetVar.equals(referencedVar)) {
                    integerVariables.remove(targetVar);
                    booleanVariables.remove(targetVar);
                }
                // Attempt to replace variable references with constant values
                return changed;
            default:
                // No constants found or replaced
                return false;
        }

        return false;
    }

    private boolean simplifyExpression(JmmNode expression,
                                       HashMap<String, Integer> integerVariables,
                                       HashMap<String, Boolean> booleanVariables) {

        switch (expression.getKind()) {
            case "IntegerLiteral":
            case "BooleanLiteral":
                return false;

            case "AssignStmt":
                return simplifyExpression(expression.getChild(1), integerVariables, booleanVariables);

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
        folded |= foldExpression(node, symbolTable);
        var children = node.getChildren();
        for (var child : children) {
            folded |= fold(child, symbolTable);
        }
        return folded;
    }

    private boolean foldExpression(JmmNode expressionNode, SymbolTable symbolTable) {
        boolean folded = false;
        if (!allowsEvaluation(expressionNode)) return false;
        if (expressionNode.getKind().equals("IntegerLiteral") || expressionNode.getKind().equals("BooleanLiteral"))
            return false;

        TypeUtils typeUtils = new TypeUtils(symbolTable);
        Type expressionType = typeUtils.getSyntaxExprType(expressionNode);

        AJmmNode constantNode;
        int result = evaluateExpression(expressionNode);

        if (expressionType.equals(TypeUtils.newBooleanType())) {
            constantNode = new JmmNodeImpl(Collections.singletonList(BOOLEAN_LITERAL.toString()));
            constantNode.put("value", result == 1 ? "true" : "false");
            constantNode.putObject("type", TypeUtils.newBooleanType());
        } else {
            constantNode = new JmmNodeImpl(Collections.singletonList(INTEGER_LITERAL.toString()));
            constantNode.put("value", String.valueOf(result));
            constantNode.putObject("type", TypeUtils.newIntType());
        }
        expressionNode.replace(constantNode);
        return true;
    }

    private boolean allowsEvaluation(JmmNode expression) {
        switch (expression.getKind()) {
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

    private int evaluateExpression(JmmNode expression) {
        switch (expression.getKind()) {
            case "IntegerLiteral":
                return Integer.parseInt(expression.get("value"));
            case "BooleanLiteral":
                return expression.get("value").equals("true") ? 1 : 0;
            case "ParenExpr":
                return evaluateExpression(expression.getChild(0));
            case "NotExpr":
                return evaluateExpression(expression.getChild(0)) == 1 ? 0 : 1;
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
}
