package com.smartinvest.exception;

public class InvestorProfileNotFoundException extends RuntimeException {

    public InvestorProfileNotFoundException(String message) {
        super(message);
    }
}