package com.panamamatrix.model;

/**
 * Represents the result of a Black-Scholes Greeks calculation.
 *
 * This class follows the same immutable, record-like pattern as {@link PricingResult}:
 *
 * 1. IMMUTABILITY: All fields are final and set only in the constructor.
 *    Once created, an OptionGreeks cannot be modified - this makes it
 *    thread-safe and easy to reason about.
 *
 * 2. RECORD-LIKE PATTERN: Pure data carrier with getters, equals, hashCode, toString.
 *
 * 3. THREAD-SAFETY: Immutable objects are inherently thread-safe.
 *
 * GREEKS DEFINITIONS (European options, no dividends):
 * - DELTA: rate of change of option price with respect to the underlying price.
 *   CALL delta = N(d1) in [0, 1]; PUT delta = N(d1) - 1 in [-1, 0].
 * - GAMMA: rate of change of delta with respect to the underlying price.
 *   Identical for CALL and PUT; always non-negative.
 * - THETA: rate of change of option price with respect to time (annual).
 * - VEGA: rate of change of option price with respect to volatility (per 1% vol change).
 *   Identical for CALL and PUT; always non-negative.
 *
 * Note: Gamma and Vega are mathematically identical for a call and a put with the same
 * parameters, so a single value is stored for each and associated with the
 * option type only for context.
 */
public final class OptionGreeks {

    // All fields are final - immutable after construction
    private final double delta;           // Option delta (dimensionless)
    private final double gamma;           // Option gamma (dimensionless, 1/price unit)
    private final double theta;           // Option theta (price/year)
    private final double vega;            // Option vega (price per 1% vol change)
    private final OptionType optionType;  // CALL or PUT

    /**
     * Private constructor - use the static factory method {@link #of}.
     */
    private OptionGreeks(double delta, double gamma, double theta, double vega, OptionType optionType) {
        this.delta = delta;
        this.gamma = gamma;
        this.theta = theta;
        this.vega = vega;
        this.optionType = optionType;
    }

    // ==================== GETTERS ====================

    /**
     * Gets the option delta.
     *
     * @return delta value (CALL: between 0 and 1; PUT: between -1 and 0)
     */
    public double getDelta() {
        return delta;
    }

    /**
     * Gets the option gamma.
     *
     * @return gamma value (non-negative; may be {@link Double#POSITIVE_INFINITY}
     *         in the degenerate limit as volatility or time-to-maturity tends to zero)
     */
    public double getGamma() {
        return gamma;
    }

    /**
     * Gets the option theta (annual).
     *
     * @return theta value (price change per year; negative for most options,
     *         positive for some deep ITM puts)
     */
    public double getTheta() {
        return theta;
    }

    /**
     * Gets the option vega (per 1 percentage point change in volatility).
     *
     * @return vega value (price change per 1% vol change; always non-negative,
     *         identical for CALL and PUT)
     */
    public double getVega() {
        return vega;
    }

    /**
     * Gets the option type this Greeks result was computed for.
     *
     * @return CALL or PUT
     */
    public OptionType getOptionType() {
        return optionType;
    }

    // ==================== STATIC FACTORY METHODS ====================

    /**
     * Creates an immutable OptionGreeks instance after validating the values.
     *
     * @param delta option delta (must not be NaN)
     * @param gamma option gamma (must not be NaN; must be non-negative)
     * @param optionType CALL or PUT (must not be null)
     * @return new immutable OptionGreeks instance
     * @throws IllegalArgumentException if any value is invalid
     * @deprecated Use {@link #of(double, double, double, double, OptionType)} with theta and vega for full Greeks
     */
    @Deprecated
    public static OptionGreeks of(double delta, double gamma, OptionType optionType) {
        return of(delta, gamma, 0.0, 0.0, optionType);
    }

    /**
     * Creates an immutable OptionGreeks instance after validating the values.
     *
     * @param delta option delta (must not be NaN)
     * @param gamma option gamma (must not be NaN; must be non-negative)
     * @param theta option theta (must not be NaN; annual price decay)
     * @param optionType CALL or PUT (must not be null)
     * @return new immutable OptionGreeks instance
     * @throws IllegalArgumentException if any value is invalid
     * @deprecated Use {@link #of(double, double, double, double, OptionType)} with vega for full Greeks
     */
    @Deprecated
    public static OptionGreeks of(double delta, double gamma, double theta, OptionType optionType) {
        return of(delta, gamma, theta, 0.0, optionType);
    }

    /**
     * Creates an immutable OptionGreeks instance after validating the values.
     *
     * @param delta option delta (must not be NaN)
     * @param gamma option gamma (must not be NaN; must be non-negative)
     * @param theta option theta (must not be NaN; annual price decay)
     * @param vega option vega (must not be NaN; must be non-negative; price per 1% vol change)
     * @param optionType CALL or PUT (must not be null)
     * @return new immutable OptionGreeks instance
     * @throws IllegalArgumentException if any value is invalid
     */
    public static OptionGreeks of(double delta, double gamma, double theta, double vega, OptionType optionType) {
        if (Double.isNaN(delta)) {
            throw new IllegalArgumentException("Delta must be a valid number");
        }
        if (Double.isNaN(gamma)) {
            throw new IllegalArgumentException("Gamma must be a valid number");
        }
        if (gamma < 0.0) {
            throw new IllegalArgumentException("Gamma must be non-negative");
        }
        if (Double.isNaN(theta)) {
            throw new IllegalArgumentException("Theta must be a valid number");
        }
        if (Double.isNaN(vega)) {
            throw new IllegalArgumentException("Vega must be a valid number");
        }
        if (vega < 0.0) {
            throw new IllegalArgumentException("Vega must be non-negative");
        }
        if (optionType == null) {
            throw new IllegalArgumentException("Option type cannot be null");
        }
        return new OptionGreeks(delta, gamma, theta, vega, optionType);
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Gets a human-readable summary of the Greeks result.
     *
     * @return formatted string
     */
    public String getSummary() {
        return String.format("Delta: %.4f | Gamma: %.6f | Theta: %.4f/yr | Vega: %.6f | Type: %s", delta, gamma, theta, vega, optionType);
    }

    // ==================== OBJECT METHODS ====================

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        OptionGreeks that = (OptionGreeks) obj;
        return Double.compare(that.delta, delta) == 0 &&
               Double.compare(that.gamma, gamma) == 0 &&
               Double.compare(that.theta, theta) == 0 &&
               Double.compare(that.vega, vega) == 0 &&
               optionType == that.optionType;
    }

    @Override
    public int hashCode() {
        int result = Double.hashCode(delta);
        result = 31 * result + Double.hashCode(gamma);
        result = 31 * result + Double.hashCode(theta);
        result = 31 * result + Double.hashCode(vega);
        result = 31 * result + optionType.hashCode();
        return result;
    }

    @Override
    public String toString() {
        return "OptionGreeks{" +
            "delta=" + String.format("%.6f", delta) +
            ", gamma=" + String.format("%.6f", gamma) +
            ", theta=" + String.format("%.6f", theta) +
            ", vega=" + String.format("%.6f", vega) +
            ", optionType=" + optionType +
            '}';
    }
}
