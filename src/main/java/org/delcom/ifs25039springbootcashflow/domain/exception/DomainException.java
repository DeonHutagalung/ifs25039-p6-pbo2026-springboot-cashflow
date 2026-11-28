package org.delcom.ifs25039springbootcashflow.domain.exception;

/** Checked exception dasar untuk semua kegagalan di lapisan domain / use case. */
public class DomainException extends Exception {

    public DomainException(String message) {
        super(message);
    }

    public DomainException(String message, Throwable cause) {
        super(message, cause);
    }
}
