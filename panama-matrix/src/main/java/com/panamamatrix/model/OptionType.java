package com.panamamatrix.model;

/**
 * Enumeration representing the type of European option.
 *
 * An enum (enumeration) is a special Java type that defines a fixed set of constants.
 * Unlike regular classes, enums provide type safety - you can only use CALL or PUT,
 * not arbitrary strings like "call" or "Call" or "CALL_OPTION".
 *
 * Benefits of using enum over String:
 * 1. Compile-time checking - typo in OptionType.CALL won't compile
 * 2. IDE autocomplete support
 * 3. Can add behavior (methods) to each constant
 * 4. Singleton instances - only one CALL and one PUT exist in memory
 */
public enum OptionType {
    /**
     * European Call Option - gives the holder the right to BUY the underlying asset
     * at the strike price on the expiration date.
     * Payoff = max(ST - K, 0)
     */
    CALL,

    /**
     * European Put Option - gives the holder the right to SELL the underlying asset
     * at the strike price on the expiration date.
     * Payoff = max(K - ST, 0)
     */
    PUT;

    /**
     * Checks if this option type is a Call option.
     * @return true if CALL, false if PUT
     */
    public boolean isCall() {
        return this == CALL;
    }

    /**
     * Checks if this option type is a Put option.
     * @return true if PUT, false if CALL
     */
    public boolean isPut() {
        return this == PUT;
    }

    /**
     * Parses a string to OptionType, case-insensitive.
     * @param value the string to parse ("CALL", "call", "Call", "PUT", "put", "Put")
     * @return the corresponding OptionType
     * @throws IllegalArgumentException if the string is not a valid option type
     */
    public static OptionType fromString(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Option type cannot be null");
        }
        try {
            return OptionType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                "Invalid option type: '" + value + "'. Valid values are: CALL, PUT");
        }
    }
}