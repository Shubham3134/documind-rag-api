package com.shubham.documind.dto;

import java.util.List;

/**
 * Answer to a question, with the passages it was based on.
 *
 * @param answer    the generated (or extractive) answer
 * @param mode      "generative" when an LLM wrote the answer, "extractive" when no LLM is configured
 * @param sources   passages retrieved from the vector store
 * @param latencyMs time taken to answer, in milliseconds
 */
public record ChatResponse(String answer, String mode, List<SourceChunk> sources, long latencyMs) {
}
