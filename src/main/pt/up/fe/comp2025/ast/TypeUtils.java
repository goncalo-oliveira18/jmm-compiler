package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;
import pt.up.fe.comp2025.utils.MethodUtils;

import java.util.Objects;
import java.util.Optional;

import static pt.up.fe.comp2025.ast.Kind.METHOD_DECL;
import static pt.up.fe.comp2025.ast.Kind.THIS_EXPR;

/**
 * Utility methods regarding types.
 */
public class TypeUtils {
    private final SymbolTable table;

    public TypeUtils(SymbolTable newTable) {
        table = newTable;
    }

    public static Type newIntType() {
        return new Type("int", false);
    }
    public static Type newBooleanType() {
        return new Type("boolean", false);
    }

    public static Type newUnknownType() { return new Type("unknown", false); }

    public static Type newVoidType() {return new Type("void", false);}

    public static Type convertType(JmmNode typeNode) {
        Type newType = new Type( typeNode.get("name"), typeNode.get("isArray").equals("true"));
        newType.put("isVararg", typeNode.get("isVararg"));
        newType.put("isInit", "false");
        typeNode.putObject("type", newType);
        return newType;
    }


    /**
     * Gets the {@link Type} of an arbitrary expression.
     *
     * @param expr
     * @return
     */
    public Type getSyntaxExprType(JmmNode expr) {
        if (expr.hasAttribute("type")) {
            return expr.getObject("type", Type.class);
        }


        Type exprType = switch (Kind.fromString(expr.getKind())) {
            case Kind.VAR_DECL -> getVarDeclType(expr);
            case Kind.VAR_REF_EXPR -> getVarRefType(expr);
            case Kind.INTEGER_LITERAL -> getIntegerLiteralType(expr);
            case Kind.BOOLEAN_LITERAL -> getBooleanLiteralType(expr);
            case Kind.NEW_OBJECT_EXPR -> getNewObjectExprType(expr);
            case Kind.THIS_EXPR ->  getThisExprType(expr);
            case Kind.BINARY_EXPR -> getBinaryExprType(expr);
            case Kind.NEW_INT_ARRAY_EXPR -> getNewIntArrayExprType(expr);
            case Kind.ARRAY_EXPR -> getArrayExprType(expr);
            case Kind.METHOD_CALL -> getMethodCallType(expr);
            case Kind.ARRAY_ACCESS_EXPR -> getArrayAccessExprType(expr);
            case Kind.PAREN_EXPR -> getParenthesisExprType(expr);
            case Kind.INT_TYPE -> getNewIntExprType(expr);
            case Kind.ID -> getNewIdType(expr);
            case Kind.BOOL_TYPE, Kind.NOT_EXPR -> newBooleanType();
            case Kind.VOID_TYPE -> newVoidType();
            case Kind.LENGTH_EXPR -> newIntType();
            default -> throw new RuntimeException("Unsupported expression: " + expr);
        };

        expr.putObject("type", exprType);

        return exprType;
    }

    private Type getNewIntExprType(JmmNode expr) {
        return convertType(expr);
    }

    private Type getNewIdType(JmmNode expr) {
        Type type = new Type(expr.get("name"), expr.get("isArray").equals("true"));
        type.put("isVararg", "false");
        return type;
    }


    private Type getArrayAccessExprType(JmmNode expr) {
        return new Type(getSyntaxExprType(expr.getChild(0)).getName(), false);
    }


    public Type getNewIntArrayExprType(JmmNode expr) {
        if((Kind.NEW_INT_ARRAY_EXPR).check(expr)){
            return new Type("int", true);
        }
        throw new RuntimeException(expr + " isn't a valid new int array expression");
    }

    public Type getBinaryExprType(JmmNode expr){
        if(Kind.BINARY_EXPR.check(expr)) {
            String op = expr.get("op");
            if (Objects.equals(op, "+") || Objects.equals(op, "-") || Objects.equals(op, "*") || Objects.equals(op, "/")) {
                return newIntType();
            } else if (Objects.equals(op, "<") || Objects.equals(op, ">") || Objects.equals(op, "<=") || Objects.equals(op, ">=") || Objects.equals(op, "&&")) {
                return newBooleanType();
            }
        }
        throw new RuntimeException(expr + " isn't a valid binary expression");

    }

    public Type getThisExprType(JmmNode expr) {
        if((Kind.THIS_EXPR).check(expr)) {
            return new Type(table.getClassName(), false);
        }
        throw new RuntimeException(expr + " isn't a valid this expression");
    }
    public Type getNewObjectExprType(JmmNode expr) {
        if((Kind.NEW_OBJECT_EXPR.check(expr))){
            return new Type(expr.get("name"), false);
        }
        throw new RuntimeException(expr + " isn't a valid new object expression");
    }
    public Type getBooleanLiteralType(JmmNode expr) {
        if((Kind.BOOLEAN_LITERAL).check(expr)) {
            return new Type("boolean", false);
        }
        throw new RuntimeException(expr + " isn't a valid boolean literal");
    }
    public Type getIntegerLiteralType(JmmNode expr) {
        if((Kind.INTEGER_LITERAL).check(expr)) {
            return new Type("int", false);
        }
        throw new RuntimeException(expr + " isn't a valid integer literal");
    }
    public Type getVarDeclType(JmmNode varDecl) {
        if((Kind.VAR_DECL).check(varDecl)) {
            var typeNode = varDecl.getChild(0);
            return new Type(typeNode.get("name"), typeNode.get("isArray").equals("true"));
        }
        throw new RuntimeException( varDecl + " isn't a valid variable declaration");
    }
    public Type getParenthesisExprType(JmmNode expr) {
        if((Kind.PAREN_EXPR).check(expr)) {
            return getSyntaxExprType(expr.getChild(0));
        }
        throw new RuntimeException(expr + " isn't a valid parenthesis expression");
    }
    public Type getVarRefType(JmmNode varRef) {
        if(varRef.hasAttribute("type")) {
            return varRef.getObject("type", Type.class);
        }
        if((Kind.VAR_REF_EXPR).check(varRef) || (Kind.ARRAY_ELEMENT_STMT).check(varRef)) {
            var varRefName = varRef.get("name");
            Optional<JmmNode> currentMethodNode = varRef.getAncestor(Kind.METHOD_DECL);
            if (currentMethodNode.isPresent()) {
                String currentMethod = MethodUtils.getMethodName(currentMethodNode.get());
                var fields = table.getFields();
                var parameters = table.getParameters(currentMethod);
                var locals = table.getLocalVariables(currentMethod);
                var imports = table.getImports();

                //Var is a local
                for(Symbol local : locals){
                    if(local.getName().equals(varRefName)){
                        var varType = local.getType();
                        varRef.putObject("type", varType);
                        return varType;
                    }
                }
                // Var is a parameter
                for(Symbol param : parameters){
                    if(param.getName().equals(varRefName)){
                        var varType = param.getType();
                        varRef.putObject("type", varType);
                        return varType;
                    }
                }
                //Var is a field
                for(Symbol field : fields){
                    if(field.getName().equals(varRefName)){
                        var varType = field.getType();
                        varRef.putObject("type", varType);
                        return varType;
                    }
                }
                // This code is useful, if we get that the type of the var is of the imported class..
                for(String imported : imports){
                    if(imported.equals(varRefName)){
                        return newUnknownType(); // For ease, we return a unknown type...
                    }
                }
            }
        }
        throw new RuntimeException( varRef + " isn't a valid variable reference");
    }

    public Type getArrayExprType(JmmNode arrayExpr) {
        if((Kind.ARRAY_EXPR).check(arrayExpr)) {
            if (arrayExpr.getChildren().isEmpty()) return new Type("empty", true);

            Type firstType = getSyntaxExprType(arrayExpr.getChildren().getFirst());

            return new Type(firstType.getName(), true);
        }
        throw new RuntimeException( arrayExpr + " isn't a valid array expression");
    }

    public Type getMethodCallType(JmmNode methodCall) {
        var caller = methodCall.getChild(0);
        Type callerType = caller.getObject("type", Type.class);
        if (table.getImports().contains(callerType.getName())) {
            return newUnknownType();
        }
        String currentMethod = methodCall.getAncestor(METHOD_DECL).get().get("completeName");
        String callerName = caller.getKind().equals(THIS_EXPR.toString()) ? "this" : caller.get("name");
        if (staticMethodCall(callerName, currentMethod)) {
            return newUnknownType();
        }

        if (methodCall.hasAttribute("realMethodName")) {
            return table.getReturnType(methodCall.get("realMethodName"));
        }
        else if (methodCall.get("name").equals("length")) {
            return new Type("int", false);
        }
        else {
            Type type = getSyntaxExprType(methodCall.getChild(0));
            boolean isImported = table.getImports().contains(type.getName());
            boolean hasSuperClass = type.getName().equals(table.getClassName()) && !isSuperDefault();

            if (isImported || hasSuperClass || type.equals(newUnknownType())) {
                return newUnknownType();
            }
        }

        throw new RuntimeException( methodCall + " isn't a valid method call");
    }

    public boolean isTypeMatch(Type type1, Type type2) {
        // It is a match if:
        // 1. The types are the same
        if(type1.equals(type2)){
            return true;
        }
        // 2. The type2 is a subclass of type1
        if(type1.getName().equals(table.getSuper()) && type2.getName().equals(table.getClassName())) {
            return true;
        }
        // 3. Both types are imported
        if(table.getImports().contains(type1.getName()) && (table.getImports().contains(type2.getName()))){
            return true;
        }
        // 4. The type1 is this class and extends another. Type2 is imported and is not the super class
        if(type1.getName().equals(table.getClassName()) && !(isSuperDefault()) && (table.getImports().contains(type2.getName()) && !(table.getSuper().equals(type2.getName())))) {
            return true;
        }
        // 5. The type1 is imported and type2 is the class type (which must extend an imported class)
        return table.getImports().contains(type1.getName()) && (type2.getName().equals(type2.getName())) && !isSuperDefault();
    }

    public boolean isSuperDefault() {
        return table.getSuper().equals("java.lang.Object");
    }

    public boolean staticMethodCall(String callerName, String currentMethod) {
        return table.getImports().contains(callerName) && table.getLocalVariables(currentMethod).stream().noneMatch(localVar -> localVar.getName().equals(callerName)) && table.getFields().stream().noneMatch(field -> field.getName().equals(callerName)) && table.getParameters(currentMethod).stream().noneMatch(params -> params.getName().equals(callerName));  // imported static or not
    }
}
