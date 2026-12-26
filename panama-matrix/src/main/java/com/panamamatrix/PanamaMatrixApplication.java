package com.panamamatrix;

import com.panamamatrix.engine.PricingEngineImpl;
import com.panamamatrix.model.PricingInput;
import com.panamamatrix.model.PricingResult;
import com.panamamatrix.model.OptionType;
import com.panamamatrix.exception.InvalidPricingInputException;

/**
 * Main application class with Command Line Interface (CLI).
 *
 * This demonstrates:
 * 1. EXCEPTION HANDLING: Graceful handling of invalid inputs and errors
 * 2. USER INPUT: Reading and parsing command-line arguments
 * 3. VALIDATION: Reusing our validation logic from PricingInput
 * 4. PERFORMANCE: Measuring and displaying execution time
 * 5. CLEAN OUTPUT: Formatted results for user readability
 *
 * The CLI accepts the following format:
 * java com.panamamatrix.PanamaMatrixApplication \
 *   --stock-price <S> --strike <K> --rate <r> --volatility <sigma> \
 *   --time <T> --simulations <N> --option-type <CALL|PUT> \
 *   [--seed <seed>] [--help]
 *
 * This is a simple console application that doesn't use Spring Boot features.
 */
public class PanamaMatrixApplication {

    // Application constants
    private static final String HELP_TEXT = """
=== Panama Matrix - Monte Carlo Option Pricer ===
Usage: java PanamaMatrixApplication [options]

Options:
  --stock-price <S>           Initial stock price (positive)
  --strike <K>                Strike price (positive)
  --rate <r>                  Risk-free interest rate (can be negative)
  --volatility <sigma>        Volatility (non-negative)
  --time <T>                  Time to maturity in years (positive)
  --simulations <N>           Number of Monte Carlo simulations (positive)
  --option-type <CALL|PUT>    Option type (CALL for Call option, PUT for Put option)
  --seed <seed>               Random seed for reproducible results (optional)
  --with-stats                Show standard error and 95% confidence interval
  --convergence               Run convergence analysis (shows error vs N)
  --compare-bs                Compare with Black-Scholes analytical price
  --help                      Show this help message

Example:
  java PanamaMatrixApplication --stock-price 100 --strike 100 --rate 0.05 \
                                --volatility 0.2 --time 1 --simulations 10000 \
                                --option-type CALL --seed 42 --with-stats --compare-bs
""";

    public static void main(String[] args) {
        try {
            // Parse command line arguments
            AppArguments argsObj = parseArguments(args);

            // Create and run the pricing engine
            runPricing(argsObj);

        } catch (InvalidPricingInputException e) {
            // Handle our custom pricing input exceptions
            System.err.println("❌ Input Error: " + e.getMessage());
            if (e.getFieldName() != null) {
                System.err.println("   Invalid field: " + e.getFieldName());
            }
            if (e.getInvalidValue() != null) {
                System.err.println("   Value: " + e.getInvalidValue());
            }
            System.exit(1);

        } catch (NumberFormatException e) {
            // Handle numeric parsing errors
            System.err.println("❌ Input Error: Invalid numeric value - " + e.getMessage());
            System.exit(1);

        } catch (Exception e) {
            // Handle any unexpected errors
            System.err.println("❌ Error: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }

    /**
     * Parses and validates command line arguments.
     */
    private static AppArguments parseArguments(String[] args) {
        // Default values
        AppArguments parsed = new AppArguments();

        // Simple argument parsing (not using Apache Commons CLI for simplicity)
        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--stock-price":
                    if (i + 1 < args.length) parsed.stockPrice = Double.parseDouble(args[++i]);
                    break;
                case "--strike":
                    if (i + 1 < args.length) parsed.strikePrice = Double.parseDouble(args[++i]);
                    break;
                case "--rate":
                    if (i + 1 < args.length) parsed.riskFreeRate = Double.parseDouble(args[++i]);
                    break;
                case "--volatility":
                    if (i + 1 < args.length) parsed.volatility = Double.parseDouble(args[++i]);
                    break;
                case "--time":
                    if (i + 1 < args.length) parsed.timeToMaturity = Double.parseDouble(args[++i]);
                    break;
                case "--simulations":
                    if (i + 1 < args.length) parsed.numberOfSimulations = Long.parseLong(args[++i]);
                    break;
                case "--option-type":
                    if (i + 1 < args.length) parsed.optionType = OptionType.fromString(args[++i]);
                    break;
                case "--seed":
                    if (i + 1 < args.length) parsed.seed = Long.parseLong(args[++i]);
                    break;
                case "--with-stats":
                    parsed.withStats = true;
                    break;
                case "--convergence":
                    parsed.convergence = true;
                    break;
                case "--compare-bs":
                    parsed.compareBs = true;
                    break;
                case "--help":
                    printHelpAndExit();
                    break;
                default:
                    System.err.println("❌ Unknown argument: " + args[i]);
                    printHelpAndExit();
            }
        }

        // Validate that all required arguments were provided
        if (!allRequiredArgsPresent(parsed)) {
            System.err.println("❌ Missing required arguments.");
            printHelpAndExit();
        }

        return parsed;
    }

    /**
     * Checks if all required arguments are present.
     */
    private static boolean allRequiredArgsPresent(AppArguments args) {
        return args.stockPrice > 0 &&    // Double > 0 check
               args.strikePrice > 0 &&
               args.timeToMaturity > 0 &&
               args.numberOfSimulations > 0 &&
               args.optionType != null;
    }

    /**
     * Sets up random seed if provided, then runs the pricing calculation.
     */
    private static void runPricing(AppArguments args) {
        // Create pricing input using our builder (which validates)
        PricingInput input = PricingInput.create(
            args.stockPrice,
            args.strikePrice,
            args.riskFreeRate,
            args.volatility,
            args.timeToMaturity,
            args.numberOfSimulations,
            args.optionType,
            args.seed  // Pass the seed for reproducible results
        );

        System.out.println("=== Pricing Parameters ===");
        System.out.println("Stock Price (S):      $" + String.format("%,.2f", input.getStockPrice()));
        System.out.println("Strike Price (K):     $" + String.format("%,.2f", input.getStrikePrice()));
        System.out.println("Risk-Free Rate (r):   " + String.format("%.2f%%", input.getRiskFreeRate() * 100));
        System.out.println("Volatility (sigma):       " + String.format("%.2f%%", input.getVolatility() * 100));
        System.out.println("Time to Maturity (T): " + String.format("%.3f years", input.getTimeToMaturity()));
        System.out.println("Simulations (N):      " + String.format("%,d", input.getNumberOfSimulations()));
        System.out.println("Option Type:          " + input.getOptionType());
        if (input.getSeed() != null) {
            System.out.println("Random Seed:          " + input.getSeed());
        }
        System.out.println();

        // Create and use the pricing engine
        PricingEngineImpl engine = new PricingEngineImpl();

        System.out.println("=== Running Monte Carlo Simulation ===");
        System.out.println("Engine: " + engine.getEngineName());

        // Calculate option price with or without statistics
        PricingResult result;
        if (args.withStats || args.convergence) {
            result = engine.calculatePriceWithStatistics(input);
        } else {
            result = engine.calculatePrice(input);
        }

        // Display results
        System.out.println();
        System.out.println("=== Pricing Results ===");
        System.out.println(result.getSummary());
        System.out.println("Detailed: " + result.toString());
        System.out.println("Engine Stats: " + engine.getLastCalculationSummary());

        // Additional insights for educational purposes
        System.out.println();
        System.out.println("=== Educational Insights ===");
        double underlyingPrice = input.getStockPrice();
        double moneyness = underlyingPrice / input.getStrikePrice();
        System.out.printf("Moneyness Ratio (S/K): %.3f %s%n",
            moneyness, moneyness > 1 ? "(ITM Call)" : moneyness < 1 ? "(ITM Put)" : "(ATM)");

        double timePremium = result.getOptionPrice() -
            Math.max(0, underlyingPrice - input.getStrikePrice()) * Math.exp(-input.getRiskFreeRate() * input.getTimeToMaturity());
        System.out.printf("Time Value: $%.4f%n", Math.max(0, timePremium));

        // Black-Scholes comparison
        if (args.compareBs) {
            System.out.println();
            System.out.println("=== Black-Scholes Comparison ===");
            double bsPrice = com.panamamatrix.finance.BlackScholesPricer.calculatePrice(input);
            System.out.printf("Black-Scholes Price:  $%.6f%n", bsPrice);
            System.out.printf("Monte Carlo Price:    $%.6f%n", result.getOptionPrice());
            double absError = Math.abs(result.getOptionPrice() - bsPrice);
            double pctError = (bsPrice != 0) ? (absError / bsPrice) * 100 : 0;
            System.out.printf("Absolute Error:       $%.6f%n", absError);
            System.out.printf("Percentage Error:     %.4f%%%n", pctError);

            // Check if BS price falls within Monte Carlo confidence interval
            if (result.hasStatistics()) {
                boolean withinCI = result.getCiLower() <= bsPrice && bsPrice <= result.getCiUpper();
                System.out.printf("BS in 95%% CI:        %s%n", withinCI ? "✅ YES" : "❌ NO");
                System.out.printf("95%% CI:               [$%.4f, $%.4f]%n", result.getCiLower(), result.getCiUpper());
            }
        }

        // Convergence analysis
        if (args.convergence) {
            System.out.println();
            System.out.println("=== Convergence Analysis ===");
            System.out.println("Running simulations at increasing N to show error reduction...");
            System.out.println();

            PricingResult[] convergenceResults = engine.runConvergenceAnalysis(input);
            double bsPrice = com.panamamatrix.finance.BlackScholesPricer.calculatePrice(input);

            System.out.printf("%-12s %12s %12s %12s %12s %10s%n",
                "N", "MC Price", "BS Price", "Abs Error", "Pct Error", "In CI?");
            System.out.println("------------------------------------------------------------------------");

            for (PricingResult convResult : convergenceResults) {
                double mcPrice = convResult.getOptionPrice();
                double absError = Math.abs(mcPrice - bsPrice);
                double pctError = (bsPrice != 0) ? (absError / bsPrice) * 100 : 0;
                String inCI = convResult.hasStatistics() &&
                              convResult.getCiLower() <= bsPrice && bsPrice <= convResult.getCiUpper() ? "✅" : "❌";

                System.out.printf("%-12d $%11.4f $%11.4f $%11.6f %9.4f%% %s%n",
                    convResult.getNumberOfSimulations(), mcPrice, bsPrice, absError, pctError, inCI);
            }

            System.out.println();
            System.out.println("Theoretical convergence rate: O(1/√N) - error should decrease by ~√10 ≈ 3.16x per decade");
        }
    }

    /**
     * Prints help text and exits.
     */
    private static void printHelpAndExit() {
        System.out.println(HELP_TEXT);
        System.exit(0);
    }

    /**
     * Simple class to hold parsed command line arguments.
     */
    private static class AppArguments {
        double stockPrice = -1;
        double strikePrice = -1;
        double riskFreeRate = 0.0;
        double volatility = -1;
        double timeToMaturity = -1;
        long numberOfSimulations = -1;
        OptionType optionType = null;
        Long seed = null;
        boolean withStats = false;
        boolean convergence = false;
        boolean compareBs = false;
    }
}
