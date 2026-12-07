package com.pavani.supportangent;

import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.Result;
import dev.langchain4j.service.tool.ToolArgumentsErrorHandler;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@RestController
public class AgentController {

    private static final Logger log = LoggerFactory.getLogger(AgentController.class);
    private static final int MAX_SESSIONS = 1000;
    private static final int MAX_MESSAGE_LENGTH = 500;

    private final Map<Object, ChatMemory> memories = new ConcurrentHashMap<>();
    private final SupportAssistant assistant;

    public AgentController(OrderTools orderTools, PolicyTools policyTools) {
        ChatModel model = GoogleAiGeminiChatModel.builder()
                .apiKey(System.getenv("GEMINI_API_KEY"))
                .modelName("gemini-3.5-flash-lite")
                .returnThinking(true)
                .sendThinking(true)
                .build();

        this.assistant = AiServices.builder(SupportAssistant.class)
                .chatModel(model)
                .tools(orderTools, policyTools)
                .chatMemoryProvider(id -> {
                    if (memories.size() >= MAX_SESSIONS && !memories.containsKey(id)) {
                        memories.clear(); // crude cap so memory cannot grow without limit
                    }
                    return memories.computeIfAbsent(id, k -> MessageWindowChatMemory.withMaxMessages(20));
                })
                .toolArgumentsErrorHandler(ToolArgumentsErrorHandler.sendExceptionMessageToLlm())
                .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
                .build();
    }

    public Result<String> ask(String sessionId, String message) {
        return assistant.chat(sessionId, message);
    }

    @GetMapping("/agent")
    public ResponseEntity<String> agent(@RequestParam(defaultValue = "default") String sessionId,
                                        @RequestParam String message) {
        if (!sessionId.matches("[A-Za-z0-9_-]{1,64}")) {
            return ResponseEntity.badRequest().body("Invalid session id.");
        }
        if (message.isBlank() || message.length() > MAX_MESSAGE_LENGTH) {
            return ResponseEntity.badRequest()
                    .body("Message must be between 1 and " + MAX_MESSAGE_LENGTH + " characters.");
        }
        try {
            return ResponseEntity.ok(ask(sessionId, message).content());
        } catch (RuntimeException e) {
            log.error("Agent call failed", e);
            return ResponseEntity.status(503)
                    .body("The assistant is temporarily unavailable. Please try again in a minute.");
        }
    }
}