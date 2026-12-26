package com.panamamatrix.model;

/**
 * Represents the result of an option pricing calculation.
 *
 * This class demonstrates:
 * 1. IMMUTABILITY: All fields final, set only in constructor
 * 2. RECORD-LIKE PATTERN: Pure data carrier with getters, equals, hashCode, toString
 * 3. THREAD-SAFETY: Immutable objects are inherently thread-safe
 *
 * In Java 16+, you could use a `record` instead:
 * public record PricingResult(double optionPrice, long simulations, long executionTimeMs, OptionType optionType) {}
 *
 * But we use a class here for compatibility and to show the explicit pattern.
 */
public final class PricingResult {

    // All fields are final - immutable after construction
    private final double optionPrice;          // Estimated option price (discounted expected payoff)
    private final long numberOfSimulations;    // Number of Monte Carlo paths used
    private final long executionTimeMs;        // Wall-clock time in milliseconds
    private final OptionType optionType;       // CALL or PUT

    // Optional statistical fields (for convergence analysis)
    private final Double standardError;        // Standard error of the mean estimate
    private final Double ciLower;              // 95% confidence interval lower bound
    private final Double ciUpper;              // 95% confidence interval upper bound

    /**
     * Private constructor - use static factory methods.
     */
    private PricingResult(double optionPrice, long numberOfSimulations,
                          long executionTimeMs, OptionType optionType,
                          Double standardError, Double ciLower, Double ciUpper) {
        this.optionPrice = optionPrice;
        this.numberOfSimulations = numberOfSimulations;
        this.executionTimeMs = executionTimeMs;
        this.optionType = optionType;
        this.standardError = standardError;
        this.ciLower = ciLower;
        this.ciUpper = ciUpper;
    }

    // ==================== GETTERS ====================

    public double getOptionPrice() {
        return optionPrice;
    }

    public long getNumberOfSimulations() {
        return numberOfSimulations;
    }

    public long getExecutionTimeMs() {
        return executionTimeMs;
    }

    public OptionType getOptionType() {
        return optionType;
    }

    /**
     * Gets the standard error of the Monte Carlo estimate.
     * @return standard error, or null if not computed
     */
    public Double getStandardError() {
        return standardError;
    }

    /**
     * Gets the 95% confidence interval lower bound.
     * @return lower bound, or null if not computed
     */
    public Double getCiLower() {
        return ciLower;
    }

    /**
     * Gets the 95% confidence interval upper bound.
     * @return upper bound, or null if not computed
     */
    public Double getCiUpper() {
        return ciUpper;
    }

    /**
     * Checks if statistical fields are available.
     * @return true if standard error and confidence intervals were computed
     */
    public boolean hasStatistics() {
        return standardError != null && ciLower != null && ciUpper != null;
    }

    // ==================== STATIC FACTORY METHODS ====================

    /**
     * Creates a successful pricing result (without statistics).
     * @param optionPrice the estimated option price
     * @param numberOfSimulations number of Monte Carlo paths
     * @param executionTimeMs execution time in milliseconds
     * @param optionType CALL or PUT
     * @return new PricingResult instance
     */
    public static PricingResult success(double optionPrice, long numberOfSimulations,
                                         long executionTimeMs, OptionType optionType) {
        // Basic validation
        if (Double.isNaN(optionPrice) || Double.isInfinite(optionPrice)) {
            throw new IllegalArgumentException("Option price must be a valid finite number");
        }
        if (numberOfSimulations <= 0) {
            throw new IllegalArgumentException("Number of simulations must be positive");
        }
        if (executionTimeMs < 0) {
            throw new IllegalArgumentException("Execution time cannot be negative");
        }
        if (optionType == null) {
            throw new IllegalArgumentException("Option type cannot be null");
        }
        return new PricingResult(optionPrice, numberOfSimulations, executionTimeMs, optionType, null, null, null);
    }

    /**
     * Creates a successful pricing result with statistical analysis (standard error, CI).
     * @param optionPrice the estimated option price
     * @param numberOfSimulations number of Monte Carlo paths
     * @param executionTimeMs execution time in milliseconds
     * @param optionType CALL or PUT
     * @param standardError standard error of the mean estimate
     * @param ciLower 95% confidence interval lower bound
     * @param ciUpper 95% confidence interval upper bound
     * @return new PricingResult instance
     */
    public static PricingResult successWithStatistics(double optionPrice, long numberOfSimulations,
                                                       long executionTimeMs, OptionType optionType,
                                                       double standardError, double ciLower, double ciUpper) {
        // Basic validation
        if (Double.isNaN(optionPrice) || Double.isInfinite(optionPrice)) {
            throw new IllegalArgumentException("Option price must be a valid finite number");
        }
        if (numberOfSimulations <= 0) {
            throw new IllegalArgumentException("Number of simulations must be positive");
        }
        if (executionTimeMs < 0) {
            throw new IllegalArgumentException("Execution time cannot be negative");
        }
        if (optionType == null) {
            throw new IllegalArgumentException("Option type cannot be null");
        }
        if (Double.isNaN(standardError) || Double.isInfinite(standardError) || standardError < 0) {
            throw new IllegalArgumentException("Standard error must be a valid non-negative number");
        }
        if (Double.isNaN(ciLower) || Double.isInfinite(ciLower) ||
            Double.isNaN(ciUpper) || Double.isInfinite(ciUpper) ||
            ciLower > ciUpper) {
            throw new IllegalArgumentException("Invalid confidence interval bounds");
        }
        return new PricingResult(optionPrice, numberOfSimulations, executionTimeMs, optionType,
                                 standardError, ciLower, ciUpper);
    }

    // ==================== UTILITY METHODS ====================

    /**
     * Gets execution time in seconds (for display).
     * @return execution time in seconds
     */
    public double getExecutionTimeSeconds() {
        return executionTimeMs / 1000.0;
    }

    /**
     * Gets a human-readable summary of the result.
     * @return formatted string
     */
    public String getSummary() {
        String base = String.format(
            "Option Price: $%.4f | Type: %s | Simulations: %,d | Time: %.3f sec",
            optionPrice, optionType, numberOfSimulations, getExecutionTimeSeconds()
        );
        if (hasStatistics()) {
            return String.format("%s | SE: $%.6f | 95%% CI: [$%.4f, $%.4f]",
                base, standardError, ciLower, ciUpper);
        }
        return base;
    }

    // ==================== OBJECT METHODS ====================

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        PricingResult that = (PricingResult) obj;
        return Double.compare(that.optionPrice, optionPrice) == 0 &&
               numberOfSimulations == that.numberOfSimulations &&
               executionTimeMs == that.executionTimeMs &&
               optionType == that.optionType &&
               java.util.Objects.equals(standardError, that.standardError) &&
               java.util.Objects.equals(ciLower, that.ciLower) &&
               java.util.Objects.equals(ciUpper, that.ciUpper);
    }

    @Override
    public int hashCode() {
        int result = Double.hashCode(optionPrice);
        result = 31 * result + Long.hashCode(numberOfSimulations);
        result = 31 * result + Long.hashCode(executionTimeMs);
        result = 31 * result + optionType.hashCode();
        result = 31 * result + java.util.Objects.hashCode(standardError);
        result = 31 * result + java.util.Objects.hashCode(ciLower);
        result = 31 * result + java.util.Objects.hashCode(ciUpper);
        return result;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("PricingResult{");
        sb.append("optionPrice=").append(String.format("%.6f", optionPrice));
        sb.append(", simulations=").append(numberOfSimulations);
        sb.append(", executionTimeMs=").append(executionTimeMs);
        sb.append(", optionType=").append(optionType);
        if (hasStatistics()) {
            sb.append(", SE=").append(String.format("%.6f", standardError));
            sb.append(", CI=[%s, %s]".formatted(
                String.format("%.6f", ciLower), String.format("%.6f", ciUpper)
            ));
        }
        sb.append('}');
        return sb.toString();
    }
}