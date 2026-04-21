package org.example.Service;

import net.objecthunter.exp4j.Expression;
import net.objecthunter.exp4j.ExpressionBuilder;
import org.springframework.stereotype.Service;

@Service
public class ToolExecutorService {

    public String executeWebSearch(String query){
        //just stubbing for demo
        return "Mock search results for: " + query +
                ". Found 3 results about this topic.";
    }

    public String executeCalculator(String expression) {
        try {
            Expression exp = new ExpressionBuilder(expression).build();
            double result = exp.evaluate();

            // Return integer if whole number, otherwise decimal
            if (result == Math.floor(result)) {
                return String.valueOf((int) result);
            }
            return String.valueOf(result);
        } catch (Exception e) {
            return "Error evaluating expression: " + e.getMessage();
        }
    }
}
