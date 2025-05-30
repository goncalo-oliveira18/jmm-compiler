package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.comp2025.utils.MethodUtils;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.*;

import static pt.up.fe.comp2025.ast.Kind.*;

public class JmmSymbolTableBuilder {

    // In case we want to already check for some semantic errors during symbol table building.
    private List<Report> reports;
    private final TypeUtils typeUtils = new TypeUtils(null);

    public List<Report> getReports() {
        return reports;
    }

    private static Report newError(JmmNode node, String message) {
        return Report.newError(
                Stage.SEMANTIC,
                node.getLine(),
                node.getColumn(),
                message,
                null);
    }

    public JmmSymbolTable build(JmmNode root) {

        reports = new ArrayList<>();
        SpecsCheck.checkArgument(Kind.PROGRAM.check(root), () -> "Expected a valid program.");
        var classDecl = root.getChildren("ClassDeclaration").getFirst();

        String className = classDecl.get("name");
        var superClass = buildSuperClass(classDecl);
        var imports = buildImports(root.getChildren("ImportDeclaration"), classDecl);
        var fields = buildFields(classDecl);
        var methods = buildMethods(classDecl);
        var returnTypes = buildReturnTypes(classDecl);
        var params = buildParams(classDecl);
        var locals = buildLocals(classDecl);

        return new JmmSymbolTable(className, imports, superClass, fields, methods, returnTypes, params, locals);
    }


    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = MethodUtils.getMethodName(method);
            var returnType = getExprType(method);

            if (returnType.get("isVararg").equals("true")) {
                reports.add(newError(classDecl, "Return types cannot be vararg"));
            }

            map.put(name, returnType);
        }

        return map;
    }

    private String buildSuperClass(JmmNode classDecl) {
        return classDecl.hasAttribute("ext") ? classDecl.get("ext") : "java.lang.Object";
    }


    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = MethodUtils.getMethodName(method);
            var params = method.getChildren(PARAM);

            int i = 0;
            for (var param : params) {
                for (int j = i + 1; j < params.size(); j++) {
                    if (params.get(j).get("name").equals(param.get("name"))) {
                        reports.add(newError(params.get(j), "Param " + param.get("name") + " is duplicated in method " + name));
                    }
                }
                i++;
            }

            var params_symbols = params.stream()
                    .map(varDecl -> new Symbol(getExprType(varDecl), varDecl.get("name")))
                    .toList();

            map.put(name, params_symbols);
        }

        return map;
    }

    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {

        var map = new HashMap<String, List<Symbol>>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            List<Symbol> localSymbols = new ArrayList<>();

            var name = MethodUtils.getMethodName(method);
            var locals = method.getChildren(VAR_DECL);
            var param_names = method.getChildren(PARAM).stream().map(varDecl -> varDecl.get("name")).toList();

            int i = 0;
            for (var local : locals) {
                for (int j = i + 1; j < locals.size(); j++) {
                    if (locals.get(j).get("name").equals(local.get("name"))) {
                        reports.add(newError(locals.get(j), "Local Variable " + local.get("name") + " is already declared in method " + name));
                    }
                }

                if (param_names.contains(local.get("name"))) {
                    reports.add(newError(local, "Local Variable " + local.get("name") + " is already declared as param in method " + name));
                }

                Type localType = getExprType(local);
                if (localType.get("isVararg").equals("true")) {
                    reports.add(newError(local, "Locals cannot be vararg."));
                }
                localSymbols.add(new Symbol(localType, local.get("name")));

                i++;
            }

            map.put(name, localSymbols);
        }
        return map;
    }


    private List<String> buildMethods(JmmNode classDecl) {
        var methods = classDecl.getChildren(METHOD_DECL);

        List<String> methodNames = new ArrayList<>();
        for (JmmNode method : methods) {
            String methodName = MethodUtils.getMethodName(method);
            if(methodNames.contains(methodName)){
                reports.add(newError(method, "Method " + methodName + " already exists. Incorrectly overloaded."));
            }
            methodNames.add(MethodUtils.getMethodName(method));
        }
        // here, we also need to check if there is some method that is incorrectly overloaded
        // like a method with 4 args and other with 3, where the last is a vararg


        return methods.stream()
                .map(method -> MethodUtils.getMethodName(method))
                .toList();
    }

    private List<String> buildImports(List<JmmNode> importDecls, JmmNode classDecl) {
        Map<String, String> imports = new HashMap<>();
        for (var importDecl : importDecls) {
            var path = importDecl.get("path");
            String importName = importDecl.get("name");

            String fullImport = path + (path.isEmpty() ? "" : ".") + importName;

            if (imports.containsKey(importName) && !imports.get(importName).equals(fullImport)) {
                reports.add(newError(importDecl, "Ambiguous import: " + fullImport + " conflicts with " + imports.get(importName)));
            } else {
                imports.put(importName, fullImport);
            }
        }
        var superClass = buildSuperClass(classDecl);
        if(!superClass.isEmpty() && !superClass.equals("java.lang.Object")){
            if(!imports.containsKey(superClass)){
                reports.add(newError(classDecl, "Superclass " + superClass + " not found in imports."));
                System.out.println(reports);
            }
        }
        return new ArrayList<>(imports.keySet());
    }

    private List<Symbol> buildFields(JmmNode classDecl) {
        var fields = classDecl.getChildren(VAR_DECL);
        List<Symbol> fieldSymbols = new ArrayList<>();

        int i = 0;
        for (var field : fields) {
            for (int j = i + 1; j < fields.size(); j++) {
                if (fields.get(j).get("name").equals(field.get("name"))) {
                    reports.add(newError(fields.get(j), "Field " + field.get("name") + " is already declared."));
                }
            }
            Type fieldType = getExprType(field);
            if (fieldType.get("isVararg").equals("true")) {
                reports.add(newError(field, "Fields cannot be vararg."));
            }
            fieldSymbols.add(new Symbol(fieldType, field.get("name")));

            i++;
        }

        return fieldSymbols;
    }

    private Type getExprType(JmmNode expr) {
        var typeNode = expr.getChild(0);
        return TypeUtils.convertType(typeNode);
    }
}
