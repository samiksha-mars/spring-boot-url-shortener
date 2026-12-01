package com.example.urlshortener.exception;

public class InvalidUrlException extends RuntimeException {

    public InvalidUrlException(String url) {
        this(url, "is not a valid http(s) URL");
    }

    public InvalidUrlException(String url, String reason) {
        super("'" + url + "' " + reason);
    }
}
