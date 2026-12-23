package com.panamamatrix.engine;

import com.panamamatrix.model.PricingInput;
import com.panamamatrix.model.PricingResult;
import com.panamamatrix.model.OptionType;
import com.panamamatrix.exception.InvalidPricingInputException;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for PricingEngineImpl.
 *
 * These tests demonstrate:
 * 1. JUNIT 5 BASICS: @Test, assert methods, test organization
 * 2. TEST ARRANGEMENT: Setup in @Test methods (given-when-then)
 * 3. ASSERTION TECHNIQUES: different ways to verify behavior
 * 4. EXCEPTION TESTING: verifying exceptions are thrown
 * 5. FIXED SEED TESTING: reproducible results
 *
 * Why test the PricingEngineImpl separately from MonteCarloPricer?
 * - Integration testing: verify the whole flow works
 * - Mock dependency: can test PricingEngine with a mock MonteCarloPricer
 * - Contract testing: ensures interface is implemented correctly
 */
public class PricingEngineTest {

    // Test constant for reproducible testing
    private static final long TEST_SEED = 12345L;

    /**
     * Helper method to create valid PricingInput for testing.
     */
    private PricingInput createTestInput(double stockPrice, double strikePrice,
                                         double riskFreeRate, double volatility,
                                         double timeToMaturity, long simulations,
                                         OptionType optionType) {
        return PricingInput.create(
            stockPrice, strikePrice, riskFreeRate, volatility,
            timeToMaturity, simulations, optionType
        );
    }

    @Test
    void testCalculateCallOptionPrice_basic() {
        // Arrange (setup)
        PricingInput input = createTestInput(
            100.0,  // S = $100
            100.0,  // K = $100 (at-the-money)
            0.05,   // r = 5%
            0.2,    // σ = 20%
            1.0,    // T = 1 year
            10000,  // N = 10,000 simulations
            OptionType.CALL
        );

        PricingEngineImpl engine = new PricingEngineImpl();

        // Act (test)
        PricingResult result = engine.calculatePrice(input);

        // Assert (verify)
        assertNotNull(result, "Result should not be null");
        assertEquals(OptionType.CALL, result.getOptionType(),
            "Option type should match input");
        assertEquals(10000, result.getNumberOfSimulations(),
            "Number of simulations should match input");
        assertTrue(result.getOptionPrice() >= 0, "Option price should be non-negative");
        assertTrue(result.getExecutionTimeMs() > 0, "Execution time should be positive");
        assertEquals(engine.getEngineName(), "Monte Carlo Pricer",
            "Engine name should match Monte Carlo Pricer");
    }

    @Test
    void testCalculatePutOptionPrice_basic() {
        // Arrange
        PricingInput input = createTestInput(
            90.0,   // S = $90 (below strike)
            100.0,  // K = $100
            0.03,   // r = 3%
            0.25,   // σ = 25%
            0.5,    // T = 0.5 years
            5000,   // N = 5,000 simulations
            OptionType.PUT
        );

        PricingEngineImpl engine = new PricingEngineImpl();

        // Act
        PricingResult result = engine.calculatePrice(input);

        // Assert
        assertNotNull(result);
        assertEquals(OptionType.PUT, result.getOptionType());
        assertEquals(5000, result.getNumberOfSimulations());
        // Put price should be >= intrinsic value (K*e^(-rT) - S) when ITM
        double intrinsicValue = Math.max(0, input.getStrikePrice() * Math.exp(-input.getRiskFreeRate() * input.getTimeToMaturity()) - input.getStockPrice());
        assertTrue(result.getOptionPrice() >= intrinsicValue * 0.9,
            "Put price should be at least near intrinsic value");
        assertTrue(result.getExecutionTimeMs() > 0);
        assertEquals(engine.getEngineName(), "Monte Carlo Pricer");
    }

    @Test
    void testCalculatePutOptionPrice_whenInTheMoney() {
        // Test scenario where PUT is in-the-money (K > S)
        PricingInput input = createTestInput(
            80.0,   // S = $80
            100.0,  // K = $100
            0.02,   // r = 2%
            0.15,   // σ = 15%
            2.0,    // T = 2 years
            20000,  // N = 20,000 simulations
            OptionType.PUT
        );

        PricingEngineImpl engine = new PricingEngineImpl();

        PricingResult result = engine.calculatePrice(input);

        // For a deep in-the-money put, price should be at least intrinsic value
        double intrinsicValue = input.getStrikePrice() * Math.exp(-input.getRiskFreeRate() * input.getTimeToMaturity()) - input.getStockPrice();
        assertTrue(result.getOptionPrice() >= intrinsicValue * 0.9,
            "Put price should be close to intrinsic value for deep ITM option");
    }

    @Test
    void testInputValidation_throwsExceptionForNullInput() {
        // Arrange
        PricingEngineImpl engine = new PricingEngineImpl();

        // Act & Assert
        InvalidPricingInputException exception = assertThrows(
            InvalidPricingInputException.class,
            () -> engine.calculatePrice(null),
            "Should throw exception for null input"
        );
        assertTrue(exception.getMessage().contains("cannot be null"),
            "Exception message should mention null input");
    }

    @Test
    void testInputValidation_throwsExceptionForNegativeStockPrice() {
        // Arrange - Try to create input with invalid data
        // (Note: PricingInput.create validates, so we can't easily test via public API)
        // Instead we'll test that engine properly handles exceptions from MonteCarloPricer

        PricingEngineImpl engine = new PricingEngineImpl();

        // This should fail during pricing, not during input creation
        // We'll test this by trying to calculate with parameters that cause issues

        // For now, test that invalid input throws appropriate exception
        assertThrows(InvalidPricingInputException.class, () -> {
            PricingInput.create(-100, 100, 0.05, 0.2, 1.0, 1000, OptionType.CALL);
        });
    }

    @Test
    void testCalculatePrice_returnsResultWithCorrectMetadata() {
        // Arrange
        PricingInput input = createTestInput(
            150.0,  // S
            140.0,  // K
            0.08,   // r
            0.30,   // σ
            0.25,   // T
            50000,  // N
            OptionType.CALL
        );

        PricingEngineImpl engine = new PricingEngineImpl();

        // Act
        PricingResult result = engine.calculatePrice(input);

        // Assert metadata
        assertEquals("Monte Carlo Pricer", engine.getEngineName());
        assertEquals(50000, engine.getLastNumberOfSimulations());
        assertEquals(50000, result.getNumberOfSimulations());
        assertEquals(result.getExecutionTimeMs(), engine.getLastExecutionTimeMs());
        assertEquals(input.getOptionType(), result.getOptionType());

        // Verify execution time is reasonable (should complete within a few seconds)
        assertTrue(result.getExecutionTimeMs() < 10000,
            "Execution should complete within 10 seconds for 50k simulations");
    }

    @Test
    void testEngineName_and_StatusMethods() {
        // Arrange
        PricingEngineImpl engine = new PricingEngineImpl();

        // Before any calculation
        assertEquals("Not calculated", engine.getEngineName());
        assertEquals(0, engine.getLastNumberOfSimulations());
        assertEquals(0, engine.getLastExecutionTimeMs());
        assertEquals("Engine: Not calculated | Simulations: 0 | Time: 0 ms",
            engine.getLastCalculationSummary());

        // Create input and calculate
        PricingInput input = createTestInput(100, 100, 0.05, 0.2, 1.0, 1000, OptionType.CALL);
        engine.calculatePrice(input);

        // After calculation
        assertEquals("Monte Carlo Pricer", engine.getEngineName());
        assertEquals(1000, engine.getLastNumberOfSimulations());
        assertTrue(engine.getLastExecutionTimeMs() > 0);
        // Check that summary contains the right info (formatted with commas for thousands)
        String summary = engine.getLastCalculationSummary();
        assertTrue(summary.contains("Monte Carlo Pricer"));
        assertTrue(summary.contains("1,000"));  // Number formatted with comma
        assertTrue(summary.contains(String.valueOf(engine.getLastExecutionTimeMs())));
    }

    @Test
    void testResultToString_and_Summary() {
        // Arrange
        PricingInput input = createTestInput(
            100.0, 99.0, 0.05, 0.2, 1.0, 1000, OptionType.CALL
        );

        PricingEngineImpl engine = new PricingEngineImpl();
        PricingResult result = engine.calculatePrice(input);

        // Assert string formatting
        String resultString = result.toString();
        assertTrue(resultString.contains("optionPrice=") && resultString.contains("simulations=") &&
            resultString.contains("executionTimeMs=") && resultString.contains("optionType=CALL"),
            "toString should contain all key information");

        // Assert summary method
        String summary = result.getSummary();
        // Summary format: "Option Price: $X.XXXX | Type: CALL | Simulations: X | Time: X sec"
        assertTrue(summary.contains("Option Price: $") && summary.contains("Type: CALL") &&
            summary.contains("Simulations:"), "Summary should be human-readable");
    }

    @Test
    void testReproducibility_withFixedSeed() {
        // Arrange - Create two inputs with identical parameters AND identical seed
        long seed = 424242L;
        PricingInput input1 = PricingInput.create(
            100.0, 100.0, 0.05, 0.2, 1.0, 10000, OptionType.CALL, seed
        );
        PricingInput input2 = PricingInput.create(
            100.0, 100.0, 0.05, 0.2, 1.0, 10000, OptionType.CALL, seed
        );

        PricingEngineImpl engine = new PricingEngineImpl();

        // Act
        PricingResult result1 = engine.calculatePrice(input1);
        PricingResult result2 = engine.calculatePrice(input2);

        // Assert - Prices must be EXACTLY identical when using the same seed
        assertEquals(result1.getOptionPrice(), result2.getOptionPrice(), 1e-10,
            "Calculations with identical seeds must produce identical results");
    }

    @Test
    void testDifference_withoutSeed() {
        // Arrange - Create two inputs without seeds
        PricingInput input1 = PricingInput.create(
            100.0, 100.0, 0.05, 0.2, 1.0, 1000, OptionType.CALL
        );
        PricingInput input2 = PricingInput.create(
            100.0, 100.0, 0.05, 0.2, 1.0, 1000, OptionType.CALL
        );

        PricingEngineImpl engine = new PricingEngineImpl();

        // Act
        PricingResult result1 = engine.calculatePrice(input1);
        PricingResult result2 = engine.calculatePrice(input2);

        // Assert - With small simulation counts and no seed, results should differ slightly
        // (Note: there's an astronomically small chance they're identical, but practically never)
        assertNotEquals(result1.getOptionPrice(), result2.getOptionPrice(),
            "Calculations without seed should produce slightly different results due to randomness");
    }
}