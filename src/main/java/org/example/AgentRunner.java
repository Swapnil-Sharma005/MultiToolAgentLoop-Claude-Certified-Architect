package org.example;

import org.example.Model.Message;
import org.example.Service.ClaudeApiService;
import org.example.Service.ToolExecutorService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import javax.script.ScriptException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@SpringBootApplication
public class AgentRunner implements CommandLineRunner {

    @Autowired
    ClaudeApiService claudeApiService;

    @Autowired
    ToolExecutorService toolExecutorService;

    private static final int MAX_ITERATIONS = 20;
    int iterationCount = 0;

    public static void main(String[] args) {
        SpringApplication.run(AgentRunner.class, args);
    }

    @Override
    public void run(String... args) throws ScriptException {
        List<Message> messages = new ArrayList<>();
        Message message = new Message("user", "solve 7*6");
        messages.add(message);

        while(true){

            //safety iteration cap
            if(iterationCount >= MAX_ITERATIONS){
                System.out.println("WARNING : Max iterations reached");
                break;
            }
            iterationCount++;

            //termination loop logic based on stop_reason
            Map<String,Object> response;
            try {
                response = claudeApiService.sendMessage(messages);
            } catch (Exception e) {
                System.err.println("ERROR: Failed to call Claude API: " + e.getMessage());
                e.printStackTrace();
                break;
            }

            // Validate response is not null
            if (response == null) {
                System.err.println("ERROR: Received null response from API");
                break;
            }

            // Check for API error response
            if (response.containsKey("error")) {
                System.err.println("ERROR: API returned error: " + response.get("error"));
                break;
            }

            // Validate stop_reason exists
            if (!response.containsKey("stop_reason")) {
                System.err.println("ERROR: Response missing 'stop_reason' field");
                break;
            }
            String stop_reason = response.get("stop_reason").toString();

            // Validate content exists
            if (!response.containsKey("content") || response.get("content") == null) {
                System.err.println("ERROR: Response missing 'content' field");
                break;
            }
            List<Map<String,Object>> contentList = (List<Map<String, Object>>)response.get("content");

            if (contentList == null || contentList.isEmpty()) {
                System.err.println("ERROR: Content list is null or empty");
                break;
            }

            if(stop_reason.equals("end_turn")){
                // Find and print all text blocks
                for(Map<String,Object> block : contentList) {
                    if(block != null && "text".equals(block.get("type"))) {
                        Object text = block.get("text");
                        if (text != null) {
                            System.out.print(text);
                        }
                    }
                }
                break;
            }

            if(stop_reason.equals("tool_use")){
                // Find the tool_use block (Claude may send text blocks first)
                Map<String,Object> toolUseBlock = null;
                for(Map<String,Object> block : contentList) {
                    if(block != null && "tool_use".equals(block.get("type"))) {
                        toolUseBlock = block;
                        break;
                    }
                }

                if(toolUseBlock != null) {
                    Object nameObj = toolUseBlock.get("name");
                    Object inputObj = toolUseBlock.get("input");
                    Object idObj = toolUseBlock.get("id");

                    if (nameObj == null || inputObj == null || idObj == null) {
                        System.err.println("ERROR: Tool use block missing required fields");
                        continue;
                    }

                    String toolName = nameObj.toString();
                    Map<String,Object> input = (Map<String,Object>)inputObj;
                    String toolResult = "";

                    try {
                        if(toolName.equals("web_search")){
                            Object queryObj = input.get("query");
                            if (queryObj != null) {
                                String query = queryObj.toString();
                                toolResult = toolExecutorService.executeWebSearch(query);
                            }
                        }
                        else if(toolName.equals("calculator")){
                            Object expressionObj = input.get("expression");
                            if (expressionObj != null) {
                                String expression = expressionObj.toString();
                                toolResult = toolExecutorService.executeCalculator(expression);
                            }
                        }
                    } catch (Exception e) {
                        toolResult = "Error executing tool: " + e.getMessage();
                        System.err.println("ERROR executing tool '" + toolName + "': " + e.getMessage());
                    }

                    messages.add(new Message("assistant",contentList));

                    Map<String,Object> toolResultBlock = new HashMap<>();
                    toolResultBlock.put("type", "tool_result");
                    toolResultBlock.put("tool_use_id", idObj);
                    toolResultBlock.put("content", toolResult);
                    messages.add(new Message("user", List.of(toolResultBlock)));
                }
            }
        }
    }
}