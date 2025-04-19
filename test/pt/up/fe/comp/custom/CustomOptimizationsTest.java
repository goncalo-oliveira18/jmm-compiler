package pt.up.fe.comp.custom;

import org.junit.Test;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.ConfigOptions;
import pt.up.fe.specs.util.SpecsIo;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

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

    @Test
    public void partialConstPropInLoop() {

        String filename = "const_prop_fold/NoPropFoldInLoop.jmm";

        var original = getOllirResult(filename);
        var optimized = getOllirResultOpt(filename);
        System.out.println(optimized.getOllirCode());
        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
                !original.getOllirCode().equals(optimized.getOllirCode()), optimized);

        var method = CpUtils.getMethod(optimized, "foo");

        // Expect: a = 10, a = 5 — both should be literal assignments
        CpUtils.assertLiteralCount("10", method, optimized, 1);
        CpUtils.assertLiteralCount("5", method, optimized, 1);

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

        CpUtils.assertTrue("Expected code to change with -o flag\n\nOriginal code:\n" + original.getOllirCode(),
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






}
