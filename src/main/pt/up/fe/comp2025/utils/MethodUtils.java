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
            String methodPrefix = method.substring(0, method.length()-3);
            if (callName.startsWith(methodPrefix)) {
                candidates.add(method);
            }
        }

        return candidates;
    }

    public static String getCallNameInMethodFormat(JmmNode node) {
        // TODO
        return node.get("name").toString(); // WRONG!!
    }





    // ONLY USE THIS FUNCTION IF YOU HAVE GUARANTEES THAT THE METHOD CALL IS USING A METHOD OF OUR CLASS.
    // OTHERWISE, THERE ARE POSSIBILITIES OF FAILING
    public static String getMethodByFunctionName(List<String> methods, String functionNameCalled, List<JmmNode> args, TypeUtils typeUtils) {
        int maxNArgs = 0;
        String methodNameWithMaxArgs = "";
        for(String method : methods) {
            if(method.startsWith(functionNameCalled)) {
                // here, the method at the list starts with the correct name of the method.
                int numArgsMethod = countArgsInMethodName(method);

                if(numArgsMethod > maxNArgs){
                    maxNArgs = numArgsMethod;
                    methodNameWithMaxArgs = method;
                }

                if(numArgsMethod == args.size() && numArgsMethod == 0){
                    // success. called the method with 0 arguments. And, we found a correspondence.
                    return method;
                }

                if(numArgsMethod == args.size()){
                    // there is the same number of arguments, but need to check the type.
                    int i = 0;
                    boolean found = true;

                    // TODO: Update this for loop with new function below
                    for(String argMethod : method.substring(method.indexOf("(") + 1, method.indexOf(")")).split(",")) {
                        boolean isArray = argMethod.contains("[]");
                        if(isArray){
                            argMethod = argMethod.substring(0, argMethod.indexOf("[]"));
                        }
                        var typeOfArg = typeUtils.getSyntaxExprType(args.get(i));
                        if(!(typeOfArg.getName().equals(argMethod) && typeOfArg.isArray() == isArray)){
                            found = false;
                            break;
                        }
                        i++;
                    }
                    if(found){
                        return method;
                    }
                }

            }
        }

        // if nothing was returned until here: it's using a method with a vararg.
        // here, we use the methodNameWithMaxArgs
        List<String> argsMaxMethod = getArgsInMethodName(methodNameWithMaxArgs);


        // this is needed to avoid going after this "if" methods that do not have args. (for imported cases, basically)
        if(argsMaxMethod.isEmpty()){
            return null;
        }

        // TODO: THIS IS NOT YET FULLY DEVELOPED - IN THE LAST ARG WE MUST IGNORE THE isARRAY.
        if(argsMaxMethod.getLast().contains("[]")){
            // here, we know the last element is a vararg so maybe it's possible to have this methodcall. We will check all args of the method declaration.
            int i = 0;
            for(String argMethod : argsMaxMethod) {
                boolean isArray = argMethod.contains("[]");
                if(isArray){
                    argMethod = argMethod.substring(0, argMethod.indexOf("[]"));
                }
                var typeOfArg = typeUtils.getSyntaxExprType(args.get(i));
                if(i == maxNArgs - 1){
                    // if it's the last element of the array, then we just need to check the type
                    if(argMethod.equals(typeOfArg.getName())){
                        return methodNameWithMaxArgs;
                    }
                }else{
                    if(!(typeOfArg.getName().equals(argMethod) && typeOfArg.isArray() == isArray)){
                        return null;
                    }
                }
                i++;
            }
        }

        return null;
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

    public static List<String> getArgsInMethodName(String name) {
        List<String> args = new ArrayList<>();
        int start = name.indexOf('(');
        int end = name.lastIndexOf(')');
        if(start != -1 && end != -1){
            var argSpace = name.substring(start +1, end);
            if(argSpace.isEmpty()){
                return args;
            }else{
                return Arrays.stream(argSpace.split(",")).toList();
            }
        }
        return args;
    }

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
