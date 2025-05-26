package pt.up.fe.comp.custom;

import org.junit.Test;
import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.type.BuiltinKind;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsIo;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

import static org.hamcrest.CoreMatchers.hasItem;
import static org.junit.Assert.*;

public class CustomOllirTest {

    static OllirResult getOllirResult(String filename) {
        return TestUtils.optimize(SpecsIo.getResource("pt/up/fe/comp/custom/ollir/" + filename));
    }

    public void compileBasicVararg(ClassUnit classUnit) {
        // Test name of the class and super
        assertEquals("Class name not what was expected", "Varargs", classUnit.getClassName());

        // Test method 1
        Method method1 = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals("method1"))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method1", method1);

        var retInst1 = method1.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method1", retInst1.isPresent());

        // Test method 2
        Method method2 = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals("method2"))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method2'", method2);

        var retInst2 = method2.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method2", retInst2.isPresent());
    }

    public void compileBasicWithFields(ClassUnit classUnit) {
        // Test name of the class and super
        assertEquals("Class name not what was expected", "CompileBasic", classUnit.getClassName());
        assertEquals("Super class name not what was expected", "Quicksort", classUnit.getSuperClass());

        // Test fields
        assertEquals("Class should have two fields", 2, classUnit.getNumFields());
        var fieldNames = new HashSet<>(Arrays.asList("intField", "boolField"));
        assertThat(fieldNames, hasItem(classUnit.getField(0).getFieldName()));
        assertThat(fieldNames, hasItem(classUnit.getField(1).getFieldName()));

        // Test method 1
        Method method1 = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals("method1"))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method1", method1);

        var retInst1 = method1.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method1", retInst1.isPresent());

        // Test method 2
        Method method2 = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals("method2"))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method2'", method2);

        var retInst2 = method2.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method2", retInst2.isPresent());
    }

    public void compileArithmetic(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileArithmetic", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var binOpInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof AssignInstruction)
                .map(instr -> (AssignInstruction) instr)
                .filter(assign -> assign.getRhs() instanceof BinaryOpInstruction)
                .findFirst();

        assertTrue("Could not find a binary op instruction in method " + methodName, binOpInst.isPresent());

        var retInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof ReturnInstruction)
                .findFirst();
        assertTrue("Could not find a return instruction in method " + methodName, retInst.isPresent());
    }

    public void compileMethodInvocation(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileMethodInvocation", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var callInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof CallInstruction)
                .map(CallInstruction.class::cast)
                .findFirst();
        assertTrue("Could not find a call instruction in method " + methodName, callInst.isPresent());

        assertEquals("Invocation type not what was expected", InvokeStaticInstruction.class,
                callInst.get().getClass());
    }

    public void compileAssignment(ClassUnit classUnit) {
        // Test name of the class
        assertEquals("Class name not what was expected", "CompileAssignment", classUnit.getClassName());

        // Test foo
        var methodName = "foo";
        Method methodFoo = classUnit.getMethods().stream()
                .filter(method -> method.getMethodName().equals(methodName))
                .findFirst()
                .orElse(null);

        assertNotNull("Could not find method " + methodName, methodFoo);

        var assignInst = methodFoo.getInstructions().stream()
                .filter(inst -> inst instanceof AssignInstruction)
                .map(AssignInstruction.class::cast)
                .findFirst();
        assertTrue("Could not find an assign instruction in method " + methodName, assignInst.isPresent());

        assertEquals("Assignment does not have the expected type", BuiltinKind.INT32, CpUtils.toBuiltinKind(assignInst.get().getTypeOfAssign()));
    }

    @Test
    public void parenthesisTest() {
        var ollirResult = getOllirResult("arithmetic/AddAndMultWithParenthesis.jmm");

        compileArithmetic(ollirResult.getOllirClass());
    }

    @Test
    public void varargsTest() {
        var ollirResult = getOllirResult("basic/varargs.jmm");

        var method = CpUtils.getMethod(ollirResult,"foo");
        var instructions = CpUtils.getInstructions(CallInstruction.class, method);
        var callInst = instructions.get(1);

        CpUtils.assertTrue("Method call with an unexpected number of args", callInst.getArguments().size() == 2, ollirResult);
    }

    @Test
    public void assignMethodTest() {
        var ollirResult = getOllirResult("basic/assignMethod.jmm");
        var method = CpUtils.getMethod(ollirResult,"foo");
        var instructions = CpUtils.getInstructions(CallInstruction.class, method);

        CpUtils.assertInstExists(CallInstruction.class, method, ollirResult);
        CpUtils.assertInstExists(AssignInstruction.class, method, ollirResult);

        CpUtils.assertTrue("Unexpected behavior assigning value from method call", instructions.size() == 1, ollirResult);
    }



    @Test
    public void section3_WhilesIfsInsideEachOther() {

        var result = getOllirResult("control_flow/IfsAndWhilesInsideEachOther.jmm");

        var method = CpUtils.getMethod(result, "func");

        var branches = CpUtils.assertInstExists(CondBranchInstruction.class, method, result);

        CpUtils.assertTrue("Number of branches must be ", branches.size() == 3, result);
    }

    @Test
    public void importedTest() {
        var ollirResult = getOllirResult("basic/importedMethodCall.jmm");
        System.out.println(ollirResult.getOllirCode());

        var classUnit = ollirResult.getOllirClass();

        assertEquals("Class name should be A", "A", classUnit.getClassName());

        Method mainMethod = CpUtils.getMethod(ollirResult, "main");
        assertNotNull("main method not found", mainMethod);
        List<InvokeVirtualInstruction> a = mainMethod.getInstructions().stream()
                .filter(inst -> inst instanceof InvokeVirtualInstruction)
                .map(inst -> (InvokeVirtualInstruction) inst)
                .toList();

        LiteralElement literalElement = (LiteralElement) a.getFirst().getMethodName();
        assertEquals("Expected a call to method foo", "foo", literalElement.getLiteral());
    }

    @Test
    public void objectDeclarationTest(){
        var ollirResult = getOllirResult("basic/objectDeclaration.jmm");
        System.out.println(ollirResult.getOllirCode());

        var classUnit = ollirResult.getOllirClass();

        assertEquals("Class name should be A", "A", classUnit.getClassName());

        Method mainMethod = CpUtils.getMethod(ollirResult, "main");
        assertNotNull("main method not found", mainMethod);
        List<AssignInstruction> assignInstructions = mainMethod.getInstructions().stream()
                .filter(inst -> inst instanceof AssignInstruction)
                .map(inst -> (AssignInstruction) inst)
                .toList();
        assertEquals("Number of assign instructions should be 2", 2, assignInstructions.size());
        NewInstruction newInstruction = (NewInstruction) assignInstructions.getFirst().getRhs();
        assertEquals("Operand: B.CLASS(B)", newInstruction.getCaller().toString());
    }

    @Test
    public void virtualVsStaticInvokeTest(){
        var ollirResult = getOllirResult("basic/virtualVsStaticInvoke.jmm");
        System.out.println(ollirResult.getOllirCode());
        var classUnit = ollirResult.getOllirClass();

        assertEquals("Class name should be Test", "Test", classUnit.getClassName());

        Method mainMethod = CpUtils.getMethod(ollirResult, "main");
        assertNotNull("main method not found", mainMethod);
        List<InvokeVirtualInstruction> virtualCalls = mainMethod.getInstructions().stream()
                .filter(inst -> inst instanceof InvokeVirtualInstruction)
                .map(inst -> (InvokeVirtualInstruction) inst)
                .toList();
        assertEquals("Expected 1 virtual call direct child", 1, virtualCalls.size());
        List<InvokeStaticInstruction> staticCalls = mainMethod.getInstructions().stream()
                .filter(inst -> inst instanceof InvokeStaticInstruction)
                .map(inst -> (InvokeStaticInstruction) inst)
                .toList();

        assertEquals("Expected 1 static call direct child", 1, staticCalls.size());
    }

    @Test
    public void virtualVsStaticInvokeReturnThisTest(){
        var ollirResult = getOllirResult("basic/virtualVsStaticInvokeReturnThis.jmm");
        System.out.println(ollirResult.getOllirCode());
        var classUnit = ollirResult.getOllirClass();

        assertEquals("Class name should be Test", "Test", classUnit.getClassName());

        Method fooMethod = CpUtils.getMethod(ollirResult, "foo");
        assertNotNull("foo method not found", fooMethod);
        List<InvokeVirtualInstruction> virtualCalls = fooMethod.getInstructions().stream()
                .filter(inst -> inst instanceof InvokeVirtualInstruction)
                .map(inst -> (InvokeVirtualInstruction) inst)
                .toList();
        assertEquals("Expected 2 virtual call direct child", 2, virtualCalls.size());
        List<InvokeStaticInstruction> staticCalls = fooMethod.getInstructions().stream()
                .filter(inst -> inst instanceof InvokeStaticInstruction)
                .map(inst -> (InvokeStaticInstruction) inst)
                .toList();

        assertEquals("Expected 0 static calls direct child", 0, staticCalls.size());
    }


    @Test
    public void Test_arrays() {
        var result = getOllirResult("ArrayAdvanced.jmm");

        var method = CpUtils.getMethod(result, "main");

        // just check if it doesn't give errors for now.
        // TODO: improve this test!!!
    }

    @Test
    public void virtualVsStaticImportedInvokeTest(){
        var ollirResult = getOllirResult("basic/virtualVsStaticImportedInvoke.jmm");
        System.out.println(ollirResult.getOllirCode());
        var classUnit = ollirResult.getOllirClass();

        assertEquals("Class name should be Test", "Test", classUnit.getClassName());

        Method mainMethod = CpUtils.getMethod(ollirResult, "main");
        assertNotNull("main method not found", mainMethod);
        List<InvokeVirtualInstruction> virtualCalls = mainMethod.getInstructions().stream()
                .filter(inst -> inst instanceof InvokeVirtualInstruction)
                .map(inst -> (InvokeVirtualInstruction) inst)
                .toList();
        assertEquals("Expected 1 virtual call direct child", 1, virtualCalls.size());
        List<InvokeStaticInstruction> staticCalls = mainMethod.getInstructions().stream()
                .filter(inst -> inst instanceof InvokeStaticInstruction)
                .map(inst -> (InvokeStaticInstruction) inst)
                .toList();

        assertEquals("Expected 1 static call direct child", 1, staticCalls.size());
    }

    @Test
    public void thisAssignmentTest(){
        var ollirResult = getOllirResult("basic/ThisAssignment.jmm");
        System.out.println(ollirResult.getOllirCode());
        var classUnit = ollirResult.getOllirClass();

        assertEquals("Class name should be A", "A", classUnit.getClassName());
        Method fooMethod = CpUtils.getMethod(ollirResult, "foo");
        assertNotNull("main method not found", fooMethod);
        List<InvokeSpecialInstruction> specialCalls = fooMethod.getInstructions().stream()
                .filter(inst -> inst instanceof InvokeSpecialInstruction)
                .map(inst -> (InvokeSpecialInstruction) inst)
                .toList();
        assertEquals("Expected 1 special call direct child", 1, specialCalls.size());
        List<AssignInstruction> assignInstructions = fooMethod.getInstructions().stream()
                .filter(inst -> inst instanceof AssignInstruction)
                .map(inst -> (AssignInstruction) inst)
                .toList();
        assertEquals("Expected 3 Assign Instructions inside foo", 3, assignInstructions.size());
        AssignInstruction lastAssign = assignInstructions.getLast();
        SingleOpInstruction rhs = (SingleOpInstruction) lastAssign.getRhs();
        Operand singleOperand = (Operand) rhs.getSingleOperand();
        assertEquals("this", singleOperand.getName());
    }

    @Test
    public void methodReturnToArrayElementTest() {
        var result = getOllirResult("basic/methodReturnToArrayElement.jmm");

        var method = CpUtils.getMethod(result, "foo");
    }

    @Test
    public void shortCircuitTest() {
        var ollirResult = getOllirResult("arithmetic/ShortCircuitIf.jmm");
        var method = CpUtils.getMethod(ollirResult, "main");
        var numBranches = CpUtils.getInstructions(CondBranchInstruction.class, method).size();

        CpUtils.assertTrue("Expected at least 2 branches, found " + numBranches, numBranches >= 2, ollirResult);
    }

    @Test
    public void testNotOperator() {
        var result = getOllirResult("basic/notExpr.jmm");

        var classUnit = result.getOllirClass();

        assertEquals("Class name not what was expected", "A", classUnit.getClassName());

        var method = CpUtils.getMethod(result, "foo");
        assertNotNull("Could not find method foo", method);

        var assignA = CpUtils.assertInstExists(AssignInstruction.class, method, result).stream()
                .filter(assign -> assign.getDest() instanceof Operand && ((Operand) assign.getDest()).getName().equals("a"))
                .findFirst();
        assertTrue("Could not find assignment of 'a' to true", assignA.isPresent());

        var assignB = CpUtils.assertInstExists(AssignInstruction.class, method, result).stream()
                .filter(assign -> assign.getDest() instanceof Operand && ((Operand) assign.getDest()).getName().equals("b"))
                .findFirst();
        assertTrue("Could not find assignment of 'b' to '!a'", assignB.isPresent());

        var returnInst = CpUtils.assertInstExists(ReturnInstruction.class, method, result).stream()
                .findFirst();
        assertTrue("Could not find return instruction", returnInst.isPresent());

        var operand = returnInst.get().getOperand();
        assertNotNull("Return instruction operand is null", operand);

    }

    @Test
    public void simpleAddTest() {
        var result = getOllirResult("arithmetic/simpleAdd.jmm");

        var method = CpUtils.getMethod(result, "main");
    }
}
