package com.letsteam.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Thrown when submitted form data is not valid.
 *
 * <p>The exception carries one message per invalid field, so the JSP can show the
 * message next to the input that caused it.</p>
 */
public class ValidationException extends Exception {

    private final Map<String, String> fieldErrors;

    public ValidationException(Map<String, String> fieldErrors) {
        super("The submitted data is not valid: " + fieldErrors.keySet());
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    /** Field name -> message shown under that input. */
    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
