package com.panamamatrix.model;

/**
 * Market parameters for option pricing.
 *
 * Encapsulates the observable market data required to price an option:
 * the underlying stock price, strike price, risk-free interest rate,
 * volatility, and time to maturity.
 *
 * <p>This is a {@link java.lang.Record record} — an immutable, transparent
 * data carrier. It is designed to be composed into {@link PricingInput}
 * and to be passed independently to future FFM (Foreign Function &
 * Memory) and SIMD pricing modules (Members 2 and 3) without pulling in
 * simulation configuration or pricing logic.
 *
 * @param stockPrice        Current spot price of the underlying asset (S₀), must be positive
 * @param strikePrice       Strike price of the option (K), must be positive
 * @param riskFreeRate      Continuously compounded risk-free interest rate (r), annualized
 * @param volatility        Annualized volatility of the underlying (σ), must be non-negative
 * @param timeToMaturity    Time to option expiration in years (T), must be positive
 */
public record MarketParameters(
        double stockPrice,
        double strikePrice,
        double riskFreeRate,
        double volatility,
        double timeToMaturity
) {

    /**
     * Creates validated market parameters.
     *
     * @throws IllegalArgumentException if any parameter is outside acceptable bounds
     */
    public MarketParameters {
        if (stockPrice <= 0) {
            throw new IllegalArgumentException("stockPrice must be positive, got: " + stockPrice);
        }
        if (strikePrice <= 0) {
            throw new IllegalArgumentException("strikePrice must be positive, got: " + strikePrice);
        }
        if (riskFreeRate < -1.0) {
            throw new IllegalArgumentException("riskFreeRate must be >= -1.0, got: " + riskFreeRate);
        }
        if (volatility < 0) {
            throw new IllegalArgumentException("volatility must be non-negative, got: " + volatility);
        }
        if (timeToMaturity <= 0) {
            throw new IllegalArgumentException("timeToMaturity must be positive, got: " + timeToMaturity);
        }
    }

    /**
     * Returns the moneyness ratio S/K.
     * &gt; 1 means the call is in-the-money (or put out-of-the-money);
     * &lt; 1 means the put is in-the-money (or call out-of-the-money);
     * = 1 means at-the-money.
     *
     * @return moneyness ratio
     */
    public double moneyness() {
        return stockPrice / strikePrice;
    }

    /**
     * Returns the discount factor e^(−r·T).
     *
     * @return discount factor
     */
    public double discountFactor() {
        return Math.exp(-riskFreeRate * timeToMaturity);
    }
}
