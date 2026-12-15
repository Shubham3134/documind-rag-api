package com.shubham.documind;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * DocuMind: upload documents and ask questions about them in plain English.
 * Answers are generated with Retrieval-Augmented Generation (RAG).
 */
@SpringBootApplication
public class DocuMindApplication {

    public static void main(String[] args) {
        SpringApplication.run(DocuMindApplication.class, args);
    }
}
