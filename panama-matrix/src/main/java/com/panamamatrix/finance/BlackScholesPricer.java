package com.panamamatrix.finance;

import com.panamamatrix.model.PricingInput;
import com.panamamatrix.model.OptionType;
import com.panamamatrix.exception.InvalidPricingInputException;

/**
 * Closed-form Black-Scholes Analytical Option Pricer.
 *
 * MATHEMATICAL FORMULA:
 * For European options on a non-dividend paying stock:
 *
 * Call Price = S0 * N(d1) - K * e^(-r*T) * N(d2)
 * Put Price  = K * e^(-r*T) * N(-d2) - S0 * N(-d1)
 *
 * Where:
 * d1 = [ln(S0 / K) + (r + 0.5 * σ²) * T] / (σ * √T)
 * d2 = d1 - σ * √T
 * N(x) = Standard Normal Cumulative Distribution Function (CDF)
 *
 * PURPOSE IN SYSTEM:
 * Serves as the ground truth benchmark for evaluating Monte Carlo accuracy,
 * calculating approximation error, and testing convergence rates.
 */
public class BlackScholesPricer {

    /**
     * Calculates analytical option price using the Black-Scholes formula.
     *
     * @param input pricing input parameters
     * @return exact analytical option price
     */
    public static double calculatePrice(PricingInput input) {
        if (input == null) {
            throw new InvalidPricingInputException("Pricing input cannot be null");
        }

        double S = input.getStockPrice();
        double K = input.getStrikePrice();
        double r = input.getRiskFreeRate();
        double sigma = input.getVolatility();
        double T = input.getTimeToMaturity();
        OptionType optionType = input.getOptionType();

        // Handle edge case: very small volatility or maturity
        if (sigma <= 1e-12 || T <= 1e-12) {
            double intrinsicValue = optionType.isCall() ? Math.max(0, S - K) : Math.max(0, K - S);
            return Math.exp(-r * T) * intrinsicValue;
        }

        double sqrtT = Math.sqrt(T);
        double d1 = (Math.log(S / K) + (r + 0.5 * sigma * sigma) * T) / (sigma * sqrtT);
        double d2 = d1 - sigma * sqrtT;

        double discount = Math.exp(-r * T);

        if (optionType.isCall()) {
            return S * cumulativeNormal(d1) - K * discount * cumulativeNormal(d2);
        } else {
            return K * discount * cumulativeNormal(-d2) - S * cumulativeNormal(-d1);
        }
    }

    /**
     * Standard Normal Cumulative Distribution Function N(x).
     * Uses Abramowitz and Stegun approximation (formula 26.2.17),
     * accurate to ~7.5e-8.
     *
     * N(x) = P(Z <= x) where Z ~ N(0, 1)
     */
    public static double cumulativeNormal(double x) {
        if (x < -10.0) return 0.0;
        if (x > 10.0) return 1.0;

        // Abramowitz & Stegun rational approximation
        double p = 0.2316419;
        double b1 = 0.319381530;
        double b2 = -0.356563782;
        double b3 = 1.781477937;
        double b4 = -1.821255978;
        double b5 = 1.330274429;

        double t = 1.0 / (1.0 + p * Math.abs(x));
        double pdf = Math.exp(-0.5 * x * x) / Math.sqrt(2 * Math.PI);

        double cdf = 1.0 - pdf * t * (b1 + t * (b2 + t * (b3 + t * (b4 + t * b5))));

        return x >= 0 ? cdf : 1.0 - cdf;
    }
}
