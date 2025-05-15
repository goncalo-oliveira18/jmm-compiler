package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.type.*;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.exceptions.NotImplementedException;

import java.util.HashMap;
import java.util.Map;

public class JasminUtils {
    private static final String NL = "\n";

    private final OllirResult ollirResult;

    public JasminUtils(OllirResult ollirResult) {
        // Can be useful to have if you expand this class with more methods
        this.ollirResult = ollirResult;
    }


    public String getModifier(AccessModifier accessModifier) {
        return accessModifier != AccessModifier.DEFAULT ?
                accessModifier.name().toLowerCase() + " " :
                "";
    }

    public String storeToString(Operand operand, int noReg){
        String type = operand.getType().toString();
        StringBuilder code = new StringBuilder();
        String jasminType = getJasminType(type).toLowerCase();
        if (jasminType.equals("z")) code.append("istore ").append(noReg).append(NL);
        else if (jasminType.startsWith("l")) code.append("astore ").append(noReg).append(NL);
        else code.append(jasminType).append("store ").append(noReg).append(NL);

        return code.toString();
    }



    public String loadToString(Operand operand, int noReg){
        String type = operand.getType().toString();
        StringBuilder code = new StringBuilder();
        String jasminType = getJasminType(type).toLowerCase();
        if (jasminType.equals("z")) code.append("iload ").append(noReg).append(NL);
        else if (jasminType.startsWith("l")) code.append("aload ").append(noReg).append(NL);
        else code.append(jasminType).append("load ").append(noReg).append(NL);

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
}
