package com.shubham.documind.dto;

/**
 * One retrieved passage.
 *
 * @param fileName name of the document the passage came from
 * @param text     the passage text
 * @param score    cosine-similarity relevance score (0 to 1)
 */
public record SourceChunk(String fileName, String text, double score) {
}
