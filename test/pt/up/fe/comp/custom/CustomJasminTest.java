/**
 * Copyright 2022 SPeCS.
 * <p>
 * Licensed under the Apache License, Version 2.0 (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 * <p>
 * http://www.apache.org/licenses/LICENSE-2.0
 * <p>
 * Unless required by applicable law or agreed to in writing, software distributed under the License is distributed on
 * an "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied. See the License for the
 * specific language governing permissions and limitations under the License. under the License.
 */

package pt.up.fe.comp.custom;

import org.junit.Test;
import pt.up.fe.comp.CpUtils;
import pt.up.fe.comp.TestUtils;
import pt.up.fe.comp.jmm.jasmin.JasminResult;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.specs.util.SpecsCheck;
import pt.up.fe.specs.util.SpecsIo;
import pt.up.fe.specs.util.SpecsStrings;
import utils.ProjectTestUtils;

import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static pt.up.fe.comp.TestUtils.optimize;
import static pt.up.fe.comp.custom.CustomOllirTest.getOllirResult;

public class CustomJasminTest {
    static OllirResult getOllirResult(String filename) {
        return TestUtils.optimize(SpecsIo.getResource("pt/up/fe/comp/custom/jasmin/" + filename));
    }

    static JasminResult getJasminResult(String filename) {
        String resource = SpecsIo.getResource("pt/up/fe/comp/custom/jasmin/" + filename);
        return TestUtils.backend(resource);
    }


    private static final String JASMIN_METHOD_REGEX_PREFIX = "\\.method\\s+((public|private)\\s+)?(\\w+)\\(\\)";

    @Test
    public void section5_Arrays_ArrayModifyTest() {
        CpUtils.runJasmin(getJasminResult("arrays/ArrayModify.jmm"), "Result: 10");
    }
    @Test
    public void section5_Arrays_Return_Array() {
        CpUtils.runJasmin(getJasminResult("arrays/ArrayReturn.jmm"),
                "Result: 10\nResult: 20\nResult: 30");
    }

    @Test
    public void section5_Arrays_ArrayLoop(){
        CpUtils.runJasmin(getJasminResult("arrays/ArrayLoop.jmm"),
                "Result: 0\nResult: 1\nResult: 2");
    }
    @Test
    public void section5_Arrays_ArrayAsField(){
        var jasminResult = getJasminResult("arrays/ArrayAsField.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(getJasminResult("arrays/ArrayAsField.jmm"),
                "Result: 98\nResult: 99\nResult: 100");

    }
    @Test
    public void GetFieldPutField() {
        var jasminResult = getJasminResult("basic/GetFieldPutField.jmm");
        var methodCode = CpUtils.getJasminMethod(jasminResult);
        // Assert that the Jasmin code contains the expected instructions
        assertTrue("Expected 'putfield A/field1 I' in Jasmin code", methodCode.contains("putfield A/field1 I"));
        assertTrue("'getfield A/field1 I' in Jasmin code",
                methodCode.contains("getfield A/field1 I"));

        CpUtils.runJasmin(jasminResult, "Result: 5");
    }

    @Test
    public void ArrayIndexOperation(){
        var jasminResult = getJasminResult("arrays/ArrayIndexOperation.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(getJasminResult("arrays/ArrayIndexOperation.jmm"),
                "Result: 2");
    }

    @Test
    public void MethodOverloading(){
        var jasminResult = getJasminResult("basic/MethodOverloading.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(getJasminResult("basic/MethodOverloading.jmm"),
                "Result: 5\nResult: 9");
    }

    @Test
    public void ArrayAccessFuncCall(){
        var jasminResult = getJasminResult("arrays/ArrayAccessFuncCall.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(getJasminResult("arrays/ArrayAccessFuncCall.jmm"),
                "Result: 1\nResult: 20");
    }

    @Test
    public void SwitchStatement(){
        var jasminResult = getJasminResult("control_flow/Switch.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(getJasminResult("control_flow/Switch.jmm"),
                "Result: 1\nResult: 2\nResult: 3\nResult: 6\nResult: 7");
    }

    @Test
    public void ComplexControlFlow(){
        var jasminResult = getJasminResult("control_flow/ComplexControlFlow.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(getJasminResult("control_flow/ComplexControlFlow.jmm"),
                "Result: 100");
    }

    @Test
    public void ReverseArrayPrint(){
        var jasminResult = getJasminResult("arrays/ReverseArrayPrint.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(getJasminResult("arrays/ReverseArrayPrint.jmm"),
                "Result: 12\nResult: 9\nResult: 6\nResult: 3\nResult: 0");
    }
    @Test
    public void MixControlFlow(){
        var jasminResult = getJasminResult("control_flow/MixControlFlow.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(getJasminResult("control_flow/MixControlFlow.jmm"),
                "Result: 2\nResult: 5");
    }

    @Test
    public void VarargTest(){
        var ollirResult = getOllirResult("basic/Varargs.jmm");
        //OllirResult ollirResult2 = optimize(SpecsIo.getResource("pt/up/fe/comp/custom/jasmin/" + "basic/Varargs.jmm"), Collections.emptyMap(), true);
        System.out.println(ollirResult.getOllirCode());
        //System.out.println(ollirResult2.getOllirCode());
        var jasminResult = getJasminResult("basic/Varargs.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(jasminResult,
                "Result: 5");
    }
    @Test
    public void ExtendsTest(){
        String jasminResult = getJasminResult("basic/Extends.jmm").getJasminCode();
        System.out.println(jasminResult);
        // Assert that the Jasmin code contains the expected instructions
        assertTrue("Expected '.super A/B/C", jasminResult.contains(".super A/B/C"));
        assertTrue("Expected '.super A/B/C", jasminResult.contains("invokespecial A/B/C/<init>()V"));
    }

    @Test
    public void FieldsTest(){
        var jasminResult = getJasminResult("basic/Fields.jmm");
        System.out.println(jasminResult.getJasminCode());
        CpUtils.runJasmin(jasminResult,
                "Result: 10");
    }
    @Test
    public void IfsTest(){
        var jasminResult = getJasminResult("control_flow/Ifs.jmm");
        System.out.println(jasminResult.getJasminCode());
        // Assert that the Jasmin code contains the expected instructions
        CpUtils.runJasmin(jasminResult,
                "Result: 1");
    }
}
