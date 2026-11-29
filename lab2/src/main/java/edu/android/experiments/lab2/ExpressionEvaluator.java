package edu.android.experiments.lab2;

/** A small arithmetic parser; never evaluates code or JavaScript supplied by users. */
final class ExpressionEvaluator {
    private final String source;
    private int offset;

    private ExpressionEvaluator(String source) {
        this.source = source.replaceAll("\\s+", "").replace('×', '*').replace('÷', '/');
    }

    static double evaluate(String text) {
        if (text.length() > 200) throw new IllegalArgumentException("表达式过长");
        ExpressionEvaluator parser = new ExpressionEvaluator(text);
        double value = parser.sum();
        if (parser.offset != parser.source.length() || !Double.isFinite(value)) {
            throw new IllegalArgumentException("请输入有效的算式");
        }
        return value;
    }

    private double sum() {
        double result = product();
        while (offset < source.length()) {
            if (consume('+')) result += product();
            else if (consume('-')) result -= product();
            else break;
        }
        return result;
    }

    private double product() {
        double result = number();
        while (offset < source.length()) {
            if (consume('*')) result *= number();
            else if (consume('/')) {
                double divisor = number();
                if (divisor == 0) throw new IllegalArgumentException("除数不能为 0");
                result /= divisor;
            } else break;
        }
        return result;
    }

    private double number() {
        if (consume('+')) return number();
        if (consume('-')) return -number();
        if (consume('(')) {
            double value = sum();
            if (!consume(')')) throw new IllegalArgumentException("括号不匹配");
            return value;
        }
        int start = offset;
        while (offset < source.length() &&
                (Character.isDigit(source.charAt(offset)) || source.charAt(offset) == '.')) offset++;
        try { return Double.parseDouble(source.substring(start, offset)); }
        catch (NumberFormatException error) { throw new IllegalArgumentException("请输入有效的数字或算式"); }
    }

    private boolean consume(char token) {
        if (offset < source.length() && source.charAt(offset) == token) { offset++; return true; }
        return false;
    }
}
