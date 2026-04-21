package org.example.Service;

import jakarta.annotation.PostConstruct;
import org.example.Model.Message;
import org.example.Model.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ClaudeApiService {

    @Value("${claude.api.key}")
    private String apiKey;

    @Autowired
    private RestTemplate restTemplate;

    private Tool webSearchTool;
    private Tool calculatorTool;

    @PostConstruct
    public void init() {
        this.webSearchTool = new Tool("web_search",
                "Search the query on the web",
                buildWebSearchSchema());
        this.calculatorTool = new Tool("calculator",
                "Solve the math expression",
                buildCalculatorSchema());
    }

    private Map<String, Object> buildWebSearchSchema() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");
        Map<String, Object> properties = new HashMap<>();
        Map<String, Object> queryProp = new HashMap<>();
        queryProp.put("type", "string");
        queryProp.put("description", "The search query to look up");
        properties.put("query", queryProp);
        schema.put("properties", properties);
        schema.put("required", List.of("query"));
        return schema;
    }

    private Map<String, Object> buildCalculatorSchema() {
        Map<String, Object> schema = new HashMap<>();
        schema.put("type", "object");
        Map<String, Object> properties = new HashMap<>();
        Map<String, Object> expressionProp = new HashMap<>();
        expressionProp.put("type", "string");
        expressionProp.put("description", "Math expression to evaluate e.g. 2+2");
        properties.put("expression", expressionProp);
        schema.put("properties", properties);
        schema.put("required", List.of("expression"));
        return schema;
    }

    public Map<String, Object> sendMessage(List<Message> messages) {
        Map<String, Object> requestBody = new HashMap<>();
        requestBody.put("model", "claude-sonnet-4-20250514");
        requestBody.put("max_tokens", 1000);
        List<Tool> tools = new ArrayList<>();
        tools.add(webSearchTool);
        tools.add(calculatorTool);
        requestBody.put("tools", tools);
        requestBody.put("messages", messages);

        HttpHeaders headers = new HttpHeaders();
        headers.set("x-api-key", apiKey);
        headers.set("anthropic-version", "2023-06-01");
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<Map<String, Object>> requestEntity = new HttpEntity<>(requestBody, headers);

        Map<String, Object> response = restTemplate.postForObject("https://api.anthropic.com/v1/messages", requestEntity, Map.class);
        return response;
    }
}
