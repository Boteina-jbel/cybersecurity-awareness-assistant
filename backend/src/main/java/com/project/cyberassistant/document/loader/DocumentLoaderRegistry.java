package com.project.cyberassistant.document.loader;

import com.project.cyberassistant.common.exception.BadRequestException;
import com.project.cyberassistant.document.entity.DocumentFormat;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class DocumentLoaderRegistry {

    private final List<DocumentLoader> loaders;

    public DocumentLoaderRegistry(List<DocumentLoader> loaders) {
        this.loaders = loaders;
    }

    public DocumentLoader getLoader(DocumentFormat format) {
        return loaders.stream()
                .filter(loader -> loader.supports(format))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("No DocumentLoader registered for format: " + format));
    }
}
