package com.shubham.documind.exception;

/** Thrown when an uploaded file is not a PDF, TXT or Markdown file. */
public class UnsupportedFileTypeException extends RuntimeException {

    public UnsupportedFileTypeException(String message) {
        super(message);
    }
}
