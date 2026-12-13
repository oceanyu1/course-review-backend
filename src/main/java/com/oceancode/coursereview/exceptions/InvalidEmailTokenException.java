package com.oceancode.coursereview.exceptions;

public class InvalidEmailTokenException extends BaseException {
    public InvalidEmailTokenException() {
        super("This link is invalid or has expired. Please request a new one.");
    }
}
