package com.panamamatrix.model;

/**
 * Pricing configuration for a calculation run.
 *
 * Encapsulates the simulation settings that control *how* an option is priced,
 * independent of *what* is being priced (market parameters). This separation
 * keeps market data and pricing strategy distinct, which is important when
 * future FFM (Foreign Function &amp; Memory) and SIMD modules consume the same
 * market data with different execution strategies.
 *
 * <p>This is a {@link java.lang.Record record} — an immutable, transparent
 * data carrier.
 *
 * @param numberOfSimulations Number of Monte Carlo simulation paths (N), must be positive
 * @param seed                Optional random seed for reproducible simulations; {@code null} means
 *                            non-deterministic (fresh randomness each run)
 * @param optionType          Option type: CALL or PUT
 */
public record PricingConfiguration(
        long numberOfSimulations,
        Long seed,
        OptionType optionType
) {

    /**
     * Creates validated pricing configuration.
     *
     * @throws IllegalArgumentException if the simulation count is non-positive
     *                                  or the option type is null
     */
    public PricingConfiguration {
        if (numberOfSimulations <= 0) {
            throw new IllegalArgumentException(
                    "numberOfSimulations must be positive, got: " + numberOfSimulations);
        }
        if (optionType == null) {
            throw new IllegalArgumentException("optionType cannot be null");
        }
    }

    /**
     * Returns whether this configuration uses a fixed (reproducible) seed.
     *
     * @return {@code true} if a seed is set, {@code false} otherwise
     */
    public boolean isReproducible() {
        return seed != null;
    }
}
