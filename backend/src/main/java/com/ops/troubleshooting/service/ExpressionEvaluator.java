package com.ops.troubleshooting.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.StandardEvaluationContext;

import java.util.Map;

@Slf4j
public class ExpressionEvaluator {

    private static final ExpressionParser parser = new SpelExpressionParser();

    public static Object evaluate(String expression, Map<String, Object> context) {
        try {
            StandardEvaluationContext evalContext = new StandardEvaluationContext();

            // Add all context variables
            if (context != null) {
                context.forEach(evalContext::setVariable);
            }

            // Parse and evaluate
            Expression exp = parser.parseExpression(expression);
            return exp.getValue(evalContext);
        } catch (Exception e) {
            log.error("Expression evaluation failed: {}", expression, e);
            throw e;
        }
    }

    public static boolean evaluateAsBoolean(String expression, Map<String, Object> context) {
        Object result = evaluate(expression, context);
        if (result instanceof Boolean) {
            return (Boolean) result;
        }
        return result != null;
    }

    public static String evaluateAsString(String expression, Map<String, Object> context) {
        Object result = evaluate(expression, context);
        return result != null ? result.toString() : null;
    }

    public static Number evaluateAsNumber(String expression, Map<String, Object> context) {
        Object result = evaluate(expression, context);
        if (result instanceof Number) {
            return (Number) result;
        }
        return null;
    }
}
