package com.panamamatrix.memory;

import com.panamamatrix.model.MarketParameters;
import com.panamamatrix.model.PricingConfiguration;
import com.panamamatrix.model.OptionType;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.lang.foreign.Arena;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * JUnit 5 tests for {@link ForeignMemoryManager}.
 *
 * <p>Tests cover:
 * 1. Arena allocation and MarketParameters read/write
 * 2. PricingConfiguration allocation and read/write
 * 3. MemoryLayout definitions and byte sizes
 * 4. Read/write helper methods for doubles, longs, ints
 * 5. Invalid segment handling (null, empty)
 * 6. Arena lifecycle management
 * 7. Integration with Module 1 domain models
 */
class ForeignMemoryManagerTest {

    private static final long TEST_SEED = 42L;
    private static final MarketParameters TEST_PARAMS =
        new MarketParameters(100.0, 100.0, 0.05, 0.2, 1.0);
    private static final PricingConfiguration TEST_CONFIG =
        new PricingConfiguration(100_000L, TEST_SEED, OptionType.CALL);

    @Nested
    @DisplayName("MarketParameters allocation and read/write")
    class MarketParametersTests {

        @Test
        @DisplayName("allocateMarketParameters creates segment with correct data")
        void allocateMarketParameters_writesCorrectValues() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                MemorySegment segment = ForeignMemoryManager.allocateMarketParameters(arena, TEST_PARAMS);

                assertNotNull(segment, "Segment should not be null");
                assertTrue(ForeignMemoryManager.isValidSegment(segment),
                    "Segment should be valid");

                Optional<MarketParameters> readParams = ForeignMemoryManager.readMarketParameters(segment);
                assertTrue(readParams.isPresent(), "Should read back MarketParameters");

                MarketParameters parsed = readParams.get();
                assertEquals(TEST_PARAMS.stockPrice(), parsed.stockPrice(),
                    "stockPrice should match");
                assertEquals(TEST_PARAMS.strikePrice(), parsed.strikePrice(),
                    "strikePrice should match");
                assertEquals(TEST_PARAMS.riskFreeRate(), parsed.riskFreeRate(),
                    "riskFreeRate should match");
                assertEquals(TEST_PARAMS.volatility(), parsed.volatility(),
                    "volatility should match");
                assertEquals(TEST_PARAMS.timeToMaturity(), parsed.timeToMaturity(),
                    "timeToMaturity should match");
            }
        }

        @Test
        @DisplayName("readMarketParameters returns empty for null segment")
        void readMarketParameters_nullSegment_returnsEmpty() {
            Optional<MarketParameters> result = ForeignMemoryManager.readMarketParameters(null);
            assertTrue(result.isEmpty(), "Should return empty for null segment");
        }

        @Test
        @DisplayName("readMarketParameters throws on segment size mismatch")
        void readMarketParameters_layoutMismatch_throwsException() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                // A segment whose size does not match the MarketParameters layout (40 bytes).
                MemorySegment segment = arena.allocate(ValueLayout.JAVA_INT);

                assertThrows(IllegalArgumentException.class,
                    () -> ForeignMemoryManager.readMarketParameters(segment),
                    "Should throw on segment size mismatch");
            }
        }

        @Test
        @DisplayName("allocateMarketParameters rejects null params")
        void allocateMarketParameters_nullParams_throws() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                assertThrows(IllegalArgumentException.class,
                    () -> ForeignMemoryManager.allocateMarketParameters(arena, null),
                    "Should throw on null params");
            }
        }
    }

    @Nested
    @DisplayName("PricingConfiguration allocation and read/write")
    class PricingConfigurationTests {

        @Test
        @DisplayName("allocatePricingConfiguration writes correct values")
        void allocatePricingConfiguration_writesCorrectValues() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                MemorySegment segment = ForeignMemoryManager.allocatePricingConfiguration(arena, TEST_CONFIG);

                assertNotNull(segment, "Segment should not be null");
                assertTrue(ForeignMemoryManager.isValidSegment(segment),
                    "Segment should be valid");

                Optional<PricingConfiguration> readConfig =
                    ForeignMemoryManager.readPricingConfiguration(segment);
                assertTrue(readConfig.isPresent(), "Should read back PricingConfiguration");

                PricingConfiguration parsed = readConfig.get();
                assertEquals(TEST_CONFIG.numberOfSimulations(), parsed.numberOfSimulations(),
                    "numberOfSimulations should match");
                assertEquals(TEST_CONFIG.seed(), parsed.seed(),
                    "seed should match");
                assertTrue(parsed.isReproducible(), "should be reproducible with seed");
                assertEquals(TEST_CONFIG.optionType(), parsed.optionType(),
                    "optionType should match");
            }
        }

        @Test
        @DisplayName("readPricingConfiguration returns empty for null segment")
        void readPricingConfiguration_nullSegment_returnsEmpty() {
            Optional<PricingConfiguration> result = ForeignMemoryManager.readPricingConfiguration(null);
            assertTrue(result.isEmpty(), "Should return empty for null segment");
        }

        @Test
        @DisplayName("PricingConfiguration with PUT option type")
        void pricingConfigurationWithPut_roundTripsCorrectly() {
            PricingConfiguration putConfig = new PricingConfiguration(50_000L, null, OptionType.PUT);
            try (Arena arena = ForeignMemoryManager.arena()) {
                MemorySegment segment = ForeignMemoryManager.allocatePricingConfiguration(arena, putConfig);
                Optional<PricingConfiguration> readConfig =
                    ForeignMemoryManager.readPricingConfiguration(segment);

                assertTrue(readConfig.isPresent(), "Should read back PUT configuration");
                PricingConfiguration parsed = readConfig.get();
                assertEquals(putConfig.numberOfSimulations(), parsed.numberOfSimulations(),
                    "numberOfSimulations should match");
                assertFalse(parsed.isReproducible(), "should not be reproducible without seed");
                assertNull(parsed.seed(), "seed should be null when not reproducible");
                assertEquals(OptionType.PUT, parsed.optionType(),
                    "optionType should be PUT");
            }
        }

        @Test
        @DisplayName("allocatePricingConfiguration rejects null config")
        void allocatePricingConfiguration_nullConfig_throws() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                assertThrows(IllegalArgumentException.class,
                    () -> ForeignMemoryManager.allocatePricingConfiguration(arena, null),
                    "Should throw on null config");
            }
        }
    }

    @Nested
    @DisplayName("Read/write helper methods")
    class ReadWriteHelperTests {

        @Test
        @DisplayName("readDouble returns NaN for null segment")
        void readDouble_nullSegment_returnsNaN() {
            double result = ForeignMemoryManager.readDouble(null, ForeignMemoryManager.marketParametersLayout(),
                "stockPrice");
            assertTrue(Double.isNaN(result), "Should return NaN for null segment");
        }

        @Test
        @DisplayName("writeDouble writes and reads back correct value")
        void writeDouble_roundTrip_preservesValue() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                StructLayout layout = MemoryLayout.structLayout(
                    ValueLayout.JAVA_DOUBLE.withName("value"));
                MemorySegment segment = arena.allocate(layout);

                ForeignMemoryManager.writeDouble(segment, layout, "value", 3.14159);
                double readBack = ForeignMemoryManager.readDouble(segment, layout, "value");

                assertEquals(3.14159, readBack, 1e-10, "Value should round-trip correctly");
            }
        }

        @Test
        @DisplayName("readLong returns 0 for null segment")
        void readLong_nullSegment_returnsZero() {
            long result = ForeignMemoryManager.readLong(null,
                ForeignMemoryManager.pricingConfigurationLayout(), "numberOfSimulations");
            assertEquals(0, result, "Should return 0 for null segment");
        }

        @Test
        @DisplayName("writeLong and readLong round-trip correctly")
        void writeLong_roundTrip_preservesValue() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                StructLayout layout = MemoryLayout.structLayout(
                    ValueLayout.JAVA_LONG.withName("value"));
                MemorySegment segment = arena.allocate(layout);

                ForeignMemoryManager.writeLong(segment, layout, "value", TEST_SEED);
                long readBack = ForeignMemoryManager.readLong(segment, layout, "value");

                assertEquals(TEST_SEED, readBack, "Long value should round-trip correctly");
            }
        }

        @Test
        @DisplayName("readInt returns 0 for null segment")
        void readInt_nullSegment_returnsZero() {
            int result = ForeignMemoryManager.readInt(null,
                ForeignMemoryManager.pricingConfigurationLayout(), "optionType");
            assertEquals(0, result, "Should return 0 for null segment");
        }

        @Test
        @DisplayName("writeInt and readInt round-trip correctly")
        void writeInt_roundTrip_preservesValue() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                StructLayout layout = MemoryLayout.structLayout(
                    ValueLayout.JAVA_INT.withName("value"));
                MemorySegment segment = arena.allocate(layout);

                ForeignMemoryManager.writeInt(segment, layout, "value", 1); // CALL
                int readBack = ForeignMemoryManager.readInt(segment, layout, "value");

                assertEquals(1, readBack, "Int value should round-trip correctly");
            }
        }
    }

    @Nested
    @DisplayName("MemoryLayout definitions")
    class MemoryLayoutTests {

        @Test
        @DisplayName("marketParametersLayout has expected byte size")
        void marketParametersLayout_byteSize() {
            StructLayout layout = ForeignMemoryManager.marketParametersLayout();
            assertEquals(40, layout.byteSize(),
                "MarketParameters layout should be 40 bytes (5 doubles * 8 bytes)");
        }

        @Test
        @DisplayName("pricingConfigurationLayout has expected byte size")
        void pricingConfigurationLayout_byteSize() {
            StructLayout layout = ForeignMemoryManager.pricingConfigurationLayout();
            assertEquals(24, layout.byteSize(),
                "PricingConfiguration layout should be 24 bytes (8+8+4+4 padding)");
        }

        @Test
        @DisplayName("marketParametersLayout has expected member layouts")
        void marketParametersLayout_members() {
            StructLayout layout = ForeignMemoryManager.marketParametersLayout();
            assertEquals(5, layout.memberLayouts().size(),
                "MarketParameters layout should have 5 members");
            assertTrue(layout.memberLayouts().get(0) instanceof ValueLayout,
                "stockPrice member should be a ValueLayout (double)");
        }

        @Test
        @DisplayName("pricingConfigurationLayout has expected member layouts")
        void pricingConfigurationLayout_members() {
            StructLayout layout = ForeignMemoryManager.pricingConfigurationLayout();
            assertEquals(4, layout.memberLayouts().size(),
                "PricingConfiguration layout should have 3 members + 1 padding");
            assertTrue(layout.memberLayouts().get(0) instanceof ValueLayout,
                "numberOfSimulations member should be a ValueLayout (long)");
            assertTrue(layout.memberLayouts().get(2) instanceof ValueLayout,
                "optionType member should be a ValueLayout (int)");
        }
    }

    @Nested
    @DisplayName("Arena lifecycle management")
    class ArenaLifecycleTests {

        @Test
        @DisplayName("arena() returns a valid Arena")
        void arena_returnsValidArena() {
            try (Arena arena = ForeignMemoryManager.arena()) {
                assertNotNull(arena, "Arena should not be null");
                // Arena is implicitly closed by try-with-resources.
            }
        }

        @Test
        @DisplayName("demonstrateOffHeapUsage properly cleans up arena")
        void demonstrateOffHeapUsage_closesArena() {
            String result = ForeignMemoryManager.demonstrateOffHeapUsage();
            assertNotNull(result, "Result should not be null");
            assertTrue(result.contains("Stock Price"), "Result should contain stock price info");
        }

        @Test
        @DisplayName("demonstrateConfigurationLayout properly cleans up arena")
        void demonstrateConfigurationLayout_closesArena() {
            String result = ForeignMemoryManager.demonstrateConfigurationLayout();
            assertNotNull(result, "Result should not be null");
            assertTrue(result.contains("Number of Simulations"),
                "Result should contain simulations info");
        }
    }

    @Nested
    @DisplayName("Integration with Module 1 domain models")
    class IntegrationTests {

        @ParameterizedTest
        @MethodSource("provideMarketParametersRoundTrip")
        @DisplayName("MarketParameters round-trip through off-heap memory")
        void marketParametersRoundTrip(MarketParameters params) {
            try (Arena arena = ForeignMemoryManager.arena()) {
                MemorySegment segment = ForeignMemoryManager.allocateMarketParameters(arena, params);
                Optional<MarketParameters> readParams = ForeignMemoryManager.readMarketParameters(segment);

                assertTrue(readParams.isPresent(), "Should read back params for " + params);
                MarketParameters parsed = readParams.get();
                assertEquals(params.stockPrice(), parsed.stockPrice(), 1e-10,
                    "stockPrice should match after round-trip");
                assertEquals(params.strikePrice(), parsed.strikePrice(), 1e-10,
                    "strikePrice should match after round-trip");
                assertEquals(params.riskFreeRate(), parsed.riskFreeRate(), 1e-10,
                    "riskFreeRate should match after round-trip");
                assertEquals(params.volatility(), parsed.volatility(), 1e-10,
                    "volatility should match after round-trip");
                assertEquals(params.timeToMaturity(), parsed.timeToMaturity(), 1e-10,
                    "timeToMaturity should match after round-trip");
            }
        }

        static Stream<MarketParameters> provideMarketParametersRoundTrip() {
            return Stream.of(
                new MarketParameters(100.0, 100.0, 0.05, 0.2, 1.0),
                new MarketParameters(50.0, 100.0, 0.03, 0.15, 0.5),
                new MarketParameters(150.0, 120.0, 0.07, 0.25, 2.0),
                new MarketParameters(80.0, 95.0, -0.01, 0.30, 0.75)
            );
        }

        @ParameterizedTest
        @MethodSource("providePricingConfigurationsRoundTrip")
        @DisplayName("PricingConfiguration round-trip through off-heap memory")
        void pricingConfigurationRoundTrip(PricingConfiguration config) {
            try (Arena arena = ForeignMemoryManager.arena()) {
                MemorySegment segment = ForeignMemoryManager.allocatePricingConfiguration(arena, config);
                Optional<PricingConfiguration> readConfig =
                    ForeignMemoryManager.readPricingConfiguration(segment);

                assertTrue(readConfig.isPresent(), "Should read back config for " + config);
                PricingConfiguration parsed = readConfig.get();
                assertEquals(config.numberOfSimulations(), parsed.numberOfSimulations(),
                    "numberOfSimulations should match after round-trip");
                assertEquals(config.optionType(), parsed.optionType(),
                    "optionType should match after round-trip");
                assertEquals(config.isReproducible(), parsed.isReproducible(),
                    "isReproducible should match after round-trip");
                assertEquals(config.seed(), parsed.seed(),
                    "seed should match after round-trip");
            }
        }

        static Stream<PricingConfiguration> providePricingConfigurationsRoundTrip() {
            return Stream.of(
                new PricingConfiguration(100_000L, 42L, OptionType.CALL),
                new PricingConfiguration(50_000L, null, OptionType.PUT),
                new PricingConfiguration(1_000_000L, 12345L, OptionType.CALL),
                new PricingConfiguration(1000L, null, OptionType.PUT)
            );
        }
    }
}
