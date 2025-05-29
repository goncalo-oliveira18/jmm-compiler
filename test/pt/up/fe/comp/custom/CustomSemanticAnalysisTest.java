package pt.up.fe.comp.custom;

import org.junit.Test;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.specs.util.SpecsIo;

public class CustomSemanticAnalysisTest {
    // Verify if identifiers used in the code have a corresponding declaration, either as a local variable,
    // a method parameter, a field of the class or an imported class

    @Test
    public void idsAreDeclared() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/IdsAreDeclared.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void idsAreNotDeclared() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/IdsAreNotDeclared.jmm"));
        TestUtils.mustFail(result);
    }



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
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ThisAsObjectTest1.jmm"));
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
        TestUtils.mustFail(result);
    }


    // THESE ARE STUPID TESTS just to check out if all good
    @Test
    public void generalTests() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/t1.jmm"));
        var result2 = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/t2.jmm"));
        TestUtils.noErrors(result);
        TestUtils.mustFail(result2);
    }


    @Test
    public void voidVariable() {
        var result = TestUtils
                .analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/VoidVariable.jmm"));
        TestUtils.mustFail(result);
        System.out.println(result.getReports());
    }


    @Test
    public void CallingMethods() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/CallingMethods.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void fieldLookupTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/FieldLookupTest.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void arrayAccessTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ArrayAccessTest.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void varargsReturnTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/VarargsReturn.jmm"));
        TestUtils.mustFail(result);
    }
    @Test
    public void varDeclNameTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/VarDeclName.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void arrayLengthAccessTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ArrayLengthAccess.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void booleanNegationTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/BooleanNegation.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void invalidNegationTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/InvalidNegation.jmm"));
        TestUtils.mustFail(result);
    }
    @Test
    public void NewArraySizeTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/NewArraySize.jmm"));
        TestUtils.noErrors(result);
    }
    @Test
    public void InvalidArraySizeTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/InvalidArraySize.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void MethodCallWithoutParenthesesTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/MethodCallWithoutParentheses.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void MethodOverloadingTest2() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/MethodOverloading2.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void MethodOverloadingTest3() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/MethodOverloadingFail.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void MethodOverloadingExactMatches1VarargTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/MethodOverloadingExactMatchesAnd1Vararg.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void MethodOverloading2NotExactVarargTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/MethodOverloading2NotExactVararg.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void InvalidVarargsUsageTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/InvalidVarargsUsage.jmm"));
        TestUtils.mustFail(result);
    }
    @Test
    public void InheritanceAssignmentTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/InheritanceAssignment.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void SuperClassNotImportedTest1() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/SuperClassNotImported1.jmm"));
        TestUtils.mustFail(result);
    }


    @Test
    public void VariableWithTypeNotImportedTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/VariableWithTypeNotImported.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void InvalidThisAssignmentTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/InvalidThisAssignment.jmm"));
        TestUtils.mustFail(result);
    }
    @Test
    public void ValidThisAssignmentTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ValidThisAssignment.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ParamLocalSameNameTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ParamAndLocalWithSameName.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void WrongVoidReturnTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/WrongVoidReturn.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void FieldVarargsTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/FieldVararg.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void LocalVarargsTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/LocalVararg.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ImportsAndExtendsTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ImportsAndExtends.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void ImportsAndExtendsFailTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ImportsAndExtendsFail.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void CallInPrimitiveTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/CallInPrimitive.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void FieldsInStaticMethodsTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/FieldsInStaticMethods.jmm"));
        TestUtils.mustFail(result);
    }

   @Test
   public void WrongReturnTypeTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/WrongReturn.jmm"));
        TestUtils.mustFail(result);
   }

    @Test
    public void NotInitVarTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/NotInitVar.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void InitVarTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/InitVar.jmm"));
        TestUtils.noErrors(result);
    }

    @Test
    public void NotInitVar2Test() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/NotInitVar2.jmm"));
        TestUtils.mustFail(result);
    }

    @Test
    public void ArrayNotInitTest() {
        var result = TestUtils.analyse(SpecsIo.getResource("pt/up/fe/comp/custom/semanticanalysis/ArrayNotInit.jmm"));
        TestUtils.mustFail(result);
    }
}
