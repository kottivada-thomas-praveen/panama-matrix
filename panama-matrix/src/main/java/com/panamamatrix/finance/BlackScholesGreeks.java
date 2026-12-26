package com.panamamatrix.finance;

import com.panamamatrix.model.PricingInput;
import com.panamamatrix.model.OptionType;
import com.panamamatrix.model.OptionGreeks;
import com.panamamatrix.exception.InvalidPricingInputException;

/**
 * Closed-form Black-Scholes Greeks Calculator (Delta and Gamma).
 *
 * Independent of Monte Carlo simulation - purely analytical.
 *
 * MATHEMATICAL FORMULA (European options, non-dividend paying stock):
 *
 *   d1 = [ln(S0 / K) + (r + 0.5 * σ²) * T] / (σ * √T)
 *
 *   CALL delta = N(d1)
 *   PUT  delta = N(d1) - 1
 *
 *   GAMMA (CALL and PUT identical) = φ(d1) / (S0 * σ * √T)
 *
 * Where:
 *   N(x)  = Standard Normal Cumulative Distribution Function (CDF)
 *   φ(x)  = Standard Normal Probability Density Function (PDF) = e^(-x²/2) / √(2π)
 *
 * PURPOSE IN SYSTEM:
 * Provides risk sensitivities alongside the analytical benchmark
 * ({@link BlackScholesPricer}) so Monte Carlo Greeks approximations can be
 * validated against exact values.
 */
public final class BlackScholesGreeks {

    /**
     * Degenerate-regime threshold, matching {@link BlackScholesPricer}.
     * Below this, the option behaves like its intrinsic value (a step function
     * of the underlying price) and the Greeks of that limit are returned.
     */
    private static final double DEGENERATE_THRESHOLD = 1e-12;

    private BlackScholesGreeks() {
        // Utility class - prevent instantiation
    }

    /**
     * Calculates Black-Scholes Delta and Gamma for a European option.
     *
     * @param input pricing input parameters (must already pass the
     *              {@link PricingInput.Builder} validation - positive stock
     *              price, positive strike, non-negative rate, positive
     *              volatility, positive maturity, non-null option type)
     * @return immutable {@link OptionGreeks} containing delta and gamma
     * @throws InvalidPricingInputException if input is null, or the option type
     *                                      is null
     */
    public static OptionGreeks calculate(PricingInput input) {
        if (input == null) {
            throw new InvalidPricingInputException("Pricing input cannot be null");
        }

        double S = input.getStockPrice();
        double K = input.getStrikePrice();
        double r = input.getRiskFreeRate();
        double sigma = input.getVolatility();
        double T = input.getTimeToMaturity();
        OptionType optionType = input.getOptionType();

        if (optionType == null) {
            throw new InvalidPricingInputException("Option type cannot be null");
        }

        // Degenerate regime: option behaves like its intrinsic value (same
        // threshold as BlackScholesPricer). Delta becomes the step-function
        // limit and gamma vanishes away from the strike.
        if (sigma <= DEGENERATE_THRESHOLD || T <= DEGENERATE_THRESHOLD) {
            return degenerateGreeks(S, K, optionType);
        }

        double sqrtT = Math.sqrt(T);
        double sigmaSqrtT = sigma * sqrtT;

        double d1 = (Math.log(S / K) + (r + 0.5 * sigma * sigma) * T) / sigmaSqrtT;

        // Reuse the existing, well-tested cumulative normal CDF from BlackScholesPricer.
        double nd1 = BlackScholesPricer.cumulativeNormal(d1);
        double pdfD1 = standardNormalPdf(d1);

        double delta = optionType.isCall() ? nd1 : nd1 - 1.0;
        double gamma = pdfD1 / (S * sigmaSqrtT);

        return OptionGreeks.of(delta, gamma, optionType);
    }

    /**
     * Greeks of the intrinsic-value (degenerate) limit:
     * delta is the step function of S around K, gamma is zero away from the kink.
     */
    private static OptionGreeks degenerateGreeks(double S, double K, OptionType optionType) {
        double delta;
        if (S > K) {
            delta = optionType.isCall() ? 1.0 : 0.0;
        } else if (S < K) {
            delta = optionType.isCall() ? 0.0 : -1.0;
        } else {
            // Exactly at the money at the kink: symmetric limit of the step function.
            delta = optionType.isCall() ? 0.5 : -0.5;
        }
        return OptionGreeks.of(delta, 0.0, optionType);
    }

    /**
     * Standard Normal Probability Density Function φ(x) = e^(-x²/2) / √(2π).
     *
     * Kept private to avoid modifying {@link BlackScholesPricer}.
     */
    private static double standardNormalPdf(double x) {
        return Math.exp(-0.5 * x * x) / Math.sqrt(2.0 * Math.PI);
    }
}
