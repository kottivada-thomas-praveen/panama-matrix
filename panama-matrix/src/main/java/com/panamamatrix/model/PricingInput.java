package com.panamamatrix.model;

import com.panamamatrix.exception.InvalidPricingInputException;

/**
 * Represents all input parameters required for option pricing.
 *
 * This class demonstrates several important Java concepts:
 *
 * 1. ENCAPSULATION: Fields are private, accessed via getters only.
 *    This prevents external code from setting invalid values directly.
 *
 * 2. IMMUTABILITY: All fields are final and set only via constructor.
 *    Once created, a PricingInput cannot be modified - this makes it
 *    thread-safe and easier to reason about.
 *
 * 3. VALIDATION IN CONSTRUCTOR: We validate all inputs immediately
 *    when the object is created. This follows the "fail-fast" principle -
 *    invalid state is detected at creation time, not later during calculation.
 *
 * 4. BUILDER PATTERN (optional): For classes with many parameters,
 *    a builder provides readable construction:
 *    new PricingInput.Builder().stockPrice(100).strike(100)...build()
 */
public final class PricingInput {

    // Private final fields - cannot be changed after construction
    private final double stockPrice;        // S0 - Current stock price
    private final double strikePrice;       // K  - Strike price
    private final double riskFreeRate;      // r  - Risk-free interest rate (annualized)
    private final double volatility;        // σ  - Volatility (annualized, e.g., 0.20 = 20%)
    private final double timeToMaturity;    // T  - Time to maturity in years
    private final long numberOfSimulations; // N  - Number of Monte Carlo paths
    private final OptionType optionType;    // CALL or PUT
    private final Long seed;                // Optional random seed for reproducibility

    // Constants for validation boundaries
    private static final double MIN_POSITIVE_VALUE = 0.0;
    private static final long MIN_SIMULATIONS = 1;
    private static final long MAX_SIMULATIONS = 1_000_000_000L; // 1 billion - prevent OOM
    private static final double MAX_REASONABLE_RATE = 10.0; // 1000% - sanity check
    private static final double MAX_REASONABLE_VOLATILITY = 5.0; // 500% - sanity check
    private static final double MAX_REASONABLE_MATURITY = 100.0; // 100 years

    /**
     * Private constructor - forces use of Builder for validation.
     * This constructor is package-private so only the Builder (in same package) can call it.
     */
    PricingInput(Builder builder) {
        this.stockPrice = builder.stockPrice;
        this.strikePrice = builder.strikePrice;
        this.riskFreeRate = builder.riskFreeRate;
        this.volatility = builder.volatility;
        this.timeToMaturity = builder.timeToMaturity;
        this.numberOfSimulations = builder.numberOfSimulations;
        this.optionType = builder.optionType;
        this.seed = builder.seed;
    }

    // ==================== GETTERS (Read-only access) ====================

    public double getStockPrice() {
        return stockPrice;
    }

    public double getStrikePrice() {
        return strikePrice;
    }

    public double getRiskFreeRate() {
        return riskFreeRate;
    }

    public double getVolatility() {
        return volatility;
    }

    public double getTimeToMaturity() {
        return timeToMaturity;
    }

    public long getNumberOfSimulations() {
        return numberOfSimulations;
    }

    public OptionType getOptionType() {
        return optionType;
    }

    /**
     * Gets the random seed for reproducible simulations.
     * @return the seed, or null if not set (non-reproducible)
     */
    public Long getSeed() {
        return seed;
    }

    // ==================== VALIDATION METHODS ====================

    /**
     * Validates that a value is positive (greater than zero).
     * Used for stock price, strike price, volatility, time to maturity.
     */
    private static void validatePositive(double value, String fieldName) {
        if (value <= MIN_POSITIVE_VALUE) {
            throw new InvalidPricingInputException(
                fieldName + " must be positive, got: " + value);
        }
    }

    /**
     * Validates that a value is non-negative (zero or positive).
     * Used for risk-free rate (can be zero or negative in some markets).
     */
    private static void validateNonNegative(double value, String fieldName) {
        if (value < MIN_POSITIVE_VALUE) {
            throw new InvalidPricingInputException(
                fieldName + " must be non-negative, got: " + value);
        }
    }

    /**
     * Validates that a value is within reasonable bounds.
     */
    private static void validateRange(double value, double max, String fieldName) {
        if (value > max) {
            throw new InvalidPricingInputException(
                fieldName + " exceeds maximum reasonable value of " + max + ", got: " + value);
        }
    }

    /**
     * Validates simulation count.
     */
    private static void validateSimulations(long simulations) {
        if (simulations < MIN_SIMULATIONS) {
            throw new InvalidPricingInputException(
                "Number of simulations must be at least " + MIN_SIMULATIONS + ", got: " + simulations);
        }
        if (simulations > MAX_SIMULATIONS) {
            throw new InvalidPricingInputException(
                "Number of simulations exceeds maximum of " + MAX_SIMULATIONS + ", got: " + simulations);
        }
    }

    // ==================== BUILDER PATTERN ====================

    /**
     * Builder class for constructing PricingInput with validation.
     *
     * Why use a Builder?
     * 1. Readable: new PricingInput.Builder().stockPrice(100).strike(100).build()
     * 2. Optional parameters: Can have defaults for some fields
     * 3. Validation happens in build(), not scattered across setters
     * 4. Can create multiple similar inputs easily
     */
    public static class Builder {
        // Required fields (no defaults)
        private double stockPrice;
        private double strikePrice;
        private double riskFreeRate;
        private double volatility;
        private double timeToMaturity;
        private long numberOfSimulations;
        private OptionType optionType;

        // Flag to track which required fields were set
        private boolean stockPriceSet = false;
        private boolean strikePriceSet = false;
        private boolean riskFreeRateSet = false;
        private boolean volatilitySet = false;
        private boolean timeToMaturitySet = false;
        private boolean numberOfSimulationsSet = false;
        private boolean optionTypeSet = false;
        private Long seed = null;  // Optional seed for reproducible results

        public Builder stockPrice(double stockPrice) {
            this.stockPrice = stockPrice;
            this.stockPriceSet = true;
            return this;
        }

        public Builder strikePrice(double strikePrice) {
            this.strikePrice = strikePrice;
            this.strikePriceSet = true;
            return this;
        }

        public Builder riskFreeRate(double riskFreeRate) {
            this.riskFreeRate = riskFreeRate;
            this.riskFreeRateSet = true;
            return this;
        }

        public Builder volatility(double volatility) {
            this.volatility = volatility;
            this.volatilitySet = true;
            return this;
        }

        public Builder timeToMaturity(double timeToMaturity) {
            this.timeToMaturity = timeToMaturity;
            this.timeToMaturitySet = true;
            return this;
        }

        public Builder numberOfSimulations(long numberOfSimulations) {
            this.numberOfSimulations = numberOfSimulations;
            this.numberOfSimulationsSet = true;
            return this;
        }

        public Builder optionType(OptionType optionType) {
            this.optionType = optionType;
            this.optionTypeSet = true;
            return this;
        }

        /**
         * Convenience method to set option type from string.
         */
        public Builder optionType(String optionType) {
            this.optionType = OptionType.fromString(optionType);
            this.optionTypeSet = true;
            return this;
        }

        /**
         * Sets the random seed for reproducible Monte Carlo simulations.
         * @param seed the random seed (null means random/non-reproducible)
         * @return this builder for chaining
         */
        public Builder seed(Long seed) {
            this.seed = seed;
            return this;
        }

        /**
         * Builds the PricingInput after validating all fields.
         * @return validated, immutable PricingInput instance
         * @throws InvalidPricingInputException if any validation fails
         */
        public PricingInput build() {
            // Check all required fields were provided
            if (!stockPriceSet) throw new InvalidPricingInputException("Stock price is required");
            if (!strikePriceSet) throw new InvalidPricingInputException("Strike price is required");
            if (!riskFreeRateSet) throw new InvalidPricingInputException("Risk-free rate is required");
            if (!volatilitySet) throw new InvalidPricingInputException("Volatility is required");
            if (!timeToMaturitySet) throw new InvalidPricingInputException("Time to maturity is required");
            if (!numberOfSimulationsSet) throw new InvalidPricingInputException("Number of simulations is required");
            if (!optionTypeSet) throw new InvalidPricingInputException("Option type is required");

            // Validate each field
            validatePositive(stockPrice, "Stock price");
            validatePositive(strikePrice, "Strike price");
            validateNonNegative(riskFreeRate, "Risk-free rate");
            validatePositive(volatility, "Volatility");
            validatePositive(timeToMaturity, "Time to maturity");
            validateSimulations(numberOfSimulations);

            // Sanity checks for reasonable values
            validateRange(riskFreeRate, MAX_REASONABLE_RATE, "Risk-free rate");
            validateRange(volatility, MAX_REASONABLE_VOLATILITY, "Volatility");
            validateRange(timeToMaturity, MAX_REASONABLE_MATURITY, "Time to maturity");

            // All validations passed - create the immutable object
            return new PricingInput(this);
        }
    }

    /**
     * Static factory method for simpler construction when you have all values.
     * Usage: PricingInput.create(100, 100, 0.05, 0.2, 1.0, 100000, OptionType.CALL)
     */
    public static PricingInput create(double stockPrice, double strikePrice,
                                       double riskFreeRate, double volatility,
                                       double timeToMaturity, long numberOfSimulations,
                                       OptionType optionType) {
        return new Builder()
            .stockPrice(stockPrice)
            .strikePrice(strikePrice)
            .riskFreeRate(riskFreeRate)
            .volatility(volatility)
            .timeToMaturity(timeToMaturity)
            .numberOfSimulations(numberOfSimulations)
            .optionType(optionType)
            .build();
    }

    /**
     * Static factory method with optional seed for reproducible results.
     * Usage: PricingInput.create(100, 100, 0.05, 0.2, 1.0, 100000, OptionType.CALL, 42L)
     */
    public static PricingInput create(double stockPrice, double strikePrice,
                                       double riskFreeRate, double volatility,
                                       double timeToMaturity, long numberOfSimulations,
                                       OptionType optionType, Long seed) {
        return new Builder()
            .stockPrice(stockPrice)
            .strikePrice(strikePrice)
            .riskFreeRate(riskFreeRate)
            .volatility(volatility)
            .timeToMaturity(timeToMaturity)
            .numberOfSimulations(numberOfSimulations)
            .optionType(optionType)
            .seed(seed)
            .build();
    }

    @Override
    public String toString() {
        return "PricingInput{" +
            "S=" + stockPrice +
            ", K=" + strikePrice +
            ", r=" + riskFreeRate +
            ", σ=" + volatility +
            ", T=" + timeToMaturity +
            ", N=" + numberOfSimulations +
            ", type=" + optionType +
            '}';
    }
}