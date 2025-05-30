package pt.up.fe.comp2025.analysis.passes;

import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.analysis.AnalysisVisitor;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.utils.MethodUtils;

import java.util.List;

public class MethodCall extends AnalysisVisitor {
    public MethodCall(SymbolTable symbolTable) {
        super(symbolTable);
    }

    @Override
    public void buildVisitor() {
        addVisit(Kind.METHOD_CALL, this::visitMethodCall);
    }

    private Void visitMethodCall(JmmNode methodCall, SymbolTable table) {
        if (methodCall.hasAttribute("realMethodName")) {
            return null;
        }

        var caller = methodCall.getChild(0);
        Type callerType = typeUtils.getSyntaxExprType(caller);

        // Caller cannot be a primitive type
        if (!(callerType.getName().equals(table.getClassName()) || (callerType.getName().equals(table.getSuper()) || (table.getImports().contains(callerType.getName())) || callerType.getName().equals("unknown") ))) {
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            methodCall.getLine(),
                            methodCall.getColumn(),
                            "Cannot call methods in primitive types",
                            null
                    )
            );
        }

        var paramsThatAreMethods = methodCall.getChildren(Kind.METHOD_CALL);
        for (JmmNode param : paramsThatAreMethods) {
            visitMethodCall(param, table);
        }

        List<String> candidates = MethodUtils.getCandidateMethods(methodCall, table, typeUtils);

        if (candidates.isEmpty()) {
            // these tests cannot work on 'this'
            if(!caller.getKind().equals(Kind.THIS_EXPR.toString()) ) { // to avoid errors
                // if we are using a method from an import or from the super class, just trust the user.
                if (table.getImports().contains(callerType.getName()) || table.getSuper().equals(callerType.getName())) {
                    return null;
                }

                // if we are using a static method from an import or from the super class, just trust the user
                if (table.getImports().contains(caller.get("name")) || table.getSuper().equals(caller.get("name"))) {
                    return null;
                }
            }

            // if it is an object from this class and extends another, just trust the user
            if (callerType.getName().equals(table.getClassName()) && !table.getSuper().isEmpty() && !table.getSuper().equals("java.lang.Object")) {
                return null;
            }

            // Create error report
            addReport(
                    Report.newError(
                            Stage.SEMANTIC,
                            methodCall.getLine(),
                            methodCall.getColumn(),
                            "Undefined method " + methodCall.get("name") + " with a signature compatible with" + MethodUtils.getCallMethodName(methodCall, typeUtils),
                            null
                    )
            );

            return null;
        }

        Report aux_report = null;
        boolean ambiguous = false;
        String potentialVarargCandidate = null;

        for (String candidate : candidates) {
            var methodParams = table.getParameters(candidate);

            int callArgsCount = methodCall.getChildren(Kind.EXPR).size() - 1; // Subtract 1, as the first children will be the object on which the method was called
            int methodArgsCount = methodParams.size();

            if (methodArgsCount == 0 && callArgsCount == 0) {
                methodCall.put("realMethodName", candidate);
                return null;
            }

            boolean varargParamFound = methodParams.getLast().getType().get("isVararg").equals("true");

            // Checks if method was called with the right number of arguments.
            if (callArgsCount != methodArgsCount && !varargParamFound) {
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

            boolean foundError = false;

            int nonVarargArgsCount = !varargParamFound ? methodArgsCount : (methodArgsCount - 1);

            for (int i = 0; i < nonVarargArgsCount; i++) {
                var methodArg = methodParams.get(i);
                var methodArgType = methodArg.getType();

                var callArg = methodCall.getChildren(Kind.EXPR).get(i+1);
                var callArgType = typeUtils.getSyntaxExprType(callArg);

                if (!methodArgType.equals(callArgType)) {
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

                    foundError = true;
                    break;
                }
            }

            if (foundError) continue;

            // if this is true here, it means that we found an exact match without varargs
            // it means that we found the right candidate
            if (!varargParamFound) {
                methodCall.put("realMethodName", candidate);

                return null;
            }
            else {
                var varargType = methodParams.getLast().getType();

                // Here we need to test if the types match (call argument can be an array or not)
                if (callArgsCount == methodArgsCount) {
                    var callArg = methodCall.getChildren(Kind.EXPR).get(callArgsCount);
                    var callArgType = typeUtils.getSyntaxExprType(callArg);

                    // if this is true here, it means that we found an exact match with varargs
                    // it means that we found the right candidate
                    if (callArgType.equals(varargType)) {
                        methodCall.put("realMethodName", candidate);

                        return null;
                    }

                    if (!callArgType.getName().equals(varargType.getName())) {
                        String message = String.format("Invalid use of vararg argument in method %s on index %s, found type: %s", candidate, callArgsCount-1, callArgType);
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
                // Here we need to test if all types match and call argument can never be an array
                else {
                    for (int i = methodArgsCount; i < callArgsCount + 1; i++) {
                        var callArg = methodCall.getChildren(Kind.EXPR).get(i);
                        var callArgType = typeUtils.getSyntaxExprType(callArg);

                        if (!callArgType.getName().equals(varargType.getName()) || callArgType.isArray()) {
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

                            foundError = true;
                            break;
                        }
                    }
                }
            }

            if (foundError) continue;

            // If we reach this zone, it means that we found a potential not exact match with vararg
            // If this is not the first one, we need to signal that if no exact match is found, we need to throw an error due to call ambiguity
            if (potentialVarargCandidate == null) {
                potentialVarargCandidate = candidate;
            }
            else {
                ambiguous = true;
            }
        }

        if (potentialVarargCandidate != null && !ambiguous) {
            methodCall.put("realMethodName", potentialVarargCandidate);

            return null;
        }

        if (ambiguous) {
            String message = String.format("Call to method %s is ambiguous", methodCall.get("name"));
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
    }
}
