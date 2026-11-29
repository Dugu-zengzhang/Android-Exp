package edu.android.experiments.lab2;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class ExpressionEvaluatorTest {
    @Test public void respectsOperatorPrecedence() { assertEquals(14, ExpressionEvaluator.evaluate("2+3×4"), 0.00001); }
    @Test public void handlesParenthesesAndNegatives() { assertEquals(-10, ExpressionEvaluator.evaluate("-(2+3)*2"), 0.00001); }
    @Test public void handlesDecimalsAndDivision() { assertEquals(0.75, ExpressionEvaluator.evaluate("1.5÷2"), 0.00001); }
    @Test(expected = IllegalArgumentException.class) public void rejectsZeroDivisor() { ExpressionEvaluator.evaluate("1/0"); }
    @Test(expected = IllegalArgumentException.class) public void rejectsIncompleteExpression() { ExpressionEvaluator.evaluate("1+"); }
    @Test(expected = IllegalArgumentException.class) public void rejectsTrailingJunk() { ExpressionEvaluator.evaluate("1hello"); }
}
