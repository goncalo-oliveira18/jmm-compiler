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

    public String storeToString(int noReg, String jasminType){
        popStackLimit(1);

        StringBuilder code = new StringBuilder();

        if (jasminType.equals("i") || jasminType.equals("z")) code.append("istore");
        else code.append("astore");

        if (noReg <= 3) code.append("_").append(noReg).append(NL);
        else code.append(" ").append(noReg).append(NL);

        return code.toString();
    }

    public String storeToString(Operand operand, int noReg){
        String type = operand.getType().toString();
        String jasminType = getJasminType(type).toLowerCase();

        return storeToString(noReg, jasminType);
    }

    public String loadToString(int noReg, String jasminType){
        pushStackLimit(1);

        StringBuilder code = new StringBuilder();

        if (jasminType.equals("i") || jasminType.equals("z")) code.append("iload");
        else code.append("aload");

        if (noReg <= 3) code.append("_").append(noReg).append(NL);
        else code.append(" ").append(noReg).append(NL);

        return code.toString();
    }

    public String loadToString(Operand operand, int noReg){
        String type = operand.getType().toString();
        String jasminType = getJasminType(type).toLowerCase();

        return loadToString(noReg, jasminType);
    }

    public String getCompleteNameClass(String className) {
        var ollirClass = ollirResult.getOllirClass();

        if (ollirClass.getClassName().equals(className)) return className;

        for (var importedClass : ollirClass.getImports()) {
            if (importedClass.equals(className) || importedClass.endsWith("." + className)) return importedClass.replace('.', '/');
        }

        return null;
    }

    public String getJasminType(String typeName) {
        if (typeName.endsWith("[]")) return "[" + getJasminType(typeName.substring(0, typeName.length() - 2));
        if (typeName.startsWith("OBJECTREF")) return "L" + getCompleteNameClass(typeName.substring(10, typeName.length()-1)) + ";";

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
