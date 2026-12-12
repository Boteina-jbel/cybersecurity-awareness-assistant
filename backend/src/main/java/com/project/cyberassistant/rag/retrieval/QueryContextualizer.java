package com.project.cyberassistant.rag.retrieval;

import com.project.cyberassistant.conversation.entity.Message;
import com.project.cyberassistant.conversation.entity.MessageRole;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.regex.Pattern;

/**
 * Rewrites short or pronoun-dependent follow-up questions (e.g., "How can I protect myself against it?")
 * using the most recent user question so ChromaDB semantic retrieval finds the right topic.
 */
@Component
public class QueryContextualizer {

    private static final Pattern FOLLOW_UP_PRONOUNS = Pattern.compile(
            "(?i)\\b(it|its|this|that|them|they|these|those|such attacks?|en|celui-ci|celle-ci|cela|ça|s'en|contre ça|les)\\b"
    );

    public String contextualize(String currentQuestion, List<Message> recentHistory) {
        if (currentQuestion == null || currentQuestion.isBlank()) {
            return "";
        }
        if (recentHistory == null || recentHistory.isEmpty()) {
            return currentQuestion.trim();
        }

        boolean looksLikeFollowUp = currentQuestion.trim().length() < 90
                && FOLLOW_UP_PRONOUNS.matcher(currentQuestion).find();

        if (!looksLikeFollowUp) {
            return currentQuestion.trim();
        }

        // Find the most recent previous USER message as topic anchor
        String lastUserTopic = null;
        for (int i = recentHistory.size() - 1; i >= 0; i--) {
            Message msg = recentHistory.get(i);
            if (msg.getRole() == MessageRole.USER && msg.getContent() != null && !msg.getContent().isBlank()) {
                lastUserTopic = msg.getContent().trim();
                break;
            }
        }

        if (lastUserTopic == null) {
            return currentQuestion.trim();
        }
        if (lastUserTopic.length() > 220) {
            lastUserTopic = lastUserTopic.substring(0, 220);
        }
        return lastUserTopic + " — Follow-up: " + currentQuestion.trim();
    }
}
