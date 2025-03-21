package pt.up.fe.comp.custom;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.specs.util.SpecsIo;

import static org.junit.Assert.assertEquals;

public class CustomSymbolTableTest {
    static JmmSemanticsResult getSemanticsResult(String filename) {
        return TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/" + filename));
    }

    static JmmSemanticsResult test(String filename, boolean fail) {
        var semantics = getSemanticsResult(filename);
        if (fail) {
            TestUtils.mustFail(semantics.getReports());
        } else {
            TestUtils.noErrors(semantics.getReports());
        }
        return semantics;
    }

    @Test
    public void DuplicateImportTest() {
        test("symbolTable/DuplicateImport.jmm", true);
    }

    @Test
    public void MethodOverloadingConflictVarargAndArrayTest() {
        test("symbolTable/MethodOverloadingConflictVarargAndArray.jmm", true);
    }

    @Test
    public void SuperClassNotImportedTest2() {
        test("symbolTable/SuperClassNotImported2.jmm", true);
    }
}
