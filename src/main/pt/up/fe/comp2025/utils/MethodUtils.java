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





    public static List<String> getMethodByFunctionName(List<String> methods, String functionNameCalled, List<JmmNode> args) {
        List<String> resMethods = new ArrayList<>();
        for(String method : methods) {
            if(method.startsWith(functionNameCalled)) {
                // here, the method at the list starts with the correct name of the method.
                int numArgsMethod = countArgsInMethodName(method);

                if(numArgsMethod == args.size() && numArgsMethod == 0){
                    // success. called the method with 0 arguments. And, we found a correspondence.
                    resMethods.add(method);
                    continue;
                }

                if(numArgsMethod == args.size()){
                    // there is the same number of arguments, but need to check the type.
                    int i = 0;
                    boolean found = true;
                    for(String argMethod : method.substring(method.indexOf("(") + 1, method.indexOf(")")).split(",")) {
                        boolean isArray = argMethod.contains("[]");
                        if(isArray){
                            argMethod = argMethod.substring(0, argMethod.indexOf("[]"));
                        }
                        if(args.get(i).equals(argMethod)){

                        }

                        i++;
                    }
                }
                resMethods.add(method);
            }
        }
        return resMethods;
    }


    /* USELESS... We use the SymbolTable and not the JMMSymbolTable..
    it's impossible to use this
    // This gets as input the name of the method like "add" and returns all methods that have that name. It's the responsibility of the user of this method to check if the function is the correct one.
    public List<String> getMethodsbyFunctionName(String functionName) {
        List<String> methods = new ArrayList<>();
        for (var method : this.methods) {
            if (method.startsWith(functionName)){
                methods.add(method);
            }
        }
        return methods;
    }*/


    public static int countArgsInMethodName(String name){
        int start = name.indexOf('(');
        int end = name.lastIndexOf(')');
        if (start != -1 && end != -1 && start < end) {
            String args = name.substring(start + 1, end);
            if(args.isEmpty()){
                return 0; // there are no arguments = 0.
            }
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
