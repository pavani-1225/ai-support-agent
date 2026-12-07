package com.pavani.supportangent;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PolicySearchController {

    private final PolicyStore policyStore;

    public PolicySearchController(PolicyStore policyStore) {
        this.policyStore = policyStore;
    }

    @GetMapping("/policy-search")
    public String search(@RequestParam String q) {
        StringBuilder sb = new StringBuilder();
        for (EmbeddingMatch<TextSegment> match : policyStore.search(q, 3)) {
            sb.append(String.format("score=%.3f | source=%s%n%s%n%n",
                    match.score(),
                    match.embedded().metadata().getString("source"),
                    match.embedded().text()));
        }
        return sb.length() == 0 ? "No matches" : sb.toString();
    }
}