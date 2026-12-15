package com.shubham.documind.dto;

import java.time.Instant;

/**
 * Details of an indexed document.
 *
 * @param id         generated document id
 * @param fileName   original file name
 * @param chunks     number of text chunks stored in the vector store
 * @param characters number of characters extracted from the file
 * @param uploadedAt upload time
 */
public record DocumentInfo(String id, String fileName, int chunks, int characters, Instant uploadedAt) {
}
