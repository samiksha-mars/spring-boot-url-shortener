package com.example.urlshortener.exception;

public class InvalidUrlException extends RuntimeException {

    public InvalidUrlException(String url) {
        super("'" + url + "' is not a valid http(s) URL");
    }
}
