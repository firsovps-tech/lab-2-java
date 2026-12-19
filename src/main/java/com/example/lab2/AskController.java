package com.example.lab2;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

record AskRequest(String question) {}

record AskResponse(String answer) {}

@RestController
public class AskController {

    private final ChatClient chatClient;

    public AskController(ChatClient chatClient) {
        this.chatClient = chatClient;
    }

    @PostMapping("/ask")
    public AskResponse ask(@RequestBody AskRequest req) {
        String answer = chatClient.prompt().user(req.question()).call().content();
        return new AskResponse(answer);
    }
}