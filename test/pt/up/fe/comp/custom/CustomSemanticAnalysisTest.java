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
    public void thisAsObject1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ThisAsObjectTest2.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void thisAsObject2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ThisAsObjectTest2.jmm"));
        TestUtils.noErrors(result);
    }



}
