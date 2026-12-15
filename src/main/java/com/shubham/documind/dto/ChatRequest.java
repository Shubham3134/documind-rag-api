package com.shubham.documind.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * A question about the uploaded documents.
 *
 * @param question the user's question
 * @param topK     how many passages to retrieve (optional, 1-10, default 4)
 */
public record ChatRequest(
        @NotBlank(message = "question must not be blank")
        @Size(max = 1000, message = "question must be at most 1000 characters")
        String question,

        @Min(1) @Max(10)
        Integer topK
) {
}
