package com.project.cyberassistant;

import com.project.cyberassistant.conversation.entity.Conversation;
import com.project.cyberassistant.conversation.entity.Message;
import com.project.cyberassistant.conversation.entity.MessageCitation;
import com.project.cyberassistant.conversation.entity.MessageRole;
import com.project.cyberassistant.conversation.repository.ConversationRepository;
import com.project.cyberassistant.conversation.repository.MessageRepository;
import com.project.cyberassistant.document.entity.DocumentCategory;
import com.project.cyberassistant.document.entity.DocumentFormat;
import com.project.cyberassistant.document.entity.IngestionStatus;
import com.project.cyberassistant.document.entity.KnowledgeDocument;
import com.project.cyberassistant.document.repository.KnowledgeDocumentRepository;
import com.project.cyberassistant.feedback.entity.Feedback;
import com.project.cyberassistant.feedback.entity.FeedbackRating;
import com.project.cyberassistant.feedback.repository.FeedbackRepository;
import com.project.cyberassistant.user.entity.Role;
import com.project.cyberassistant.user.entity.User;
import com.project.cyberassistant.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
class CyberAssistantPhase5PersistenceTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ConversationRepository conversationRepository;

    @Autowired
    private MessageRepository messageRepository;

    @Autowired
    private FeedbackRepository feedbackRepository;

    @Autowired
    private KnowledgeDocumentRepository knowledgeDocumentRepository;

    @Test
    void flywaySchemaAndJpaEntitiesPersistAndCascadeCorrectly() {
        User user = userRepository.save(
                new User("Amina Benali", "amina@example.edu", "$2a$10$hashed", Role.ROLE_USER, "fr")
        );

        Conversation conversation = conversationRepository.save(
                new Conversation(user, "Understanding Phishing", "en")
        );

        Message assistantMsg = new Message(
                conversation,
                MessageRole.ASSISTANT,
                "Phishing uses social engineering to steal credentials.",
                true,
                "gemini-2.5-flash"
        );
        assistantMsg.addCitation(new MessageCitation(
                "PHISH-001",
                "Phishing Guidance: Stopping the Attack Cycle at Phase One",
                "CISA",
                "https://www.cisa.gov/resources-tools/resources/phishing-guidance-stopping-attack-cycle-phase-one",
                "Page 4",
                0.89
        ));
        messageRepository.saveAndFlush(assistantMsg);

        feedbackRepository.saveAndFlush(
                new Feedback(user, assistantMsg, FeedbackRating.HELPFUL, "Clear and well cited.")
        );

        List<Message> loaded = messageRepository.findByConversationIdOrderByCreatedAtAsc(conversation.getId());
        assertThat(loaded).hasSize(1);
        assertThat(loaded.getFirst().getCitations()).hasSize(1);
        assertThat(loaded.getFirst().getCitations().getFirst().getDocumentCode()).isEqualTo("PHISH-001");
        assertThat(feedbackRepository.countByRating(FeedbackRating.HELPFUL)).isEqualTo(1L);
    }

    @Test
    void knowledgeDocumentRepositoryTracksChunkCountsAndCategories() {
        KnowledgeDocument doc = new KnowledgeDocument(
                "AUTH-001",
                "NIST SP 800-63B-4",
                "NIST",
                DocumentCategory.PASSWORDS_AUTHENTICATION,
                DocumentFormat.PDF,
                "en",
                "https://nvlpubs.nist.gov/nistpubs/SpecialPublications/NIST.SP.800-63B-4.pdf",
                "passwords-authentication/nist-sp-800-63b-4-digital-identity-authentication.pdf",
                "2025-07-31",
                "Public Domain",
                "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef",
                993734L,
                false
        );
        doc.setStatus(IngestionStatus.INDEXED);
        doc.setChunkCount(42);
        doc.setEmbeddingModel("gemini-embedding-001");
        doc.setEmbeddingDimensions(768);
        knowledgeDocumentRepository.saveAndFlush(doc);

        assertThat(knowledgeDocumentRepository.findByDocumentCode("AUTH-001")).isPresent();
        assertThat(knowledgeDocumentRepository.sumIndexedChunkCount()).isEqualTo(42L);
    }
}
