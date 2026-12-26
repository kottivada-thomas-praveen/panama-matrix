package com.panamamatrix.finance;

import com.panamamatrix.model.PricingInput;
import com.panamamatrix.model.PricingResult;
import com.panamamatrix.model.OptionType;
import com.panamamatrix.exception.InvalidPricingInputException;
import java.time.Instant;
import java.util.Random;
import java.util.Arrays;

/**
 * Monte Carlo Option Pricer implementing the geometric Brownian motion model.
 *
 * ALGORITHMIC EXPLANATION:
 *
 * The Black-Scholes model assumes stock prices follow geometric Brownian motion:
 * dS = μS dt + σS dW
 *
 * Where:
 * - S: stock price
 * - μ: expected return (drift = r - 0.5σ² for risk-neutral pricing)
 * - σ: volatility
 * - dW: Wiener process increment (Brownian motion)
 *
 * The solution for stock price at time T is:
 * ST = S0 × exp((r - 0.5σ²) × T + σ × sqrt(T) × Z)
 *
 * Where Z ~ N(0,1) (standard normal random variable)
 *
 * Why the -0.5σ² term?
 * Because of Itô's lemma - the expected value of exp(X) where X is normal is
 * exp(μ + σ²/2). To get E[ST] = S0exp(rT), we need the drift to be (r - σ²/2).
 *
 * Steps in our algorithm:
 * 1. Generate N standard normal random variables (Z1...ZN)
 * 2. Calculate stock prices at maturity: STi = S0 × exp((r-0.5σ²)T + σ√T×Zi)
 * 3. Calculate payoffs: max(STi-K,0) for CALL, max(K-STi,0) for PUT
 * 4. Average all payoffs: average_payoff = Σpayoffi / N
 * 5. Discount to present value: option_price = exp(-r×T) × average_payoff
 *
 * TECHNICAL CONSIDERATIONS:
 * - Use Random with fixed seed for reproducible tests
 * - Vectorized operations for better performance
 * - Thread-local random instance for concurrent use
 * - NaN/Infinity checks for numerical stability
 */
public class MonteCarloPricer {

    // Thread-local random for concurrent access - better performance than synchronized
    // Uses a seed if provided for reproducible results
    private static final ThreadLocal<Random> threadLocalRandom = ThreadLocal.withInitial(() -> {
        // Note: In real applications, you might want to seed this differently per thread
        return new Random();
    });

    // Thread-local seed for reproducible simulations
    private static final ThreadLocal<Long> threadLocalSeed = ThreadLocal.withInitial(() -> null);

    // Performance constants
    private static final int MAX_ARRAY_SIZE = 1_000_000; // Safety limit for array size
    private static final double MIN_PRICE = 1e-10;        // Avoid log(0) issues
    private static final double MAX_PRICE = 1e10;         // Prevent overflow

    /**
     * Calculates European option price using Monte Carlo simulation.
     *
     * @param input pricing input parameters
     * @return estimated option price
     * @throws InvalidPricingInputException if calculation fails
     */
    public double calculateOptionPrice(PricingInput input) {
        // Validate input and extract parameters
        validateInput(input);

        double S0 = input.getStockPrice();          // Initial stock price
        double K = input.getStrikePrice();          // Strike price
        double r = input.getRiskFreeRate();         // Risk-free rate
        double sigma = input.getVolatility();       // Volatility
        double T = input.getTimeToMaturity();       // Time to maturity
        long N = input.getNumberOfSimulations();    // Number of simulations
        OptionType optionType = input.getOptionType();// CALL or PUT

        // Pre-calculate common terms for efficiency
        double drift = (r - 0.5 * sigma * sigma) * T;  // (r - 0.5σ²)T
        double volatilityTerm = sigma * Math.sqrt(T);  // σ√T
        double discountFactor = Math.exp(-r * T);      // exp(-rT)

        // Generate and simulate in batches for large N
        return simulatePrices(S0, K, drift, volatilityTerm, discountFactor,
                            N, optionType);
    }

    /**
     * Main simulation loop - generates random paths and calculates payoffs.
     */
    private double simulatePrices(double S0, double K, double drift,
                                 double volatilityTerm, double discountFactor,
                                 long N, OptionType optionType) {

        // Choose simulation strategy based on N
        if (N <= MAX_ARRAY_SIZE) {
            // For smaller N, use array-based approach
            return simulateWithArray(S0, K, drift, volatilityTerm, discountFactor,
                                    N, optionType);
        } else {
            // For larger N, use iterative approach to avoid memory issues
            return simulateIteratively(S0, K, drift, volatilityTerm, discountFactor,
                                     N, optionType);
        }
    }

    /**
     * Array-based simulation for better performance with smaller N.
     */
    private double simulateWithArray(double S0, double K, double drift,
                                     double volatilityTerm, double discountFactor,
                                     long N, OptionType optionType) {

        // Generate all random numbers at once
        double[] Z = generateRandomNormals(N);
        double[] stockPrices = new double[(int) N];
        double[] payoffs = new double[(int) N];

        // Calculate stock prices and payoffs in parallel
        for (int i = 0; i < N; i++) {
            // Calculate log(ST) = log(S0) + drift + volatilityTerm * Z[i]
            double logST = Math.log(S0) + drift + volatilityTerm * Z[i];

            // Calculate ST = exp(log(ST))
            double ST = Math.exp(logST);

            // Bounds checking for numerical stability
            ST = Math.max(MIN_PRICE, Math.min(MAX_PRICE, ST));

            // Calculate payoff based on option type
            double payoff = (optionType.isCall()) ?
                Math.max(ST - K, 0.0) :
                Math.max(K - ST, 0.0);

            stockPrices[i] = ST;
            payoffs[i] = payoff;
        }

        // Calculate average payoff
        double averagePayoff = calculateAverage(payoffs);

        // Return discounted expected payoff
        return discountFactor * averagePayoff;
    }

    /**
     * Iterative simulation for very large N to avoid memory issues.
     */
    private double simulateIteratively(double S0, double K, double drift,
                                      double volatilityTerm, double discountFactor,
                                      long N, OptionType optionType) {

        double totalPayoff = 0.0;

        for (long i = 0; i < N; i++) {
            // Generate one random number at a time
            double Z = getNextRandomNormal();

            // Calculate stock price using geometric Brownian motion formula
            double ST = S0 * Math.exp(drift + volatilityTerm * Z);

            // Bounds checking
            ST = Math.max(MIN_PRICE, Math.min(MAX_PRICE, ST));

            // Calculate payoff
            double payoff = (optionType.isCall()) ?
                Math.max(ST - K, 0.0) :
                Math.max(K - ST, 0.0);

            totalPayoff += payoff;

            // Progress reporting for very large simulations (optional)
            if (i > 0 && i % 1_000_000 == 0) {
                System.out.printf("Progress: %,d/%d simulations completed%n", i, N);
            }
        }

        double averagePayoff = totalPayoff / N;
        return discountFactor * averagePayoff;
    }

    /**
     * Generates standard normal random numbers using the Box-Muller transform.
     */
    private double[] generateRandomNormals(long count) {
        double[] Z = new double[(int) count];
        Random random = threadLocalRandom.get();

        for (int i = 0; i < count; i++) {
            Z[i] = random.nextGaussian();
        }

        return Z;
    }

    /**
     * Gets a single standard normal random number.
     */
    private double getNextRandomNormal() {
        return threadLocalRandom.get().nextGaussian();
    }

    /**
     * Calculates average of array with NaN/Infinity checks.
     */
    private double calculateAverage(double[] values) {
        double sum = 0.0;
        int validCount = 0;

        for (double value : values) {
            if (!Double.isNaN(value) && !Double.isInfinite(value)) {
                sum += value;
                validCount++;
            }
        }

        if (validCount == 0) {
            throw new InvalidPricingInputException(
                "All simulated values are invalid (NaN or infinite)");
        }

        return sum / validCount;
    }

    /**
     * Validates input parameters before calculation.
     *
     * @param input the pricing input to validate
     * @throws InvalidPricingInputException if validation fails
     */
    private void validateInput(PricingInput input) {
        if (input == null) {
            throw new InvalidPricingInputException("Pricing input cannot be null");
        }

        // Validate financial parameters
        double S0 = input.getStockPrice();
        double K = input.getStrikePrice();
        double r = input.getRiskFreeRate();
        double sigma = input.getVolatility();
        double T = input.getTimeToMaturity();
        long N = input.getNumberOfSimulations();

        if (S0 <= 0) {
            throw new InvalidPricingInputException("Stock price must be positive", "stockPrice", S0);
        }
        if (K <= 0) {
            throw new InvalidPricingInputException("Strike price must be positive", "strikePrice", K);
        }
        if (r < -1.0) { // Allow negative rates but not extremely negative
            throw new InvalidPricingInputException("Risk-free rate too negative", "riskFreeRate", r);
        }
        if (sigma < 0) {
            throw new InvalidPricingInputException("Volatility must be non-negative", "volatility", sigma);
        }
        if (T <= 0) {
            throw new InvalidPricingInputException("Time to maturity must be positive", "timeToMaturity", T);
        }
        if (N <= 0) {
            throw new InvalidPricingInputException("Number of simulations must be positive", "numberOfSimulations", N);
        }
        if (N > MAX_ARRAY_SIZE * 10) { // Warn about extremely large simulations
            System.err.printf("Warning: Large simulation count (%,d) may take significant time%n", N);
        }
    }

    /**
     * Sets the random seed for the current thread.
     * This enables reproducible Monte Carlo simulations.
     * @param seed the random seed, or null for non-reproducible (random) behavior
     */
    public static void setSeedForCurrentThread(Long seed) {
        threadLocalSeed.set(seed);
        if (seed != null) {
            // Re-initialize the Random with the seed
            threadLocalRandom.set(new Random(seed));
        } else {
            // Reset to a new unseeded Random
            threadLocalRandom.set(new Random());
        }
    }

    /**
     * Clears the seed for the current thread (resets to random behavior).
     */
    public static void clearSeedForCurrentThread() {
        threadLocalSeed.remove();
        threadLocalRandom.remove();
    }

    /**
     * Calculates option price with standard error and confidence interval.
     * Uses array-based simulation to store all payoffs for statistics.
     *
     * @param input pricing input parameters
     * @return PricingResult with price, standard error, and 95% CI
     */
    public PricingResult calculatePriceWithStatistics(PricingInput input) {
        // Validate input and extract parameters
        validateInput(input);

        double S0 = input.getStockPrice();
        double K = input.getStrikePrice();
        double r = input.getRiskFreeRate();
        double sigma = input.getVolatility();
        double T = input.getTimeToMaturity();
        long N = input.getNumberOfSimulations();
        OptionType optionType = input.getOptionType();

        // Pre-calculate common terms
        double drift = (r - 0.5 * sigma * sigma) * T;
        double volatilityTerm = sigma * Math.sqrt(T);
        double discountFactor = Math.exp(-r * T);

        // Generate all random numbers and calculate payoffs
        double[] payoffs = new double[(int) N];
        double[] Z = generateRandomNormals(N);

        for (int i = 0; i < N; i++) {
            double logST = Math.log(S0) + drift + volatilityTerm * Z[i];
            double ST = Math.exp(logST);
            ST = Math.max(MIN_PRICE, Math.min(MAX_PRICE, ST));

            double payoff = (optionType.isCall()) ?
                Math.max(ST - K, 0.0) :
                Math.max(K - ST, 0.0);

            payoffs[i] = payoff * discountFactor;
        }

        // Calculate statistics
        double meanPayoff = calculateAverage(payoffs);
        double standardError = calculateStandardError(payoffs, meanPayoff);
        double ciHalfWidth = 1.96 * standardError;  // 95% confidence interval

        return PricingResult.successWithStatistics(
            meanPayoff,
            N,
            0,  // execution time will be filled by caller
            optionType,
            standardError,
            meanPayoff - ciHalfWidth,
            meanPayoff + ciHalfWidth
        );
    }

    /**
     * Calculates sample standard error of the mean.
     * SE = σ_sample / sqrt(N)
     */
    private double calculateStandardError(double[] values, double mean) {
        if (values.length < 2) return 0.0;

        double sumSquaredDiff = 0.0;
        int validCount = 0;

        for (double value : values) {
            if (!Double.isNaN(value) && !Double.isInfinite(value)) {
                double diff = value - mean;
                sumSquaredDiff += diff * diff;
                validCount++;
            }
        }

        if (validCount < 2) return 0.0;

        double sampleVariance = sumSquaredDiff / (validCount - 1);  // Bessel's correction
        double sampleStdDev = Math.sqrt(sampleVariance);
        return sampleStdDev / Math.sqrt(validCount);
    }

    /**
     * Gets the pricer name for logging and identification.
     */
    public String getPricerName() {
        return "Monte Carlo Pricer";
    }
}