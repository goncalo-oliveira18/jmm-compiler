package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.inst.Instruction;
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

    private String getDef(Instruction instruction) {
        if (!instruction.getInstType().toString().equals("ASSIGN")) return null;
        return getVarName(instruction.getChildren().getFirst().toString());
    }

    private HashSet<String> getUse(Instruction instruction) {
        System.out.println(instruction);

        return null;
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

                ArrayList<Instruction> instructions = method.getInstructions();

                for (int i = 0; i < instructions.size(); i++) {
                    inSetsList.add(new HashSet<>());
                    outSetsList.add(new HashSet<>());
                    inSetsLineList.add(new HashSet<>());
                    outSetsLineList.add(new HashSet<>());
                }

                do {
                    int i = 0;
                    for (var instruction : instructions) {
                        inSetsLineList.get(i).addAll(inSetsList.get(i));
                        outSetsLineList.get(i).addAll(outSetsList.get(i));

                        // TODO: Acabar aqui o algoritmo depois dos uses e defs estarem feitos

                        String def = getDef(instruction);
                        if (def != null) inSetsLineList.get(i).add(def);
                        HashSet<String> use = getUse(instruction);
                        System.out.println(use);

                        i++;
                    }
                }
                while (changesBetweenInOutSets(inSetsList, outSetsList, inSetsLineList, outSetsLineList));

                for (var instruction : instructions) {
                    System.out.println(instruction);
                }
            }
        }

        return ollirResult;
    }


}
