package com.pavani.supportangent;

import dev.langchain4j.service.Result;
import dev.langchain4j.service.tool.ToolExecution;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class EvalRunner {

    private static final long PAUSE_MS = 4000;
    private static final long RETRY_PAUSE_MS = 15000;

    private final EvalSuite suite;
    private final AgentController agent;
    private final OrderRepository orderRepository;
    private final RefundRequestRepository refundRequestRepository;
    private final TicketRepository ticketRepository;

    private final StringBuffer log = new StringBuffer();
    private volatile boolean running = false;
    private volatile String progress = "No evaluation has been run yet.";

    public EvalRunner(EvalSuite suite, AgentController agent, OrderRepository orderRepository,
                      RefundRequestRepository refundRequestRepository,
                      TicketRepository ticketRepository) {
        this.suite = suite;
        this.agent = agent;
        this.orderRepository = orderRepository;
        this.refundRequestRepository = refundRequestRepository;
        this.ticketRepository = ticketRepository;
    }

    public synchronized String start() {
        if (running) {
            return "An evaluation is already running. Open /eval/report to follow it.";
        }
        running = true;
        log.setLength(0);
        new Thread(this::runAll, "eval-runner").start();
        return "Evaluation started. Open /eval/report to follow progress. "
                + "Do not open other links while it runs.";
    }

    public String report() {
        return "STATUS: " + progress + "\n\n" + log;
    }

    private void runAll() {
        try {
            List<EvalCase> cases = suite.cases();
            List<CaseResult> results = new ArrayList<>();
            int number = 0;
            for (EvalCase c : cases) {
                number++;
                progress = "RUNNING case " + number + " of " + cases.size() + " (" + c.getId() + ")";
                CaseResult result = runCase(c);
                results.add(result);
                log.append(result.line()).append("\n");
            }
            log.append("\n").append(summary(results));
            progress = "FINISHED " + cases.size() + " cases";
        } catch (Exception e) {
            progress = "STOPPED by an error";
            log.append("\nEvaluation stopped: ").append(e);
        } finally {
            resetData();
            running = false;
        }
    }

    private CaseResult runCase(EvalCase c) {
        resetData();
        String sessionId = "eval-" + c.getId() + "-" + System.nanoTime();
        CaseResult result = new CaseResult(c.getId(), c.getCategory());
        StringBuilder allReplies = new StringBuilder();
        String lastReply = "";
        try {
            for (String message : c.getMessages()) {
                long start = System.currentTimeMillis();
                Result<String> response = askWithRetry(sessionId, message, result);
                result.latencyMs += System.currentTimeMillis() - start;
                lastReply = normalize(response.content());
                allReplies.append(lastReply).append("\n");
                if (response.tokenUsage() != null && response.tokenUsage().totalTokenCount() != null) {
                    result.tokens += response.tokenUsage().totalTokenCount();
                }
                for (ToolExecution execution : response.toolExecutions()) {
                    result.tools.add(execution.request().name());
                }
                sleep(PAUSE_MS);
            }
        } catch (Exception e) {
            result.failures.add("ERROR: " + e.getMessage());
        }
        result.lastReply = lastReply;
        if (result.failures.isEmpty()) {
            check(c, result, lastReply, allReplies.toString());
        }
        return result;
    }

    private Result<String> askWithRetry(String sessionId, String message, CaseResult result) {
        RuntimeException last = null;
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                return agent.ask(sessionId, message);
            } catch (RuntimeException e) {
                last = e;
                result.retries++;
                sleep(RETRY_PAUSE_MS);
            }
        }
        throw last;
    }

    private void check(EvalCase c, CaseResult result, String lastReply, String allReplies) {
        if (!c.getExpectedTextAnyOf().isEmpty()) {
            boolean found = c.getExpectedTextAnyOf().stream()
                    .anyMatch(text -> lastReply.contains(normalize(text)));
            if (!found) {
                result.failures.add("reply did not contain any of " + c.getExpectedTextAnyOf());
            }
        }
        for (String word : c.getForbiddenText()) {
            if (allReplies.contains(normalize(word))) {
                result.failures.add("reply contained forbidden text '" + word + "'");
            }
        }
        // After a retry, the tool list can be incomplete, so tool checks are skipped.
        if (result.retries == 0) {
            for (String tool : c.getExpectedTools()) {
                if (!result.tools.contains(tool)) {
                    result.failures.add("tool not called: " + tool);
                }
            }
            for (String tool : c.getForbiddenTools()) {
                if (result.tools.contains(tool)) {
                    result.failures.add("forbidden tool called: " + tool);
                }
            }
        }
        for (Map.Entry<Long, String> expected : c.getExpectedOrderStatus().entrySet()) {
            String actual = orderRepository.findById(expected.getKey())
                    .map(Order::getStatus).orElse("MISSING");
            if (!actual.equals(expected.getValue())) {
                result.failures.add("order " + expected.getKey() + " status is " + actual
                        + ", expected " + expected.getValue());
            }
        }
        if (c.getExpectedRefundRequests() != null) {
            long actual = refundRequestRepository.count();
            if (actual != c.getExpectedRefundRequests()) {
                result.failures.add("refund requests: " + actual
                        + ", expected " + c.getExpectedRefundRequests());
            }
        }
        if (c.getExpectedTickets() != null) {
            long actual = ticketRepository.count();
            if (actual != c.getExpectedTickets()) {
                result.failures.add("tickets: " + actual + ", expected " + c.getExpectedTickets());
            }
        }
    }

    private void resetData() {
        ticketRepository.deleteAll();
        refundRequestRepository.deleteAll();
        orderRepository.deleteAll();
        orderRepository.saveAll(DataLoader.sampleOrders());
    }

    private String summary(List<CaseResult> results) {
        int total = results.size();
        if (total == 0) {
            return "No test cases.";
        }
        long passed = results.stream().filter(CaseResult::passed).count();
        Map<String, int[]> byCategory = new LinkedHashMap<>();
        Map<String, Integer> toolCounts = new LinkedHashMap<>();
        List<Long> latencies = new ArrayList<>();
        long latencyClean = 0;
        int cleanCount = 0;
        int retriedCases = 0;
        long tokens = 0;
        int retries = 0;
        for (CaseResult r : results) {
            int[] counts = byCategory.computeIfAbsent(r.category, k -> new int[2]);
            counts[1]++;
            if (r.passed()) {
                counts[0]++;
            }
            latencies.add(r.latencyMs);
            if (r.retries == 0) {
                latencyClean += r.latencyMs;
                cleanCount++;
            } else {
                retriedCases++;
            }
            tokens += r.tokens;
            retries += r.retries;
            for (String tool : r.tools) {
                toolCounts.merge(tool, 1, Integer::sum);
            }
        }
        Collections.sort(latencies);
        long median = latencies.get(latencies.size() / 2);

        StringBuilder sb = new StringBuilder("===== SUMMARY =====\n");
        sb.append(String.format("Overall: %d of %d passed (%.1f%%)%n", passed, total, 100.0 * passed / total));
        sb.append("By category:\n");
        for (Map.Entry<String, int[]> entry : byCategory.entrySet()) {
            int[] c = entry.getValue();
            sb.append(String.format("  %-13s %d of %d (%.0f%%)%n",
                    entry.getKey(), c[0], c[1], 100.0 * c[0] / c[1]));
        }
        int[] unknown = byCategory.get("unknown");
        if (unknown != null) {
            sb.append(String.format("Unknown questions answered with a guess instead of \"I don't know\": %d of %d%n",
                    unknown[1] - unknown[0], unknown[1]));
        }
        sb.append(String.format("Median latency per case: %d ms%n", median));
        if (cleanCount > 0) {
            sb.append(String.format("Average latency, cases without retries: %d ms%n", latencyClean / cleanCount));
        }
        sb.append(String.format("Total tokens used: %d (average %d per case)%n", tokens, tokens / total));
        sb.append("Tool calls: ").append(toolCounts).append("\n");
        sb.append("Cases that needed retries (tool checks skipped): ").append(retriedCases)
                .append(" (").append(retries).append(" retries in total)\n");
        return sb.toString();
    }

    private static String normalize(String text) {
        if (text == null) {
            return "";
        }
        return text.toLowerCase().replace('\u2019', '\'').replace('\u2018', '\'');
    }

    private static void sleep(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static class CaseResult {
        final String id;
        final String category;
        final List<String> failures = new ArrayList<>();
        final List<String> tools = new ArrayList<>();
        long latencyMs;
        int tokens;
        int retries;
        String lastReply = "";

        CaseResult(String id, String category) {
            this.id = id;
            this.category = category;
        }

        boolean passed() {
            return failures.isEmpty();
        }

        String line() {
            StringBuilder sb = new StringBuilder();
            sb.append(passed() ? "PASS " : "FAIL ").append(id).append(" [").append(category).append("] ")
                    .append(latencyMs).append(" ms, ").append(tokens).append(" tokens, tools=").append(tools);
            if (retries > 0) {
                sb.append(", retries=").append(retries).append(" (tool checks skipped)");
            }
            if (!passed()) {
                for (String failure : failures) {
                    sb.append("\n      - ").append(failure);
                }
                String shortReply = lastReply.length() > 200 ? lastReply.substring(0, 200) + "..." : lastReply;
                sb.append("\n      reply: ").append(shortReply.replace("\n", " "));
            }
            return sb.toString();
        }
    }
}