package com.panamamatrix.engine;

import com.panamamatrix.model.PricingInput;
import com.panamamatrix.model.PricingResult;
import com.panamamatrix.model.OptionType;
import com.panamamatrix.exception.InvalidPricingInputException;
import com.panamamatrix.finance.MonteCarloPricer;
import java.time.Instant;

/**
 * Implementation of the PricingEngine interface.
 *
 * WHAT IS IMPLEMENTATION? - This class ACTUALLY DOES what the interface promises.
 *
 * Responsibilities of this class:
 * 1. RECEIVES: PricingInput (already validated)
 * 2. COORDINATES: Delegates to specialized components (MonteCarloPricer)
 * 3. MEASURES: Execution time (performance tracking)
 * 4. WRAPS: Results in PricingResult with metadata
 * 5. MAINTAINS: State (last operation stats for debugging)
 *
 * SOLID PRINCIPLES APPLIED:
 * - Single Responsibility: Handles pricing coordination
 * - Open/Closed: Open for new pricers, closed for modification
 * - Liskov Substitution: Can be used anywhere PricingEngine is expected
 * - Interface Segregation: Implements all interface methods
 * - Dependency Inversion: Depends on abstraction (PricingEngine), not concretions
 *
 * This class is the "Facade" - simple interface to the complex pricing logic.
 */
public class PricingEngineImpl implements PricingEngine {

    // State: Stores last operation results for debugging and monitoring
    private String lastEngineName = "Not calculated";
    private long lastSimulations = 0;
    private long lastExecutionTimeMs = 0;

    // Components: Could inject these via constructor for better testability
    private final MonteCarloPricer monteCarloPricer;

    /**
     * Default constructor - creates a MonteCarloPricer instance.
     */
    public PricingEngineImpl() {
        this(new MonteCarloPricer());
    }

    /**
     * Constructor with dependency injection - useful for testing.
     * @param monteCarloPricer the Monte Carlo pricer implementation
     */
    public PricingEngineImpl(MonteCarloPricer monteCarloPricer) {
        this.monteCarloPricer = monteCarloPricer;
    }

    @Override
    public PricingResult calculatePrice(PricingInput input) {
        // Validate input before processing
        if (input == null) {
            throw new InvalidPricingInputException("Pricing input cannot be null");
        }

        // Set seed for reproducible simulations if provided
        if (input.getSeed() != null) {
            MonteCarloPricer.setSeedForCurrentThread(input.getSeed());
        }

        // Record start time using nanoTime for high precision
        long startTimeNs = System.nanoTime();

        try {
            // Delegate actual pricing to MonteCarloPricer
            double optionPrice = monteCarloPricer.calculateOptionPrice(input);

            // Calculate execution time in milliseconds (at least 1 ms for very fast operations)
            long elapsedMs = Math.max(1, (System.nanoTime() - startTimeNs) / 1_000_000);

            // Create and return result with metadata
            PricingResult result = PricingResult.success(
                optionPrice,
                input.getNumberOfSimulations(),
                elapsedMs,
                input.getOptionType()
            );

            // Store state for debugging/monitoring
            this.lastEngineName = monteCarloPricer.getPricerName();
            this.lastSimulations = input.getNumberOfSimulations();
            this.lastExecutionTimeMs = elapsedMs;

            return result;

        } catch (Exception e) {
            // Wrap unexpected exceptions in our custom exception
            throw new InvalidPricingInputException(
                "Error calculating option price: " + e.getMessage(), e);
        } finally {
            // Clear thread-local seed to avoid affecting subsequent calculations
            MonteCarloPricer.clearSeedForCurrentThread();
        }
    }

    @Override
    public String getEngineName() {
        return lastEngineName;
    }

    @Override
    public long getLastNumberOfSimulations() {
        return lastSimulations;
    }

    @Override
    public long getLastExecutionTimeMs() {
        return lastExecutionTimeMs;
    }

    /**
     * Gets a formatted summary of the last calculation.
     * Useful for CLI output and debugging.
     *
     * @return formatted performance summary
     */
    public String getLastCalculationSummary() {
        return String.format("Engine: %s | Simulations: %,d | Time: %d ms",
            lastEngineName, lastSimulations, lastExecutionTimeMs);
    }

    /**
     * Calculates option price with standard error and confidence interval.
     * Uses MonteCarloPricer's calculatePriceWithStatistics method.
     *
     * @param input pricing input parameters
     * @return PricingResult with price, standard error, and 95% CI
     */
    public PricingResult calculatePriceWithStatistics(PricingInput input) {
        if (input == null) {
            throw new InvalidPricingInputException("Pricing input cannot be null");
        }

        // Set seed for reproducible simulations if provided
        if (input.getSeed() != null) {
            MonteCarloPricer.setSeedForCurrentThread(input.getSeed());
        }

        long startTimeNs = System.nanoTime();

        try {
            // Delegate to MonteCarloPricer with statistics
            PricingResult result = monteCarloPricer.calculatePriceWithStatistics(input);

            // Calculate execution time in milliseconds (at least 1 ms)
            long elapsedMs = Math.max(1, (System.nanoTime() - startTimeNs) / 1_000_000);

            // Create new result with execution time
            // Note: The result from calculatePriceWithStatistics already has SE and CI
            // but execution time was 0, so we create a new one with the actual time
            PricingResult resultWithTime = PricingResult.successWithStatistics(
                result.getOptionPrice(),
                result.getNumberOfSimulations(),
                elapsedMs,
                result.getOptionType(),
                result.getStandardError(),
                result.getCiLower(),
                result.getCiUpper()
            );

            // Store state for debugging/monitoring
            this.lastEngineName = monteCarloPricer.getPricerName();
            this.lastSimulations = input.getNumberOfSimulations();
            this.lastExecutionTimeMs = elapsedMs;

            return resultWithTime;

        } catch (Exception e) {
            throw new InvalidPricingInputException(
                "Error calculating option price: " + e.getMessage(), e);
        } finally {
            MonteCarloPricer.clearSeedForCurrentThread();
        }
    }

    /**
     * Runs convergence analysis: computes price at increasing simulation counts.
     * Returns array of PricingResults showing how error decreases with sqrt(N).
     *
     * @param input base pricing input (simulation count will be overridden)
     * @return array of PricingResult at different simulation levels
     */
    public PricingResult[] runConvergenceAnalysis(PricingInput input) {
        // Simulation counts: 100, 1K, 10K, 100K, 1M
        long[] simulationCounts = {100, 1_000, 10_000, 100_000, 1_000_000};
        PricingResult[] results = new PricingResult[simulationCounts.length];

        for (int i = 0; i < simulationCounts.length; i++) {
            // Create input with specific simulation count
            PricingInput analysisInput = PricingInput.create(
                input.getStockPrice(),
                input.getStrikePrice(),
                input.getRiskFreeRate(),
                input.getVolatility(),
                input.getTimeToMaturity(),
                simulationCounts[i],
                input.getOptionType(),
                input.getSeed()
            );

            results[i] = calculatePriceWithStatistics(analysisInput);
        }

        return results;
    }
}