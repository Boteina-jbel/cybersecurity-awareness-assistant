package com.project.cyberassistant.conversation.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;

import java.util.UUID;

@Entity
@Table(name = "message_citations")
public class MessageCitation {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "message_id", nullable = false)
    private Message message;

    @Column(name = "document_code", nullable = false, length = 64)
    private String documentCode;

    @Column(name = "title", nullable = false, length = 300)
    private String title;

    @Column(name = "organization", nullable = false, length = 160)
    private String organization;

    @Column(name = "original_url", nullable = false, columnDefinition = "TEXT")
    private String originalUrl;

    @Column(name = "page_or_section", length = 160)
    private String pageOrSection;

    @Column(name = "relevance_score", nullable = false)
    private double relevanceScore;

    protected MessageCitation() {
    }

    public MessageCitation(
            String documentCode,
            String title,
            String organization,
            String originalUrl,
            String pageOrSection,
            double relevanceScore
    ) {
        this.id = UUID.randomUUID();
        this.documentCode = documentCode;
        this.title = title;
        this.organization = organization;
        this.originalUrl = originalUrl;
        this.pageOrSection = pageOrSection;
        this.relevanceScore = relevanceScore;
    }

    @PrePersist
    void onCreate() {
        if (this.id == null) {
            this.id = UUID.randomUUID();
        }
    }

    public UUID getId() { return id; }
    public Message getMessage() { return message; }
    public void setMessage(Message message) { this.message = message; }
    public String getDocumentCode() { return documentCode; }
    public String getTitle() { return title; }
    public String getOrganization() { return organization; }
    public String getOriginalUrl() { return originalUrl; }
    public String getPageOrSection() { return pageOrSection; }
    public double getRelevanceScore() { return relevanceScore; }
}
