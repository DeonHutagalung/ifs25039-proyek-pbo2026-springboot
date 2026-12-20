package org.delcom.ifs25039springbootjam.domain.exception;

/** Validasi input atau aturan bisnis domain gagal. */
public class ValidationException extends DomainException {

    public ValidationException(String message) {
        super(message);
    }
}
