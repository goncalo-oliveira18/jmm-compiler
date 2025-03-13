package pt.up.fe.comp2025.ast;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.symboltable.JmmSymbolTable;

import java.util.Objects;
import java.util.Optional;

/**
 * Utility methods regarding types.
 */
public class TypeUtils {
    private SymbolTable table;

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

        // TODO: CHECK IF ALL IN GRAMMAR IS HERE (FILIPE)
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
            case Kind.INT_TYPE -> getNewIntExprType(expr);
            case Kind.ID -> getNewIdType(expr);
            case Kind.BOOL_TYPE -> newBooleanType();
            case Kind.VOID_TYPE -> newVoidType();
            case Kind.Paren_Expr -> getSyntaxExprType(expr.getChild(0));
            default -> throw new RuntimeException("Unsupported expression: " + expr);
        };

        expr.putObject("type", exprType);

        return exprType;
    }

    private Type getNewIntExprType(JmmNode expr) {
        Type type = new Type(expr.get("name"), expr.get("isArray").equals("true"));
        type.put("isVararg", expr.get("isVararg"));
        return type;
    }

    private Type getNewIdType(JmmNode expr) {
        Type type = new Type(expr.get("name"), expr.get("isArray").equals("true"));
        type.put("isVararg", "false");
        return type;
    }


    private Type getArrayAccessExprType(JmmNode expr) {
        return new Type(getSyntaxExprType(expr.getChild(0)).getName(), false);   // dá uma volta grande para retornar resultado, mas parece funcionar de forma mais escalável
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
    public Type getVarRefType(JmmNode varRef) {
        System.out.println("VAR REF: " + varRef);
        if(varRef.hasAttribute("type")) {
            return varRef.getObject("type", Type.class);
        }
        if((Kind.VAR_REF_EXPR).check(varRef)){
            var varRefName = varRef.get("name");
            Optional<JmmNode> currentMethodNode = varRef.getAncestor(Kind.METHOD_DECL);
            if (currentMethodNode.isPresent()) {
                String currentMethod = currentMethodNode.get().get("name");
                var fields = table.getFields();
                var parameters = table.getParameters(currentMethod);
                var locals = table.getLocalVariables(currentMethod);
                var imports = table.getImports();
                //Var is a field
                for(Symbol field : fields){
                    if(field.getName().equals(varRefName)){
                        var varType = field.getType();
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

                for(Symbol local : locals){
                    if(local.getName().equals(varRefName)){
                        var varType = local.getType();
                        varRef.putObject("type", varType);
                        return varType;
                    }
                }

                // This code is useful, if we get that the type of the var is of the imported class..
                for(String imported : imports){
                    if(imported.equals(varRefName)){
                        return newUnknownType(); // For ease, we return a void type...??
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


        // O QUE ESTÁ AQUI ACHO QUE FAZ O QUE QYERES

        Type type = getSyntaxExprType(methodCall.getChild(0));
        boolean isImported = table.getImports().contains(type.getName());
        if (isImported || type.getName().equals("unknown")) {
            return new Type("unknown", false);
        }
        System.out.println(table.getImports().contains(type.getName()));




        // TODO: PLEASE REVIEW THIS IF! (Gonçalos)

        // TODO: The error of Incompatible Return, ... is based on this if!

        // THe comparison MUST NOT BE BASED ON THE NAMES! It must be based on the Types!

        // need to check if its not a this. if so, follow to next if and act normally
        // this.XXX() shall not enter here. but M.foo(THIS) must enter here!
        /*if(methodCall.getAncestor(Kind.CLASS_DECL).isPresent() && !methodCall.getChild(0).getKind().equals(Kind.THIS_EXPR.toString())) { // to avoid errors
            // if the class that is being used is not the same class we are in, just return the unknown type.
            if(!getSyntaxExprType(methodCall.getAncestor(Kind.CLASS_DECL).get()).get("name").equals(methodCall.getChild(0).get("name"))){
                return newUnknownType();
            }
        }*/

        if((Kind.METHOD_CALL).check(methodCall)) {
            if(table.getReturnType(methodCall.get("name")) != null) {
                return table.getReturnType(methodCall.get("name"));
            }
            if (methodCall.get("name").equals("length")) {
                return new Type("int", false);
            }
            return newUnknownType();
        }
        throw new RuntimeException( methodCall + " isn't a valid array expression");
    }

    public boolean isTypeMatch(Type type1, Type type2) {
        if(type1.equals(type2)){
            return true;
        }
        System.out.println("Type1Name: " + type1.getName() + " Type2Name: " + type2.getName() + " ClassName " + table.getClassName() + " Super " + table.getSuper());
        if(type1.getName().equals(table.getSuper()) && type2.getName().equals(table.getClassName())) {
            return true;
        }
        return table.getImports().contains(type1.getName()) && table.getImports().contains(type2.getName());
    }

}
