package pt.up.fe.comp2025.symboltable;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2025.ast.Kind;
import pt.up.fe.comp2025.ast.TypeUtils;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.*;

import static pt.up.fe.comp2025.ast.Kind.*;
import static pt.up.fe.comp2025.ast.TypeUtils.getSyntaxExprType;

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
        var imports = buildImports(root.getChildren("ImportDeclaration"));
        var superClass = classDecl.hasAttribute("ext") ? classDecl.get("ext") : "";
        var fields = buildFields(classDecl);
        var methods = buildMethods(classDecl);
        var returnTypes = buildReturnTypes(classDecl);
        var params = buildParams(classDecl);
        var locals = buildLocals(classDecl);

        return new JmmSymbolTable(className, imports, superClass, fields, methods, returnTypes, params, locals);
    }


    private Map<String, Type> buildReturnTypes(JmmNode classDecl) {
        Map<String, Type> map = new HashMap<>();
        System.out.println("METHOD DECL GET CHILDRREN");
        System.out.println(classDecl.getChildren(METHOD_DECL));
        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            var returnType = getExprType(method);
            map.put(name, returnType);
        }

        return map;
    }


    private Map<String, List<Symbol>> buildParams(JmmNode classDecl) {
        Map<String, List<Symbol>> map = new HashMap<>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            var params = method.getChildren(PARAM).stream()
                    .map(param -> new Symbol(getExprType(param), param.get("name")))
                    .toList();

            map.put(name, params);
        }

        return map;
    }

    private Map<String, List<Symbol>> buildLocals(JmmNode classDecl) {

        var map = new HashMap<String, List<Symbol>>();

        for (var method : classDecl.getChildren(METHOD_DECL)) {
            var name = method.get("name");
            var locals = method.getChildren(VAR_DECL).stream()
                    .map(varDecl -> new Symbol(getExprType(varDecl), varDecl.get("name")))
                    .toList();
            map.put(name, locals);
        }
        System.out.println("LOCAL VARIABLES " + map);
        return map;
    }

    private List<String> buildMethods(JmmNode classDecl) {

        var methods = classDecl.getChildren(METHOD_DECL).stream()
                .map(method -> method.get("name"))
                .toList();
        /*
         + "(" + method.getChildren(PARAM).stream().map(args -> args.getChildren(TYPE).getFirst().get("name") +  args.getChildren(TYPE).getFirst().get("isArray").equals("true")).toString()

        var params = method.getChildren(PARAM); // here, we get all the params
        List<Type> paramsName = new ArrayList<Type>();
        for (var param : params) {
            Type x = new Type(param.getChildren(TYPE).getFirst().get("name"), param.getChildren(TYPE).getFirst().get("isArray").equals("true"));
            paramsName.add(x);
        }
        System.out.println(paramsName.toString());
        name += "(" + paramsName.toString() + ")";*/

        return methods;
    }

    private List<String> buildImports(List<JmmNode> importDecls) {

        return importDecls.stream()
                .map(importDecl -> importDecl.get("name"))
                .toList();
    }

    private List<Symbol> buildFields(JmmNode classDecl) {
        var fields = classDecl.getChildren(VAR_DECL);
        return fields.stream().map(varDecl -> new Symbol(getExprType(varDecl), varDecl.get("name"))).toList();
    }

    private Type getExprType(JmmNode expr) {
        var typeNode = expr.getChild(0);
        return typeUtils.getSyntaxExprType(typeNode);
    }
}
