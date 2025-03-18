package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;
import pt.up.fe.comp2025.utils.MethodUtils;

import java.util.ArrayList;
import java.util.List;


public class Method extends AnalysisVisitor {
    public Method(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethod);
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
        addVisit(Kind.LENGTH_EXPR, this::visitLengthExpr);
    }

    // Checks if vararg argument was used and was not the last argument
    private Void visitMethod(JmmNode method, SymbolTable table) {
        var params = method.getChildren(Kind.PARAM);
        boolean varargFound = false;

        // Check if the method requires a return!
        if(!method.getChild(0).getKind().equals(Kind.VOID_TYPE.toString())){
            // this means that the function requires some output (the return is not null)

            if(!method.getChildren(Kind.RETURN_STMT).isEmpty()){
                // there is some return statement

                if(!typeUtils.getSyntaxExprType(method.getChildren(Kind.RETURN_STMT).getFirst().getChild(0)).equals(typeUtils.getSyntaxExprType(method.getChild(0))) && !typeUtils.getSyntaxExprType(method.getChildren(Kind.RETURN_STMT).getFirst().getChild(0)).getName().equals("unknown")){
                    // means that the return != type the function was created for
                    // we also check that the return is not a unknown
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    method.getLine(),
                                    method.getColumn(),
                                    "Return does not correspond to the return type of method signature",
                                    null
                            )
                    );
                }
            }else{
                // no return statement
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                method.getLine(),
                                method.getColumn(),
                                "No return for a method that requires a return",
                                null
                        )
                );
            }
        }




        for (var param : params) {
            if (varargFound) {
                addReport(
                        Report.newError(
                                Stage.SEMANTIC,
                                method.getLine(),
                                method.getColumn(),
                                "A vararg type when used, must always be the type of the last parameter in a method declaration",
                                null
                        )
                );
            }

            varargFound = Boolean.parseBoolean(param.getChildren(Kind.TYPE).getFirst().get("isVararg"));
        }

        return null;
    }

    private Void visitMethodCall(JmmNode methodCall, SymbolTable table) {
        String callName = MethodUtils.getCallMethodName(methodCall, typeUtils);
        List<String> candidates = MethodUtils.getCandidateMethods(methodCall, table, typeUtils);

        System.out.println("AQUUIII");
        System.out.println(candidates);

        /*// gets the arguments of the method

        // HERE WE NEED TO CHECK WHAT IS THE METHOD THAT IS BEING CALLED:
        var methods = table.getMethods();

        var calledParams = methodCall.getChildren(Kind.EXPR); // Subtract the first, as the first children will be the object on which the method was called
        calledParams = calledParams.subList(1, calledParams.size());


        // this magic function checks if the method call corresponds to a method that has been saved in the table.
        var correspondingMethods = MethodUtils.getMethodByFunctionName(methods, methodCall.get("name"), calledParams, typeUtils);

        if(correspondingMethods != null){
            // great success: we found the correct method!
            return null;
        }*/

        if (candidates.isEmpty()) {
            if(!methodCall.getChild(0).getKind().equals(Kind.THIS_EXPR.toString()) ) { // to avoid errors
                // if we are using a method from a import, just trust the user.
                if (table.getImports().contains(methodCall.getChild(0).get("name"))) {
                    return null;
                }
            }

            // If the method isn't defined in the table, we need to check if the caller is an imported class or if the method is inherited
            Type methodType = typeUtils.getSyntaxExprType(methodCall);

            //Defined method
            if(!methodType.getName().equals("unknown")) {
                throw new RuntimeException("Method " + methodCall.get("name") + " is not defined in the table but has type " + methodType.getName());
            }

            var callerVar = methodCall.getChild(0);
            var callerVarType = typeUtils.getSyntaxExprType(callerVar);

            var methodClass = table.getClassName();
            var methodSuperClass = table.getSuper();

            //If the caller's type was imported
            if(table.getImports().contains(callerVarType.getName())){
                return null;
            }
            //ToDo Don't we need to check if callerVarType is the class type?
            if(methodSuperClass != null && table.getImports().contains(methodSuperClass)){
                return null;
            }

            // Create error report
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            methodCall.getLine(),
                            methodCall.getColumn(),
                            "Undefined method " + methodCall.get("name") + " in class " + methodClass,
                            null
                    )
            );

            return null;
        }

        Report aux_report = null;

        for (String candidate : candidates) {
            var methodParams = table.getParameters(candidate);

            int callArgsCount = methodCall.getChildren(Kind.EXPR).size() - 1; // Subtract 1, as the first children will be the object on which the method was called
            int methodArgsCount = methodParams.size();

            if (methodArgsCount == 0 && callArgsCount == 0) {
                return null;
            }

            // Checks if method was called with the right number of arguments.
            if (callArgsCount < methodArgsCount) {
                String message = String.format("Method %s is not defined for %s arguments", candidate, callArgsCount);
                aux_report = (
                        Report.newError(
                                Stage.SEMANTIC,
                                methodCall.getLine(),
                                methodCall.getColumn(),
                                message,
                                null
                        )
                );
                continue;
            }

            boolean varargParamFound = methodParams.getLast().getType().get("isVararg").equals("true");
            boolean variableLengthArg = false;
            String variableLengthArgType = null;

            for (int i = 0; i < methodArgsCount; i++) {
                var methodArg = methodParams.get(i);
                var methodArgType = methodArg.getType();

                var callArg = methodCall.getChildren(Kind.EXPR).get(i+1);
                var callArgType = typeUtils.getSyntaxExprType(callArg);

                if (!methodArgType.equals(callArgType)) {
                    // This condition is for checking if the evaluated arg could be a valid vararg
                    if (i == methodArgsCount - 1 && varargParamFound && !callArgType.isArray() && methodArgType.getName().equals(callArgType.getName())) {
                        variableLengthArg = true;
                        variableLengthArgType = callArgType.getName();
                    }
                    else {
                        String message = String.format("Argument of method %s in index %s mismatch types: %s and %s", candidate, i, methodArgType, callArgType);
                        aux_report = (
                                Report.newError(
                                        Stage.SEMANTIC,
                                        methodCall.getLine(),
                                        methodCall.getColumn(),
                                        message,
                                        null
                                )
                        );

                        continue;
                    }
                }
            }

            if (variableLengthArg && callArgsCount > methodArgsCount) {
                for (int i = methodArgsCount; i < callArgsCount; i++) {
                    var callArg = methodCall.getChildren(Kind.EXPR).get(i+1);
                    var callArgType = typeUtils.getSyntaxExprType(callArg);

                    if (!callArgType.getName().equals(variableLengthArgType) || callArgType.isArray()) {
                        String message = String.format("Invalid use of vararg argument in method %s on index %s, found type: %s", candidate, i, callArgType);
                        aux_report = (
                                Report.newError(
                                        Stage.SEMANTIC,
                                        methodCall.getLine(),
                                        methodCall.getColumn(),
                                        message,
                                        null
                                )
                        );

                        continue;
                    }
                }
            }
            else if (callArgsCount > methodArgsCount) {
                String message = String.format("Method %s is not defined for %s arguments", candidate, callArgsCount);
                aux_report = (
                        Report.newError(
                                Stage.SEMANTIC,
                                methodCall.getLine(),
                                methodCall.getColumn(),
                                message,
                                null
                        )
                );
            }

            return null;
        }

        if (candidates.size() == 1) {
            addReport(aux_report);
        }
        else {
            String message = String.format("Method %s is not defined", methodCall.get("name"));
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            methodCall.getLine(),
                            methodCall.getColumn(),
                            message,
                            null
                    )
            );
        }

        return null;

        /*// AFTER THIS, WE NEED TO CHECK THE IMPORTS!

        var methodParams = table.getParameters(methodCall.get("name"));

        // we are inside a class and we are not looking for THIS.Method(XXX)
        if(methodCall.getAncestor(Kind.CLASS_DECL).isPresent() && !methodCall.getChild(0).getKind().equals(Kind.THIS_EXPR.toString()) ) { // to avoid errors
            // if we are using a method from a import, just trust the user.
            if (table.getImports().contains(methodCall.getChild(0).get("name"))) {
                return null;
            }
        }


        if (methodParams == null) {
            // If the method isn't defined in the table, we need to check if the caller is an imported class or if the method is inherited
            Type methodType = typeUtils.getSyntaxExprType(methodCall);

            //Defined method
            if(!methodType.getName().equals("unknown")) {
                throw new RuntimeException("Method " + methodCall.get("name") + " is not defined in the table but has type " + methodType.getName());
            }

            var callerVar = methodCall.getChild(0);
            var callerVarType = typeUtils.getSyntaxExprType(callerVar);

            var methodClass = table.getClassName();
            var methodSuperClass = table.getSuper();

            //If the caller's type was imported
            if(table.getImports().contains(callerVarType.getName())){
                return null;
            }
            //ToDo Don't we need to check if callerVarType is the class type?
            if(methodSuperClass != null && table.getImports().contains(methodSuperClass)){
                return null;
            }

            // Create error report
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            methodCall.getLine(),
                            methodCall.getColumn(),
                            "Undefined method " + methodCall.get("name") + " in class " + methodClass,
                            null
                    )
            );

            return null;
        }

        int callArgsCount = methodCall.getChildren(Kind.EXPR).size() - 1; // Subtract 1, as the first children will be the object on which the method was called
        int methodArgsCount = methodParams.size();

        if (methodArgsCount == 0 && callArgsCount == 0) {return null;}

        // Checks if method was called with the right number of arguments.
        if (callArgsCount < methodArgsCount) {
            String message = String.format("Method %s is not defined for %s arguments", methodCall.get("name"), callArgsCount);
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            methodCall.getLine(),
                            methodCall.getColumn(),
                            message,
                            null
                    )
            );
            return null;
        }

        boolean varargParamFound = methodParams.getLast().getType().get("isVararg").equals("true");
        boolean variableLengthArg = false;
        String variableLengthArgType = null;

        for (int i = 0; i < methodArgsCount; i++) {
            var methodArg = methodParams.get(i);
            var methodArgType = methodArg.getType();

            var callArg = methodCall.getChildren(Kind.EXPR).get(i+1);
            var callArgType = typeUtils.getSyntaxExprType(callArg);

            if (!methodArgType.equals(callArgType)) {
                // This condition is for checking if the evaluated arg could be a valid vararg
                if (i == methodArgsCount - 1 && varargParamFound && !callArgType.isArray() && methodArgType.getName().equals(callArgType.getName())) {
                    variableLengthArg = true;
                    variableLengthArgType = callArgType.getName();
                }
                else {
                    String message = String.format("Argument of method %s in index %s mismatch types: %s and %s", methodCall.get("name"), i, methodArgType, callArgType);
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    methodCall.getLine(),
                                    methodCall.getColumn(),
                                    message,
                                    null
                            )
                    );

                    return null;
                }
            }
        }

        if (variableLengthArg && callArgsCount > methodArgsCount) {
            for (int i = methodArgsCount; i < callArgsCount; i++) {
                var callArg = methodCall.getChildren(Kind.EXPR).get(i+1);
                var callArgType = typeUtils.getSyntaxExprType(callArg);

                if (!callArgType.getName().equals(variableLengthArgType) || callArgType.isArray()) {
                    String message = String.format("Invalid use of vararg argument in method %s on index %s, found type: %s", methodCall.get("name"), i, callArgType);
                    addReport(
                            Report.newError(
                                    Stage.SEMANTIC,
                                    methodCall.getLine(),
                                    methodCall.getColumn(),
                                    message,
                                    null
                            )
                    );

                    return null;
                }
            }
        }
        else if (callArgsCount > methodArgsCount) {
            String message = String.format("Method %s is not defined for %s arguments", methodCall.get("name"), callArgsCount);
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            methodCall.getLine(),
                            methodCall.getColumn(),
                            message,
                            null
                    )
            );
        }

        return null;*/
    }

    private Void visitLengthExpr(JmmNode thisExpr, SymbolTable table) {
        var methodName = thisExpr.get("name");
        if(!methodName.equals("length")){
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            thisExpr.getLine(),
                            thisExpr.getColumn(),
                            String.format("Expected method length, but got a method named %s", methodName),
                            null
                    )
            );
        }

        return null;
    }
}
