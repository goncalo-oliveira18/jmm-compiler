package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.ArrayType;
import org.specs.comp.ollir.type.Type;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

import static org.specs.comp.ollir.OperationType.*;

/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final OllirResult ollirResult;

    List<Report> reports;

    String code;
    int label_integer = 0;
    int stack_pointer;
    int max_stack_pointer;

    Method currentMethod;

    private final JasminUtils types;

    private final FunctionClassMap<TreeNode, String> generators;

    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;

        reports = new ArrayList<>();
        code = null;
        currentMethod = null;

        types = new JasminUtils(ollirResult);

        this.generators = new FunctionClassMap<>();
        generators.put(ClassUnit.class, this::generateClassUnit);
        generators.put(Method.class, this::generateMethod);
        generators.put(AssignInstruction.class, this::generateAssign);
        generators.put(SingleOpInstruction.class, this::generateSingleOp);
        generators.put(LiteralElement.class, this::generateLiteral);
        generators.put(Operand.class, this::generateOperand);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(ReturnInstruction.class, this::generateReturn);
        generators.put(NewInstruction.class, this::generateNew);
        generators.put(InvokeSpecialInstruction.class, this::generateInvokeSpecial);
        generators.put(InvokeStaticInstruction.class, this::generateInvokeStatic);
        generators.put(InvokeVirtualInstruction.class, this::generateInvokeVirtual);
        generators.put(OpCondInstruction.class, this::generateOpCondIst);
        generators.put(SingleOpCondInstruction.class, this::generateSingleOpCondIns);
        //generators.put(CondBranchInstruction.class, this::generateCondIst); // TODO: maybe replace with CondBranchInstruction..
        generators.put(GotoInstruction.class, this::generateGoTo);
        generators.put(UnaryOpInstruction.class, this::generateUnaryOpInst);
        generators.put(ArrayLengthInstruction.class, this::generateArrayLength);
        generators.put(GetFieldInstruction.class, this::generateGetField);
        generators.put(PutFieldInstruction.class, this::generatePutField);

    }

    private String generateSingleOpCondIns(SingleOpCondInstruction singleOpCondInstruction) {
        StringBuilder code = new StringBuilder();
        code.append(apply(singleOpCondInstruction.getOperands().getFirst()));
        code.append("ifne ").append(singleOpCondInstruction.getLabel()).append(NL);
        types.popStackLimit(1);
        return code.toString();
    }


    private String generateOpCondIst(OpCondInstruction opCondInstruction) {
        StringBuilder code = new StringBuilder();

        // TODO: TO OPTIMIZE, here, the operands must be checked if they are equal to zero!
        short found_zero_position = -1;

        // this visits the operands
        if(opCondInstruction.getOperands().getFirst().isLiteral() && opCondInstruction.getOperands().getFirst().toString().contains("0.INT32")) {
             found_zero_position = 0;
        }else {
            code.append(apply(opCondInstruction.getOperands().getFirst()));
        }
        // !.bool 1.bool also enter in this method therefore  we have this check!
         if(opCondInstruction.getOperands().size() > 1) {
             if(opCondInstruction.getOperands().get(1).isLiteral() && opCondInstruction.getOperands().get(1).toString().contains("0.INT32")) {
                 found_zero_position = 1;
             } else {
                 code.append(apply(opCondInstruction.getOperands().get(1)));
             }
         }
         if(found_zero_position != -1){
             // there is only one element in the stack!
             // we can check the position and if is lth or gth. To remember: we are comparing with 0!
             types.popStackLimit(1);
             if((opCondInstruction.toString().contains("GTH") && found_zero_position == 0) ||(opCondInstruction.toString().contains("LTH") && found_zero_position == 1)) {
                 // sth like: 0 > x ou x < 0
                 code.append("iflt ");
             }else if((opCondInstruction.toString().contains("GTE") && found_zero_position == 0) || (opCondInstruction.toString().contains("LTE") && found_zero_position == 1)) {
                 code.append("ifgt ");
             }else if(opCondInstruction.toString().contains("EG")){
                 code.append("ifeq ");
             }else if(opCondInstruction.toString().contains("NE")){
                 code.append("ifne ");
             }else{
                 code.append("ifeq"); // this is garbage code to avoid crash of the program - no guarantees that this is the one that should be here.
                 System.out.println("SOMETHING VERY WRONG on generateOpCondInstruction -> the comparison with 0 is not known");
             }

         }else {
             // here we are definitely dealing with 2 operands!  which are both in stack!
             types.popStackLimit(2);
             if (opCondInstruction.toString().contains("LTH")) {
                 // less than equal
                 code.append("if_icmplt ");
             } else if (opCondInstruction.toString().contains("GTH")) {   // TODO: after this one, this was not exactly tested..
                 code.append("if_icmpgt ");
             } else if (opCondInstruction.toString().contains("EQ")) {
                 code.append("if_icmpeq ");
             } else if (opCondInstruction.toString().contains("NE")) {
                 code.append("if_icmpne ");
             } else if (opCondInstruction.toString().contains("LTE")) {
                 code.append("if_icmple ");
             } else if (opCondInstruction.toString().contains("GTE")) {
                 code.append("if_icmpge ");
             } else if (opCondInstruction.toString().contains("NOTB")) {
                 code.append("ifeq ");   // want to check that the value is 0 (this is for the !.bool )
                 types.pushStackLimit(1);
             } else {
                 code.append("ifne ");  // this is to avoid crashing the program - no guarantees this is the only remaining option.
                 System.out.println("SOMETHING VERY WRONG on generateOpCondInstruction -> the comparison between 2 elements is not known");
             }
         }
        code.append(opCondInstruction.getLabel()).append(NL);

        return code.toString();
    }

    private String generateArrayLength(ArrayLengthInstruction instruction) {
        StringBuilder code = new StringBuilder();
        Operand arrayOperand = (Operand) instruction.getCaller();
        // load the array operand
        code.append(apply(arrayOperand));
        code.append("arraylength ").append(NL);
        return code.toString();
    }

    private String generateUnaryOpInst(UnaryOpInstruction inst) {
        // Done for negation: for example !.bool a.bool instructions.
        // I suspect no other type will enter here..

        StringBuilder code = new StringBuilder();
        code.append(apply(inst.getOperands().getFirst()));
        if(inst.getOperation().getOpType().equals(NOTB)){
            code.append("iconst_1").append(NL).append("ixor").append(NL);
            types.pushStackLimit(1);
            types.popStackLimit(2);
        }
        return code.toString();
    }

    private String generateGoTo(GotoInstruction instruction) {
        return "goto " + instruction.getLabel();
    }


    private String apply(TreeNode node) {
        var code = new StringBuilder();

        // Print the corresponding OLLIR code as a comment
        //code.append("; ").append(node).append(NL);

        code.append(generators.apply(node));

        return code.toString();
    }


    public List<Report> getReports() {
        return reports;
    }

    public String build() {

        // This way, build is idempotent
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
    }


    private String generateClassUnit(ClassUnit classUnit) {

        var code = new StringBuilder();

        // generate class name
        var className = ollirResult.getOllirClass().getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        // TODO: When you support 'extends', this must be updated
        var fullSuperClass = "java/lang/Object";

        code.append(".super ").append(fullSuperClass).append(NL);

        for (var classField : classUnit.getFields()) {
            String fieldModifiers = classField.getFieldAccessModifier().equals(AccessModifier.DEFAULT)
                    ? "private "
                    : classField.getFieldAccessModifier().name().toLowerCase() + " ";
            if (classField.isFinalField()) fieldModifiers += "final ";
            if (classField.isStaticField()) fieldModifiers += "static ";

            code.append(".field ").append(fieldModifiers).append(classField.getFieldName()).append(" ");
            code.append(types.getJasminType(classField.getFieldType().toString())).append(NL);
        }

        // generate a single constructor method
        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial %s/<init>()V
                    return
                .end method
                """.formatted(fullSuperClass);
        code.append(defaultConstructor);

        // generate code for all other methods
        for (var method : ollirResult.getOllirClass().getMethods()) {

            // Ignore constructor, since there is always one constructor
            // that receives no arguments, and has been already added
            // previously
            if (method.isConstructMethod()) {
                continue;
            }

            code.append(apply(method));
        }

        return code.toString();
    }



    private String generateMethod(Method method) {
        //System.out.println("STARTING METHOD " + method.getMethodName());
        // set method
        currentMethod = method;

        var code = new StringBuilder();

        // calculate modifier
        var modifier = types.getModifier(method.getMethodAccessModifier());

        var methodName = method.getMethodName();

        StringBuilder params = new StringBuilder();
        for (var param : method.getParams()) {
            params.append(types.getJasminType(param.getType().toString()));
        }

        var returnType = types.getJasminType(method.getReturnType().toString());

        if(methodName.equals("main")) {
            modifier = modifier + "static ";
        }

        code.append("\n.method ").append(modifier)
                .append(methodName)
                .append("(" + params + ")" + returnType).append(NL);

        // Add limits
        // check how many elements are used in stack
        int maxStackSize = 0;
        for(var inst : method.getInstructions()) {
            //
            int stackSizeInst = types.countStackRequired(inst);
            if(stackSizeInst > maxStackSize) {
                maxStackSize = stackSizeInst;
            }
        }

        int maxReg = 0;
        for (var variable : currentMethod.getVarTable().keySet()) {
            int maxRegCandidate = currentMethod.getVarTable().get(variable).getVirtualReg();
            if (maxRegCandidate > maxReg) maxReg = maxRegCandidate;
        }
        maxReg++;

        types.resetStackLimit();

        StringBuilder methodCode = new StringBuilder();

        // this deals with formatting -> adds tab where needed
        var labels = method.getLabels();
        for (var inst : method.getInstructions()) {
            var instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));

            // checks if the instruction is in the hashmap that assigns the labels with the instruction!
            for(var Keylabel : labels.keySet()){
                if(inst.equals(labels.get(Keylabel))){
                    // add the label in the correct place!
                    methodCode.append(TAB).append(Keylabel).append(":").append(NL);
                }
            }

            methodCode.append(instCode);
        }

        code.append(TAB).append(".limit stack ").append(types.max_stack_pointer).append(NL);
        code.append(TAB).append(".limit locals ").append(maxReg).append(NL);

        code.append(methodCode);
        code.append(".end method\n");

        // unset method
        currentMethod = null;
        //System.out.println("ENDING METHOD " + method.getMethodName());
        return code.toString();
    }

    private String generateInc(Operand operand, int literalValue) {
        StringBuilder code = new StringBuilder();
        var regNo = currentMethod.getVarTable().get(operand.getName()).getVirtualReg();

        code.append("iinc ").append(regNo).append(" ").append(literalValue).append(NL);

        return code.toString();
    }

    private String testAndGenerateInc(Operand assignee, BinaryOpInstruction binaryOp) {
        var op = binaryOp.getOperation().getOpType();

        if (!op.equals(ADD) && !op.equals(SUB)) return null;

        // a = a + c
        // a = a - c
        if (binaryOp.getLeftOperand() instanceof Operand operand && binaryOp.getRightOperand() instanceof LiteralElement) {
            if (!assignee.getName().equals(operand.getName())) return null;

            int literalValue = Integer.parseInt(((LiteralElement) binaryOp.getRightOperand()).getLiteral());
            if (op.equals(SUB)) literalValue = -literalValue;

            if (literalValue < -128 || literalValue > 127) return null;

            return generateInc(operand, literalValue);
        }

        // a = c + a
        // a = c - a is not allowed
        if (binaryOp.getLeftOperand() instanceof LiteralElement && binaryOp.getRightOperand() instanceof Operand operand && op.equals(ADD)) {
            if (!assignee.getName().equals(operand.getName())) return null;

            int literalValue = Integer.parseInt(((LiteralElement) binaryOp.getLeftOperand()).getLiteral());

            if (literalValue < -128 || literalValue > 127) return null;

            return generateInc(operand, literalValue);
        }

        return null;
    }


    private String generateAssign(AssignInstruction assign) {
        if((assign.getDest()) instanceof ArrayOperand){
            return generateArrayAssigned(assign);
        }

        if ((assign.getRhs()) instanceof BinaryOpInstruction) {
            var binaryOp = (BinaryOpInstruction) assign.getRhs();
            var assignee = (Operand) assign.getDest();

            var incCode = testAndGenerateInc(assignee, binaryOp);
            if (incCode != null) return incCode;
        }

        var code = new StringBuilder();
        // generate code for loading what's on the right
        code.append(apply(assign.getRhs()));

        // store value in the stack in destination
        var lhs = assign.getDest();

        if (!(lhs instanceof Operand)) {
            throw new NotImplementedException(lhs.getClass());
        }

        var operand = (Operand) lhs;

        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());

        code.append(types.storeToString(operand, reg.getVirtualReg()));

        return code.toString();
    }

    private String generateArrayAssigned(AssignInstruction assign){
        var code = new StringBuilder();
        ArrayOperand arrayOperand = (ArrayOperand) assign.getDest();
        var reg = currentMethod.getVarTable().get(arrayOperand.getName());

        code.append("aload ").append(reg.getVirtualReg()).append(NL); // load the array
        types.pushStackLimit(1);

        var index = arrayOperand.getIndexOperands().getFirst();
        code.append(apply(index)); // load the index of the array
        // generate code for loading what's on the right
        code.append(apply(assign.getRhs()));

        code.append("iastore").append(NL); // store the value in the array
        types.popStackLimit(3);

        return code.toString();
    }

    private String generatePutField(PutFieldInstruction putField) {
        StringBuilder code = new StringBuilder();
        //Push object
        code.append(apply(putField.getObject()));
        // Push value
        code.append(apply(putField.getValue()));
        code.append("putfield ");
        types.popStackLimit(2);
        code.append(types.getFieldDescriptor(putField.getObject(), putField.getField()));
        String fieldType = types.getJasminType(putField.getValue().getType().toString());
        code.append(" ").append(fieldType).append(NL);
        return code.toString();
    }

    private String generateGetField(GetFieldInstruction getField) {
        StringBuilder code = new StringBuilder();
        //Push object
        code.append(apply(getField.getObject()));

        code.append("getfield ");
        code.append(types.getFieldDescriptor(getField.getObject(), getField.getField()));
        String fieldType = types.getJasminType(getField.getFieldType().toString());
        code.append(" ").append(fieldType).append(NL);
        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        types.pushStackLimit(1);

        int literalValue = Integer.parseInt(literal.getLiteral());

        if (literalValue >= 0 && literalValue <= 5) return "iconst_" + literalValue + NL;
        if (literalValue == -1) return "iconst_m1" + NL;
        if (literalValue >= -128 && literalValue <= 127) return "bipush " + literalValue + NL;
        if (literalValue >= -32768 && literalValue <= 32767) return "sipush " + literalValue + NL;

        return "ldc " + literalValue + NL;
    }

    private String generateOperand(Operand operand) {
        if(operand instanceof ArrayOperand arrayOperand){
            return generateArrayOperand(arrayOperand);
        }
        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());
        return types.loadToString(operand, reg.getVirtualReg());
    }

    private String generateArrayOperand(ArrayOperand arrayOperand) {
        StringBuilder code = new StringBuilder();
        var reg = currentMethod.getVarTable().get(arrayOperand.getName());
        code.append("aload ").append(reg.getVirtualReg()).append(NL); // load the array
        types.pushStackLimit(1);
        var index = arrayOperand.getIndexOperands().getFirst();
        code.append(apply(index)); // load the index of the array
        code.append("iaload").append(NL); // load the value in the array
        types.popStackLimit(1);
        return code.toString();
    }

    private String generateCompare(BinaryOpInstruction binaryOp, OperationType operationType, String typePrefix) {
        var code = new StringBuilder();
        String comparer;

        if (binaryOp.getRightOperand().toString().equals("LiteralElement: 0.INT32")) {
            code.append(apply(binaryOp.getLeftOperand()));

            comparer = switch (operationType) {
                case LTH -> "iflt";
                case GTH -> "ifgt";
                case LTE -> "ifle";
                case GTE -> "ifge";
                default -> "";
            };

            types.popStackLimit(1);
        }
        else if (binaryOp.getLeftOperand().toString().equals("LiteralElement: 0.INT64")) {
            code.append(apply(binaryOp.getRightOperand()));

            comparer = switch (operationType) {
                case LTH -> "ifgt";
                case GTH -> "iflt";
                case LTE -> "ifge";
                case GTE -> "ifle";
                default -> "";
            };

            types.popStackLimit(1);
        }
        else {
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));

            comparer = switch (operationType) {
                case LTH -> "if_" + typePrefix + "cmplt";
                case GTH -> "if_" + typePrefix + "cmpgt";
                case LTE -> "if_" + typePrefix + "cmple";
                case GTE -> "if_" + typePrefix + "cmpge";
                default -> "";
            };

            types.popStackLimit(2);
        }

        code.append(comparer);

        return code.toString();
    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();

        var typePrefix = "i";

        if(Objects.equals(binaryOp.getLeftOperand().getType().toString(), "INT32")){
            // it's an int!
            typePrefix = "i";
        }else{
            // TODO: no idea...
        }

        // we deal with >, >= , <= , <
        String op = null;

        OperationType opType = binaryOp.getOperation().getOpType();
        if (opType.equals(LTH) || opType.equals(GTH) || opType.equals(LTE) || opType.equals(GTE)) {
            code.append(generateCompare(binaryOp, opType, typePrefix));

            int label_int = this.label_integer;
            this.label_integer++;

            code.append(" ").append("j_true_").append(label_int).append(NL);
            code.append("iconst_0").append(NL); // it's false, so load a 0
            code.append("goto j_end").append(label_int).append(NL);
            code.append("j_true_").append(label_int).append(":").append(NL);
            code.append("iconst_1").append(NL);
            code.append("j_end").append(label_int).append(":").append(NL);

            types.pushStackLimit(2);
        }
        else {
            // here, we can only find +, -, *, /

            // load values on the left and on the right
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));

            // apply operation
            op = switch (binaryOp.getOperation().getOpType()) {
                case ADD -> "add";
                case MUL -> "mul";
                case DIV -> "div";
                case SUB -> "sub";
                default -> throw new NotImplementedException(binaryOp.getOperation().getOpType()); // supposedly, it should not enter here!
            };

            types.popStackLimit(1);

            code.append(typePrefix + op).append(NL);

        }
        return code.toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();

        var operand = returnInst.getOperand();
        if (operand.isPresent()) {
            code.append(apply(operand.get()));
        }

        // TODO: Hardcoded for int type, needs to be expanded

        String typeJasmin = types.getJasminType(returnInst.getReturnType().toString()).toLowerCase();
        if (typeJasmin.equals("z")) code.append("ireturn").append(NL);
        else if (typeJasmin.equals("v")) code.append("return").append(NL);
        else if (typeJasmin.startsWith("[")) code.append("areturn ").append(NL);
        else code.append(typeJasmin).append("return").append(NL);

        types.popStackLimit(1);

        return code.toString();
    }

    private String generateNew(NewInstruction newInst) {
        var code = new StringBuilder();
        Type returnType = newInst.getReturnType();
        if(returnType instanceof ArrayType){
            var first = newInst.getArguments().getFirst();
            code.append(apply(first));
            code.append(NL).append("newarray int").append(NL);
        }
        if (returnType.toString().startsWith("OBJECTREF")) {
            var className = returnType.toString().substring(10, returnType.toString().length()-1);
            code.append("   new ").append(className).append(NL);

            types.pushStackLimit(1);
        }

        return code.toString();
    }


    private String generateParamsInvoke(CallInstruction callInst, StringBuilder typeAcc) {
        var code = new StringBuilder();

        for (var param : callInst.getArguments()) {
            typeAcc.append(types.getJasminType(param.getType().toString()));
            code.append(apply(param));
        }

        return code.toString();
    }

    private String generateInvokeSpecial(InvokeSpecialInstruction invokeSpecialInst) {
        var code = new StringBuilder();

        var caller = (Operand) invokeSpecialInst.getCaller();

        var callerReg = currentMethod.getVarTable().get(caller.getName());
        code.append("aload ").append(callerReg.getVirtualReg()).append(NL);
        types.pushStackLimit(1);

        var callerType = caller.getType().toString();
        var className = callerType.substring(10, callerType.length()-1);
        var methodName = ((LiteralElement) invokeSpecialInst.getMethodName()).getLiteral();
        var returnType = types.getJasminType(invokeSpecialInst.getReturnType().toString());

        // our invoke special doesnt have parameters
        code.append("invokenonvirtual ").append(className).append("/").append(methodName).append("()").append(returnType).append(NL);

        return code.toString();
    }

    private String generateInvokeStatic(InvokeStaticInstruction invokeStaticInst) {
        var code = new StringBuilder();

        var classString = invokeStaticInst.getCaller().toString();
        var className = classString.substring(9, classString.indexOf('.'));
        var methodName = ((LiteralElement) invokeStaticInst.getMethodName()).getLiteral();
        var returnType = types.getJasminType(invokeStaticInst.getReturnType().toString());

        StringBuilder paramTypesAcc = new StringBuilder();
        code.append(generateParamsInvoke(invokeStaticInst, paramTypesAcc));

        code.append("invokestatic ").append(className).append("/").append(methodName).append("(").append(paramTypesAcc).append(")").append(returnType).append(NL);

        types.popStackLimit(invokeStaticInst.getArguments().size()-1);

        return code.toString();
    }

    private String generateInvokeVirtual(InvokeVirtualInstruction invokeVirtualInst) {
        var code = new StringBuilder();

        Operand caller = (Operand)invokeVirtualInst.getCaller();
        var callerReg = currentMethod.getVarTable().get(caller.getName());
        code.append("aload ").append(callerReg.getVirtualReg()).append(NL);
        types.pushStackLimit(1);
        var callerString = caller.toString();
        var className = callerString.substring(callerString.indexOf('(')+1, callerString.length()-1);
        var methodName = ((LiteralElement) invokeVirtualInst.getMethodName()).getLiteral();
        var returnType = types.getJasminType(invokeVirtualInst.getReturnType().toString());

        StringBuilder paramTypesAcc = new StringBuilder();
        code.append(generateParamsInvoke(invokeVirtualInst, paramTypesAcc));

        code.append("invokevirtual ").append(className).append("/").append(methodName).append("(").append(paramTypesAcc).append(")").append(returnType).append(NL);

        types.popStackLimit(invokeVirtualInst.getArguments().size()-1);

        return code.toString();
    }
}