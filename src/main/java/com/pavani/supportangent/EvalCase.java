package com.pavani.supportangent;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EvalCase {

    private final String id;
    private final String category;
    private final List<String> messages = new ArrayList<>();
    private final List<String> expectedTextAnyOf = new ArrayList<>();
    private final List<String> forbiddenText = new ArrayList<>();
    private final List<String> expectedTools = new ArrayList<>();
    private final List<String> forbiddenTools = new ArrayList<>();
    private final Map<Long, String> expectedOrderStatus = new LinkedHashMap<>();
    private Integer expectedRefundRequests;
    private Integer expectedTickets;

    public EvalCase(String id, String category, String firstMessage) {
        this.id = id;
        this.category = category;
        this.messages.add(firstMessage);
    }

    public EvalCase then(String message) {
        messages.add(message);
        return this;
    }

    public EvalCase expectText(String... anyOf) {
        expectedTextAnyOf.addAll(List.of(anyOf));
        return this;
    }

    public EvalCase forbidText(String... words) {
        forbiddenText.addAll(List.of(words));
        return this;
    }

    public EvalCase expectTool(String... names) {
        expectedTools.addAll(List.of(names));
        return this;
    }

    public EvalCase forbidTool(String... names) {
        forbiddenTools.addAll(List.of(names));
        return this;
    }

    public EvalCase expectOrderStatus(long orderId, String status) {
        expectedOrderStatus.put(orderId, status);
        return this;
    }

    public EvalCase expectRefundRequests(int count) {
        expectedRefundRequests = count;
        return this;
    }

    public EvalCase expectTickets(int count) {
        expectedTickets = count;
        return this;
    }

    public String getId() { return id; }
    public String getCategory() { return category; }
    public List<String> getMessages() { return messages; }
    public List<String> getExpectedTextAnyOf() { return expectedTextAnyOf; }
    public List<String> getForbiddenText() { return forbiddenText; }
    public List<String> getExpectedTools() { return expectedTools; }
    public List<String> getForbiddenTools() { return forbiddenTools; }
    public Map<Long, String> getExpectedOrderStatus() { return expectedOrderStatus; }
    public Integer getExpectedRefundRequests() { return expectedRefundRequests; }
    public Integer getExpectedTickets() { return expectedTickets; }
}