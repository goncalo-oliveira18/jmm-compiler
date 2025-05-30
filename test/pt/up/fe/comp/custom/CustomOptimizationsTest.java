package pt.up.fe.comp.custom;

import org.junit.Test;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.ConfigOptions;
import pt.up.fe.specs.util.SpecsIo;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertFalse;
import static pt.up.fe.comp.CpUtils.assertTrue;

public class CustomOptimizationsTest {
    private static final String BASE_PATH = "pt/up/fe/comp/custom/optimizations/";

    static OllirResult getOllirResult(String filename) {
        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), Collections.emptyMap(), false);
    }

    static OllirResult getOllirResultOpt(String filename) {
        Map<String, String> config = new HashMap<>();
        config.put(ConfigOptions.getOptimize(), "true");

        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), config, true);
    }

    static OllirResult getOllirResultRegalloc(String filename, int maxRegs) {
        Map<String, String> config = new HashMap<>();
        config.put(ConfigOptions.getRegister(), Integer.toString(maxRegs));


        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), config, true);
    }

    static OllirResult getOllirResultDeadCode(String filename) {
        Map<String, String> config = new HashMap<>();
        config.put("extra", "true");

        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), config, true);
    }

    static OllirResult getOllirResultDeadIfsWhiles(String filename) {
        Map<String, String> config = new HashMap<>();
        config.put("extra", "DeadIfsWhiles");
        config.put(ConfigOptions.getOptimize(), "true");

        return CpUtils.getOllirResult(SpecsIo.getResource(BASE_PATH + filename), config, true);
    }

    @Test
    public void partialConstPropInLoop() {

        String filename = "const_prop_fold/NoPropFoldInLoop.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);
        System.out.println(optimized.getOllirCode());
        assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "foo");

        String ollirCode = optimized.getOllirCode();
        assertTrue("Assigning a to value 10 shoulld be done through putfield", ollirCode.contains("putfield(this, a.i32, 10.i32).V;"), optimized);
        assertTrue("Assigning a to value 5 shoulld be done through putfield", ollirCode.contains("putfield(this, a.i32, 5.i32).V;"), optimized);
        // Expect: b = 4
        CpUtils.assertLiteralCount("4", method, optimized, 1);

        // The loop condition a > 2 should *not* propagate `a` into a literal
        CpUtils.assertLiteralCount("2", method, optimized, 1);

    }
    @Test
    public void selectiveConstPropInLoop() {

        String filename = "const_prop_fold/SelectiveConstPropInLoop.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);
        System.out.println(optimized.getOllirCode());

        assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "foo");

        // Literal assignments
        CpUtils.assertLiteralCount("10", method, optimized, 1);
        CpUtils.assertLiteralCount("5", method, optimized, 1);

        // Loop condition must still use `a`, so literal 20 appears once
        CpUtils.assertLiteralCount("20", method, optimized, 1);

        // `b = a - 1` should *not* fold
        CpUtils.assertLiteralCount("1", method, optimized, 1);
        // `c = 4` should be folded from `a = 5`, `c = a - 1`
        CpUtils.assertLiteralCount("4", method, optimized, 1);

    }
    @Test
    public void foldIfConditionTrue() {

        String filename = "const_prop_fold/FoldIfCondition.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);
        System.out.println(optimized.getOllirCode());

        assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "foo");

        // a = 10 → 1 literal
        CpUtils.assertLiteralCount("10", method, optimized, 2); // initial assignment + inside if
        // b = a + 5
        CpUtils.assertLiteralCount("15", method, optimized, 1);
        // c = b + a
        CpUtils.assertLiteralCount("25", method, optimized, 1);

        // folded condition → if(1.bool), so "1" must appear as a boolean
        CpUtils.assertLiteralCount("1", method, optimized, 1);

        String ollirCode = optimized.getOllirCode();
        assertFalse("Should not contain 'a > 5' after folding", ollirCode.contains("a.i32 >.bool 5.i32"));
        assertFalse("Should not contain '10 > 5' after folding", ollirCode.contains("10.i32 >.bool 5.i32"));
    }

    @Test
    public void foldArithmeticInArrayAndAssign() {

        String filename = "const_prop_fold/FoldArrayAndAssign.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);
        System.out.println(optimized.getOllirCode());

        assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "foo");

        // Check folded values:
        CpUtils.assertLiteralCount("2", method, optimized, 1);  // assigned to a[7]
        CpUtils.assertLiteralCount("3", method, optimized, 1);  // b = 3
        CpUtils.assertLiteralCount("1", method, optimized, 1);  // return 1
        String ollirCode = optimized.getOllirCode();
        assertTrue("a[5+2] should be folded into a[7]", ollirCode.contains("[7.i32].i32"), optimized);
    }



    @Test
    public void regAllocWithIfs() {

        String filename = "reg_alloc/reg_alloc_with_ifs.jmm";
        int expectedNumReg = 4;

        //OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultRegalloc(filename, expectedNumReg);

        int actualNumReg = CpUtils.countRegisters(CpUtils.getMethod(optimized, "func"));

        // Number of registers might change depending on what temporaries are generated, no use comparing with original

        CpUtils.assertTrue("Expected number of locals in 'soManyRegisters' to be equal to " + expectedNumReg + ", is " + actualNumReg,
                actualNumReg == expectedNumReg,
                optimized);


        var varTable = CpUtils.getMethod(optimized, "func").getVarTable();
        var aReg = varTable.get("a").getVirtualReg();
        CpUtils.assertNotEquals("Expected registers of variables 'a' and 'b' to be different", aReg, varTable.get("b").getVirtualReg(), optimized);
    }

    @Test
    public void deadCodeEliminationTest() {

        String filename = "dead_code/DeadCode.jmm";

        //OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultDeadCode(filename);

        var method = CpUtils.getMethod(optimized, "soManyDumbOperations");

        CpUtils.assertEquals("More instructions than expected", method.getInstructions().size(), 1, optimized);
    }

    @Test
    public void deadIfsEliminationTest(){
        String filename = "dead_code/DeadIfs.jmm";

        //OllirResult original = getOllirResult(filename);
        OllirResult optimized = getOllirResultDeadIfsWhiles(filename);
    }

    @Test
    public void simplePropFold() {

        String filename = "const_prop_fold/SimplePropFold.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);
        System.out.println(optimized.getOllirCode());

        assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "foo");

        // Literal assignments
        CpUtils.assertLiteralCount("1", method, optimized, 2);
        CpUtils.assertLiteralCount("11", method, optimized, 2);
        CpUtils.assertLiteralCount("0", method, optimized, 0);

    }
}
