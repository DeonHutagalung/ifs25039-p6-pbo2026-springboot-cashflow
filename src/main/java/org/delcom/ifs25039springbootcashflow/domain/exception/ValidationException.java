package org.delcom.ifs25039springbootcashflow.domain.exception;

/** Validasi input / aturan bisnis gagal. */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message);
    }
}
