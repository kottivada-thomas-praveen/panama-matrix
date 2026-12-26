package com.panamamatrix.exception;

/**
 * Custom exception thrown when pricing input validation fails.
 *
 * WHY CREATE CUSTOM EXCEPTIONS?
 *
 * 1. SEMANTIC MEANING: InvalidPricingInputException tells you exactly what went wrong
 *    (invalid input for pricing) vs a generic IllegalArgumentException.
 *
 * 2. CATCH SPECIFICALLY: Callers can catch InvalidPricingInputException separately
 *    from other runtime exceptions, allowing different handling.
 *
 * 3. EXTENSIBILITY: Can add fields like invalid field name, invalid value, etc.
 *
 * 4. DOCUMENTATION: The exception class itself documents what can go wrong.
 *
 * 5. HIERARCHY: Extends IllegalArgumentException (unchecked), so callers don't
 *    HAVE to catch it, but CAN if they want to.
 */
public class InvalidPricingInputException extends IllegalArgumentException {

    /**
     * The name of the field that failed validation (e.g., "volatility", "stockPrice").
     * Null if the error is general (not field-specific).
     */
    private final String fieldName;

    /**
     * The invalid value that was provided (if applicable).
     */
    private final Object invalidValue;

    /**
     * Creates an exception with just a message.
     * @param message human-readable error description
     */
    public InvalidPricingInputException(String message) {
        super(message);
        this.fieldName = null;
        this.invalidValue = null;
    }

    /**
     * Creates an exception with message and field information.
     * @param message human-readable error description
     * @param fieldName the name of the invalid field
     * @param invalidValue the value that was rejected
     */
    public InvalidPricingInputException(String message, String fieldName, Object invalidValue) {
        super(message);
        this.fieldName = fieldName;
        this.invalidValue = invalidValue;
    }

    /**
     * Creates an exception with message and cause (for wrapping other exceptions).
     * @param message human-readable error description
     * @param cause the underlying exception that caused this one
     */
    public InvalidPricingInputException(String message, Throwable cause) {
        super(message, cause);
        this.fieldName = null;
        this.invalidValue = null;
    }

    /**
     * Gets the name of the field that failed validation.
     * @return field name, or null if not field-specific
     */
    public String getFieldName() {
        return fieldName;
    }

    /**
     * Gets the invalid value that was provided.
     * @return the invalid value, or null if not available
     */
    public Object getInvalidValue() {
        return invalidValue;
    }

    @Override
    public String toString() {
        if (fieldName != null && invalidValue != null) {
            return "InvalidPricingInputException: " + getMessage()
                + " (field: " + fieldName + ", value: " + invalidValue + ")";
        }
        return "InvalidPricingInputException: " + getMessage();
    }
}