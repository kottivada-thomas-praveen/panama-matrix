package com.panamamatrix.engine;

import com.panamamatrix.model.PricingInput;
import com.panamamatrix.model.PricingResult;
import com.panamamatrix.model.OptionType;

/**
 * Interface for option pricing engines.
 *
 * WHAT IS AN INTERFACE?
 *
 * An interface defines a CONTRACT - what a class can DO, NOT what it IS.
 * It's like a specification sheet:
 * - What methods must be implemented?
 * - What parameters do they accept?
 * - What do they return?
 * - What exceptions they might throw?
 *
 * Why use an interface instead of concrete classes?
 * 1. LOOSE COUPLING: Code depends on interface, not implementation
 * 2. TESTABILITY: Mock implementations for testing
 * 3. EXTENSIBILITY: Swap implementations (Monte Carlo, Black-Scholes, etc.)
 * 4. POLYMORPHISM: Treat different pricers uniformly
 * 5. SPRING COMPATIBILITY: Interfaces work better with dependency injection
 *
 * SOLID PRINCIPLE - Dependency Inversion:
 * High-level modules (pricing logic) should not depend on low-level modules (specific math).
 * Both should depend on abstractions (this interface).
 */
public interface PricingEngine {

    /**
     * Calculate option price using the specified input parameters.
     *
     * @param input pricing input parameters (S, K, r, σ, T, N, optionType)
     * @return pricing result containing estimated price and metadata
     * @throws InvalidPricingInputException if input validation fails
     */
    PricingResult calculatePrice(PricingInput input);

    /**
     * Get the name/strategy of this pricing engine.
     * Useful for logging and identification.
     *
     * @return engine name (e.g., "Monte Carlo", "Black-Scholes")
     */
    String getEngineName();

    /**
     * Get the number of simulations used in the last calculation.
     * May be useful for debugging and performance analysis.
     *
     * @return number of simulations, or 0 if no calculation performed
     */
    long getLastNumberOfSimulations();

    /**
     * Get the execution time of the last calculation.
     *
     * @return execution time in milliseconds
     */
    long getLastExecutionTimeMs();
}