package com.panamamatrix.finance;

import com.panamamatrix.engine.PricingEngineImpl;
import com.panamamatrix.model.OptionType;
import com.panamamatrix.model.PricingInput;
import com.panamamatrix.model.PricingResult;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Day 3 features:
 * 1. Black-Scholes analytical benchmark comparison
 * 2. Standard Error & 95% Confidence Interval statistics
 * 3. Convergence analysis behavior
 */
public class Day3FeaturesTest {

    private static final double EPSILON = 1e-4; // Accuracy threshold for tests

    @Test
    void testBlackScholesPricer_ATMCallOption() {
        // ATM Call: S=100, K=100, r=5%, σ=20%, T=1yr
        PricingInput input = PricingInput.create(100.0, 100.0, 0.05, 0.2, 1.0, 10000, OptionType.CALL);
        double bsPrice = BlackScholesPricer.calculatePrice(input);

        // Theoretical Black-Scholes call price for S=100, K=100, r=5%, σ=20%, T=1 is approx $10.4506
        assertEquals(10.4506, bsPrice, 0.01, "BS ATM call price should match theoretical value ~$10.45");
    }

    @Test
    void testBlackScholesPricer_ATMPutOption() {
        // ATM Put: S=100, K=100, r=5%, σ=20%, T=1yr
        PricingInput input = PricingInput.create(100.0, 100.0, 0.05, 0.2, 1.0, 10000, OptionType.PUT);
        double bsPrice = BlackScholesPricer.calculatePrice(input);

        // Theoretical Black-Scholes put price for S=100, K=100, r=5%, σ=20%, T=1 is approx $5.5735
        assertEquals(5.5735, bsPrice, 0.01, "BS ATM put price should match theoretical value ~$5.57");
    }

    @Test
    void testPutCallParity() {
        // Put-Call Parity: C - P = S - K * e^(-rT)
        double S = 100.0;
        double K = 100.0;
        double r = 0.05;
        double sigma = 0.2;
        double T = 1.0;

        PricingInput callInput = PricingInput.create(S, K, r, sigma, T, 10000, OptionType.CALL);
        PricingInput putInput = PricingInput.create(S, K, r, sigma, T, 10000, OptionType.PUT);

        double callPrice = BlackScholesPricer.calculatePrice(callInput);
        double putPrice = BlackScholesPricer.calculatePrice(putInput);

        double lhs = callPrice - putPrice;
        double rhs = S - K * Math.exp(-r * T);

        assertEquals(lhs, rhs, 1e-6, "Put-Call Parity must hold exactly for Black-Scholes pricer");
    }

    @Test
    void testStandardErrorAndConfidenceInterval() {
        PricingInput input = PricingInput.create(100.0, 100.0, 0.05, 0.2, 1.0, 10000, OptionType.CALL, 42L);
        PricingEngineImpl engine = new PricingEngineImpl();

        PricingResult result = engine.calculatePriceWithStatistics(input);

        assertTrue(result.hasStatistics(), "Result should contain statistics");
        assertNotNull(result.getStandardError(), "Standard error should not be null");
        assertTrue(result.getStandardError() > 0, "Standard error should be positive");

        double bsPrice = BlackScholesPricer.calculatePrice(input);
        assertTrue(result.getCiLower() <= result.getOptionPrice(), "CI lower bound <= price");
        assertTrue(result.getCiUpper() >= result.getOptionPrice(), "CI upper bound >= price");

        // 95% CI contains true Black-Scholes price
        assertTrue(bsPrice >= result.getCiLower() && bsPrice <= result.getCiUpper(),
            "Black-Scholes analytical price should fall within 95% confidence interval");
    }

    @Test
    void testConvergenceAnalysis_reducesErrorWithN() {
        PricingInput input = PricingInput.create(100.0, 100.0, 0.05, 0.2, 1.0, 1000, OptionType.CALL, 12345L);
        PricingEngineImpl engine = new PricingEngineImpl();

        PricingResult[] convergenceResults = engine.runConvergenceAnalysis(input);

        assertEquals(5, convergenceResults.length, "Should compute results at 5 simulation steps");
        assertEquals(100, convergenceResults[0].getNumberOfSimulations());
        assertEquals(1_000_000, convergenceResults[4].getNumberOfSimulations());

        // Standard error should strictly decrease as N increases
        assertTrue(convergenceResults[0].getStandardError() > convergenceResults[2].getStandardError(),
            "Standard error at N=100 should be larger than at N=10,000");
        assertTrue(convergenceResults[2].getStandardError() > convergenceResults[4].getStandardError(),
            "Standard error at N=10,000 should be larger than at N=1,000,000");
    }
}
