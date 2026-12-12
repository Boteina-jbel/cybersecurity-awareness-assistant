package com.project.cyberassistant.rag.service;

/**
 * Abstraction over LLM text generation (DIP) enabling clean unit testing and provider swapping.
 */
public interface RagLlmClient {

    String generate(String systemPrompt, String userPrompt);
}
