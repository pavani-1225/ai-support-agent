package com.pavani.supportangent;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PolicyTools {

    private final PolicyStore policyStore;

    public PolicyTools(PolicyStore policyStore) {
        this.policyStore = policyStore;
    }

    @Tool("Searches the store's policy documents (returns, warranty, shipping, refunds, "
            + "cancellations). Use it for any question about store policies, rules, fees, time "
            + "limits or procedures. Returns the most relevant passages with their source file.")
    public String searchPolicies(@P("The customer's policy question, as a short search query") String question) {
        List<EmbeddingMatch<TextSegment>> matches = policyStore.search(question, 3);
        if (matches.isEmpty()) {
            return "No policy information found.";
        }
        StringBuilder sb = new StringBuilder();
        for (EmbeddingMatch<TextSegment> match : matches) {
            sb.append("[source: ")
                    .append(match.embedded().metadata().getString("source"))
                    .append("]\n")
                    .append(match.embedded().text())
                    .append("\n\n");
        }
        return sb.toString();
    }
}
