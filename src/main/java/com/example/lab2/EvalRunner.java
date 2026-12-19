package com.example.lab2;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/**
 * Прогон тестового набора: 3 прогона x все вопросы из questions.csv.
 * Запуск: аргумент программы --spring.profiles.active=eval
 * Каждый вопрос уходит обычным POST /ask на собственный сервер.
 */
@Component
@Profile("eval")
public class EvalRunner implements CommandLineRunner {

    private static final int RUNS = 3;

    record Q(String id, String question, String expectedTool, String expectedAnswer) {}

    record Result(Q q, List<ToolCallLog.ToolCall> calls, String answer,
                  boolean toolOk, boolean argOk, boolean answerOk) {
        boolean expectsTool() {
            return !q.expectedTool().equals("none");
        }
    }

    private final ToolCallLog callLog;
    private final ConfigurableApplicationContext ctx;
    private final RestClient http = RestClient.create();

    @Value("${server.port:8080}")
    private int port;

    public EvalRunner(ToolCallLog callLog, ConfigurableApplicationContext ctx) {
        this.callLog = callLog;
        this.ctx = ctx;
    }

    @Override
    public void run(String... args) throws Exception {
        List<Q> questions = load();
        Files.createDirectories(Path.of("eval-results"));
        List<String> summary = new ArrayList<>();
        List<Double> toolRates = new ArrayList<>();

        for (int run = 1; run <= RUNS; run++) {
            List<Result> results = new ArrayList<>();
            for (Q q : questions) {
                results.add(ask(q));
            }
            save(run, results);
            toolRates.add(report(run, results, summary));
        }

        double spread = toolRates.stream().mapToDouble(d -> d).max().orElse(0)
                - toolRates.stream().mapToDouble(d -> d).min().orElse(0);
        summary.add(String.format(Locale.US, "Разброс %% выбора тула между прогонами: %.1f п.п.", spread));
        summary.forEach(System.out::println);
        Files.write(Path.of("eval-results", "summary.txt"), summary, StandardCharsets.UTF_8);

        System.exit(SpringApplication.exit(ctx));
    }

    private Result ask(Q q) {
        callLog.clear();
        String answer;
        try {
            AskResponse r = http.post()
                    .uri("http://localhost:" + port + "/ask")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new AskRequest(q.question()))
                    .retrieve()
                    .body(AskResponse.class);
            answer = (r == null || r.answer() == null) ? "" : r.answer();
        } catch (Exception e) {
            answer = "ERROR: " + e.getMessage();
        }
        List<ToolCallLog.ToolCall> calls = callLog.snapshot();

        boolean expectsTool = !q.expectedTool().equals("none");
        boolean toolOk = expectsTool
                ? !calls.isEmpty() && calls.get(0).tool().equals(q.expectedTool())
                : calls.isEmpty();
        boolean argOk = false;
        if (expectsTool && toolOk) {
            ToolCallLog.ToolCall c = calls.get(0);
            argOk = c.matched() && (c.tool().equals("check_stock")
                    || q.question().toLowerCase().contains(String.valueOf(c.arg()).trim().toLowerCase()));
        }
        boolean answerOk = false;
        String lower = answer.toLowerCase();
        for (String alt : q.expectedAnswer().split("\\|")) {
            if (!alt.isBlank() && lower.contains(alt.trim().toLowerCase())) {
                answerOk = true;
                break;
            }
        }
        return new Result(q, calls, answer, toolOk, argOk, answerOk);
    }

    private double report(int run, List<Result> rs, List<String> summary) {
        long needTool = rs.stream().filter(Result::expectsTool).count();
        long toolHit = rs.stream().filter(r -> r.expectsTool() && r.toolOk()).count();
        long noTool = rs.size() - needTool;
        long noToolOk = rs.stream().filter(r -> !r.expectsTool() && r.toolOk()).count();
        long answerOk = rs.stream().filter(Result::answerOk).count();
        long madeUp = rs.stream().filter(r -> r.expectsTool() && r.calls().isEmpty()).count();
        long wrongArg = rs.stream().filter(r -> r.expectsTool() && r.toolOk() && !r.argOk()).count();
        double toolRate = 100.0 * toolHit / needTool;

        summary.add("=== Прогон " + run + " ===");
        summary.add(String.format(Locale.US, "Правильный тул: %d/%d = %.1f%%", toolHit, needTool, toolRate));
        summary.add(String.format(Locale.US, "Корректно БЕЗ тула: %d/%d = %.1f%%", noToolOk, noTool,
                100.0 * noToolOk / noTool));
        summary.add(String.format(Locale.US, "Верные ответы: %d/%d = %.1f%%", answerOk, rs.size(),
                100.0 * answerOk / rs.size()));
        summary.add("Выдумала вместо вызова тула: " + madeUp);
        summary.add("Тул вызван с неверным аргументом: " + wrongArg);
        return toolRate;
    }

    private void save(int run, List<Result> rs) throws Exception {
        List<String> lines = new ArrayList<>();
        lines.add("id;question;expected_tool;called_tools;answer;expected_answer;tool_ok;answer_ok");
        for (Result r : rs) {
            String called = r.calls().isEmpty() ? "none"
                    : r.calls().stream().map(c -> c.tool() + "(" + c.arg() + ")").collect(Collectors.joining(", "));
            lines.add(String.join(";", r.q().id(), clean(r.q().question()), r.q().expectedTool(),
                    clean(called), clean(r.answer()), clean(r.q().expectedAnswer()),
                    String.valueOf(r.toolOk()), String.valueOf(r.answerOk())));
        }
        Files.write(Path.of("eval-results", "run-" + run + ".csv"), lines, StandardCharsets.UTF_8);
    }

    private static String clean(String s) {
        return s == null ? "" : s.replace("\r", " ").replace("\n", " ").replace(";", ",");
    }

    private List<Q> load() throws Exception {
        List<Q> list = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(
                new ClassPathResource("questions.csv").getInputStream(), StandardCharsets.UTF_8))) {
            String line = br.readLine(); // заголовок
            while ((line = br.readLine()) != null) {
                if (line.isBlank()) {
                    continue;
                }
                String[] p = line.split(";", 4);
                list.add(new Q(p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim()));
            }
        }
        return list;
    }
}