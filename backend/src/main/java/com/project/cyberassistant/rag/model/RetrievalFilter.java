package com.project.cyberassistant.rag.model;

import com.project.cyberassistant.document.entity.DocumentCategory;

public record RetrievalFilter(
        DocumentCategory category,
        String language
) {
    public static RetrievalFilter none() {
        return new RetrievalFilter(null, null);
    }
}
