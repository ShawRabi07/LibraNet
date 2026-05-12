package com.libranet.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class BookNotAvailableException extends RuntimeException {

    public BookNotAvailableException(String bookTitle) {
        super("No copies available for book: " + bookTitle);
    }

    public BookNotAvailableException(String message, boolean custom) {
        super(message);
    }
}
