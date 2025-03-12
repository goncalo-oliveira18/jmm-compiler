package pt.up.fe.comp.custom;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.specs.util.SpecsIo;

public class CustomSemanticAnalysisTest {

    @Test
    public void thisInStaticMethod() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ThisInStaticMethod.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayAccessNotArray() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ArrayAccessNotArray.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void arrayAccessUnexistingArray() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ArrayAccessUnexistingArray.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void thisAsObject1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ThisAsObjectTest2.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void thisAsObject2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ThisAsObjectTest2.jmm"));
        TestUtils.noErrors(result);
    }


    @Test
    public void ImportAndUseMethod() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ImportAndUseMethods.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ImportAndUseMethod2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ImportAndUseMethods_2.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ReturnArray() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ReturnArray.jmm"));
        TestUtils.noErrors(result);
    }


    @Test
    public void FieldsWithSameName() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/FieldsWithSameName.jmm"));
        TestUtils.noErrors(result);
    }


    @Test
    public void ArrayIntVarToNoInt() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ArrayIntVarToNotInt.jmm"));
        TestUtils.noErrors(result);
    }


}
