package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.inst.Instruction;
import org.specs.comp.ollir.tree.TreeNode;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class JmmOptimizationImpl implements JmmOptimization {
    Pattern varNamePattern = Pattern.compile("Operand: ([a-zA-Z_][a-zA-Z0-9_]*)\\.");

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

        return semanticsResult;
    }

    private boolean changesBetweenInOutSets(ArrayList<HashSet<String>> inSetsList, ArrayList<HashSet<String>> outSetsList, ArrayList<HashSet<String>> inSetsLineList, ArrayList<HashSet<String>> outSetsLineList) {
        for (int i = 0; i < outSetsList.size(); i++) {
            if ((inSetsList.get(i).size() != inSetsLineList.get(i).size()) || (outSetsList.get(i).size() != outSetsLineList.get(i).size())) return true;
        }

        return false;
    }

    private String getVarName(String operand) {
        Matcher matcher = varNamePattern.matcher(operand);
        if (matcher.find()) return matcher.group(1);
        return null;
    }

    private void getAllVarNames(TreeNode node, HashSet<String> set) {
        if (node.toString().startsWith("Operand: ")) set.add(getVarName(node.toString()));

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
        }
        else {
            for (TreeNode child : instruction.getChildren()) {
                getAllVarNames(child, useSet);
            }
        }

        return useSet;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {

        //TODO: Do your OLLIR-based optimizations here

        // Register Allocation Optimization
        if (ollirResult.getConfig().get("registerAllocation") != null && !ollirResult.getConfig().get("registerAllocation").equals("-1")) {
            System.out.println("Optimizing " + ollirResult.getConfig().get("registerAllocation"));

            for (var method : ollirResult.getOllirClass().getMethods()) {
                ArrayList<HashSet<String>> inSetsList = new ArrayList<>();
                ArrayList<HashSet<String>> outSetsList = new ArrayList<>();
                ArrayList<HashSet<String>> inSetsLineList = new ArrayList<>();
                ArrayList<HashSet<String>> outSetsLineList = new ArrayList<>();

                ArrayList<String> defs = new ArrayList<>();
                ArrayList<HashSet<String>> useSets = new ArrayList<>();

                ArrayList<Instruction> instructions = method.getInstructions();
                int numberOfInstructions = instructions.size();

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
                    for (int i = 0; i < numberOfInstructions; i++) {
                        // Copy the present sets to check differences in the final
                        inSetsLineList.set(i, new HashSet<>(inSetsList.get(i)));
                        outSetsLineList.set(i, new HashSet<>(outSetsList.get(i)));

                        // Get def and useSet
                        String def = defs.get(i);
                        HashSet<String> useSet = useSets.get(i);

                        // Calculate new live IN
                        inSetsList.set(i, useSet);
                        if (def != null) outSetsList.get(i).remove(def);
                        inSetsList.get(i).addAll(outSetsList.get(i));

                        // Calculate new live OUT
                        HashSet<String> newOutSet = new HashSet<>();
                        for (int j = numberOfInstructions - 1; j > i; j--) {
                            newOutSet.addAll(inSetsList.get(j));
                            newOutSet.remove(defs.get(j));
                        }
                        outSetsList.set(i, newOutSet);
                    }
                }
                while (changesBetweenInOutSets(inSetsList, outSetsList, inSetsLineList, outSetsLineList));

                System.out.println("Liveness analysis check");
            }
        }

        return ollirResult;
    }


}
