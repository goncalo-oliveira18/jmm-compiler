package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.Instruction;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.HashMap;
import java.util.Map;

public class JasminUtils {
    private static final String NL = "\n";

    private final OllirResult ollirResult;

    int stack_pointer;
    int max_stack_pointer;

    public JasminUtils(OllirResult ollirResult) {
        // Can be useful to have if you expand this class with more methods
        this.ollirResult = ollirResult;
    }


    public String getModifier(AccessModifier accessModifier) {
        return accessModifier != AccessModifier.DEFAULT ?
                accessModifier.name().toLowerCase() + " " :
                "";
    }

    public int countStackRequired(Instruction instruction){
        var t = instruction.getInstType();
        switch(t){

            case CALL:
                // TODO : REVIEW THIS CALCULATION.
                return instruction.getChildren().size() - 1; // basically remove the name of the function that is not loaded.
            case ASSIGN:
                Instruction rhs = (Instruction) instruction.getChildren().get(1);
                var lhs = instruction.getChildren().get(0);

                // Detect array store: lhs is array access, rhs is value
                if (lhs instanceof ArrayOperand) {
                    return countStackRequired(rhs) + 2;
                }
                return countStackRequired(rhs);
                /*
            case ASSIGN:
                var a = instruction.getChildren();
                return countStackRequired((Instruction) instruction.getChildren().get(1));
                */
            case BRANCH:
                return instruction.getChildren().size();
            case PUTFIELD:
                return 2;

            case GETFIELD:
                return 1; // TODO: REVIEW THIS!
            case RETURN:
                return instruction.getChildren().size(); // how many stuff are returned at return (0 or 1, usually)

            case UNARYOPER:
                return 1; // no testing.. There are no tests that track this. I imagine that only involves 1 element
            case BINARYOPER:
                return 2;
            case NOPER:
                return 1;
            case null, default:
                return 0; // basically, goto instruction
        }
    }

    public void resetStackLimit() {
        stack_pointer = 0;
        max_stack_pointer = 1;
    }

    public void pushStackLimit(int numPushes) {
        stack_pointer += numPushes;
        if (stack_pointer > max_stack_pointer) max_stack_pointer = stack_pointer;
    }

    public void popStackLimit(int numPops) {
        stack_pointer -= numPops;
    }

    public String storeToString(Operand operand, int noReg){
        popStackLimit(1);

        String type = operand.getType().toString();
        StringBuilder code = new StringBuilder();
        String jasminType = getJasminType(type).toLowerCase();

        if (jasminType.equals("i") || jasminType.equals("z")) code.append("istore");
        else code.append("astore");

        if (noReg <= 3) code.append("_").append(noReg).append(NL);
        else code.append(" ").append(noReg).append(NL);

        return code.toString();
    }

    public String loadToString(Operand operand, int noReg){
        pushStackLimit(1);

        String type = operand.getType().toString();
        StringBuilder code = new StringBuilder();
        String jasminType = getJasminType(type).toLowerCase();

        if (jasminType.equals("i") || jasminType.equals("z")) code.append("iload");
        else code.append("aload");

        if (noReg <= 3) code.append("_").append(noReg).append(NL);
        else code.append(" ").append(noReg).append(NL);

        return code.toString();
    }

    public String getJasminType(String typeName) {
        if (typeName.endsWith("[]")) return "[" + getJasminType(typeName.substring(0, typeName.length() - 2));
        if (typeName.startsWith("OBJECTREF")) return getJasminType(typeName.substring(10, typeName.length()-1));

        return switch (typeName) {
            case "INT32" -> "I";
            case "BOOLEAN" -> "Z";
            case "VOID" -> "V";
            case "STRING" -> "Ljava/lang/String;";
            default -> "L" + typeName;
        };
    }

    public String getFieldDescriptor(Operand classOperand, Operand fieldOperand){
        // Validate classOperand and fieldOperand
        if (classOperand == null || fieldOperand == null) {
            throw new IllegalArgumentException("Operands cannot be null");
        }
        if (!(classOperand.getType() instanceof ClassType)) {
            throw new IllegalArgumentException("classOperand must have a ClassType");
        }
        String className = ((ClassType) classOperand.getType()).getName();
        String fieldName = fieldOperand.getName();
        return className + "/" + fieldName;
    }
}
