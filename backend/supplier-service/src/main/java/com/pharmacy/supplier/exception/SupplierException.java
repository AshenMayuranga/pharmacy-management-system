package com.pharmacy.supplier.exception;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.UNPROCESSABLE_ENTITY)
public class SupplierException extends RuntimeException {
    public SupplierException(String message) {
        super(message);
    }
}
