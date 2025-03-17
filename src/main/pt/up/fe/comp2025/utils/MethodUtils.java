package pt.up.fe.comp2025.utils;

import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.Kind;

import java.util.ArrayList;
import java.util.List;

public class MethodUtils {

    public static String getMethodName(JmmNode node) {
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
        return name.toString();
    }


    public static String getCallNameInMethodFormat(JmmNode node) {
        // TODO
        return node.get("name").toString(); // WRONG!!
    }


    public static String getNameFromMethod(String method) {
        int end = method.indexOf('(');
        return method.substring(0, end);
    }

    public static int countArgsInMethodName(String name){
        int start = name.indexOf('(');
        int end = name.lastIndexOf(')');
        if (start != -1 && end != -1 && start < end) {
            String args = name.substring(start + 1, end);
            return args.split(",").length;
        }
        return 0; // something very wrong happened if code reaches here.
    }

    public static Boolean checkifCallIsValid(JmmNode node, List<String> methodNames) {
        String callMethodName = getCallNameInMethodFormat(node);

        for(String methodName : methodNames){
            if(callMethodName.equals(methodName)){
                return true; // it was found - easy!!
            }
        }

        // if we reach here, then we are dealing with methodoverloading
        for(String methodName : methodNames){
            //todo
            return false;
        }
        return false;

    }

}
