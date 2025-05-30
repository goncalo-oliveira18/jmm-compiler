package pt.up.fe.comp2025.utils;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class MethodUtils {

    public static String getMethodName(JmmNode node) {
        if (node.hasAttribute("completeName")) {
            return node.get("completeName");
        }

        List<JmmNode> params = node.getChildren(Kind.PARAM);
        StringBuilder name = new StringBuilder(node.get("name"));
        name.append("(");
        for (JmmNode param : params) {
            name.append(param.getChild(0).get("name"));
            if(param.getChild(0).get("isArray").equals("true")){
                name.append("[]");
            }
            name.append(",");
        }
        if(!params.isEmpty()){
            name.deleteCharAt(name.length() - 1); // só para remover a vírgula
        }
        name.append(")");

        node.put("completeName", name.toString());

        return name.toString();
    }

    public static String getCallMethodName(JmmNode node, TypeUtils typeUtils) {
        List<JmmNode> params = node.getChildren().subList(1, node.getChildren().size());

        StringBuilder name = new StringBuilder(node.get("name"));
        name.append("(");
        for (JmmNode param : params) {
            Type paramType = typeUtils.getSyntaxExprType(param);
            name.append(paramType.getName());
            if(paramType.isArray()){
                name.append("[]");
            }
            name.append(",");
        }
        if(!params.isEmpty()){
            name.deleteCharAt(name.length() - 1); // só para remover a vírgula
        }
        name.append(")");

        return name.toString();
    }

    public static List<String> getCandidateMethods(JmmNode node, SymbolTable table, TypeUtils typeUtils) {
        String callName = MethodUtils.getCallMethodName(node, typeUtils);

        var methods = table.getMethods();

        List<String> candidates = new ArrayList<>();
        for (String method : methods) {
            String methodPrefix;

            if (method.endsWith("[])")) methodPrefix = method.substring(0, method.length() - 3);
            else methodPrefix = method.substring(0, method.length() - 1);

            if (callName.startsWith(methodPrefix)) {
                candidates.add(method);
            }
        }

        return candidates;
    }
}
