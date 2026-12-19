package com.example.lab2;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.stereotype.Component;

/** Журнал вызовов тулов */
@Component
public class ToolCallLog {

    public record ToolCall(String tool, String arg, boolean matched) {}

    private final List<ToolCall> calls = new CopyOnWriteArrayList<>();

    public void add(String tool, String arg, boolean matched) {
        calls.add(new ToolCall(tool, arg, matched));
        System.out.println(">>> TOOL " + tool + "(" + arg + ") matched=" + matched);
    }

    public void clear() {
        calls.clear();
    }

    public List<ToolCall> snapshot() {
        return new ArrayList<>(calls);
    }
}