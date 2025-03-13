package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;


public class Method extends AnalysisVisitor {
    public Method(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_DECL, this::visitMethod);
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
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
        // gets the arguments of the method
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

        //boolean varargParamFound = methodParams.getLast().getType().get("isVararg").equals("true");

        // The last argument of the method is not a vararg, and there are too many arguments sent
        // This check is done after, as the code crashes when not valid, but this is a more concise check that returns a report of the error.
        if (!Boolean.parseBoolean(getMethod(methodCall).getChildren(Kind.PARAM).getLast().getChildren(Kind.TYPE).getFirst().get("isVararg")) && callArgsCount > methodArgsCount) {
            // Erro -> demasiados argumentos passados.
            String message = String.format("Method %s is not defined for %s arguments. Max number is %s. The last argument is not a vararg.", methodCall.get("name"), callArgsCount, methodArgsCount);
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

        // TODO: Check this varargParamFound variable... looks sus 
        // varargParamFound is true if the last argument is a vararg
        boolean varargParamFound = Boolean.parseBoolean(getMethod(methodCall).getChildren(Kind.PARAM).getLast().getChildren(Kind.TYPE).getFirst().get("isVararg"));

        boolean variableLengthArg = false;
        String variableLengthArgType = null;

        // This checks if the type of the arguments match the method declaration
        for (int i = 0; i < methodArgsCount; i++) {
            var methodArg = methodParams.get(i);
            var methodArgType = methodArg.getType();

            var callArg = methodCall.getChildren(Kind.EXPR).get(i+1);
            var callArgType = typeUtils.getSyntaxExprType(callArg);

<<<<<<< src/main/pt/up/fe/comp2025/analysis/passes/Method.java
            if (!methodArgType.equals(callArgType)) {
=======
            // TODO: Improve the if(i == methodArgsCount ....) the isArray() looks unnecessary and may cause errors
            if (methodArgType != callArgType) {
>>>>>>> src/main/pt/up/fe/comp2025/analysis/passes/Method.java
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

        // Checks that if there  is a vararg, if the arguments afterwards are all of the same type of the vararg type (and not an array!)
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
            // There are too few arguments for the method called.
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

        return null;
    }
}
