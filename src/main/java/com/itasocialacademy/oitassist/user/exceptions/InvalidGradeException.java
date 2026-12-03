package com.itasocialacademy.oitassist.user.exceptions;

import com.itasocialacademy.oitassist.core.enums.ErrorCode;
import com.itasocialacademy.oitassist.core.exceptions.ValidationException;

public class InvalidGradeException extends ValidationException {
    private static final String DEFAULT_MESSAGE = "Participating grade cannot be less than actual grade";

    public InvalidGradeException() {
        super(DEFAULT_MESSAGE, ErrorCode.COMMON_VALIDATION_FAILED);
    }

    public InvalidGradeException(String message) {
        super(message, ErrorCode.COMMON_VALIDATION_FAILED);
    }
}
