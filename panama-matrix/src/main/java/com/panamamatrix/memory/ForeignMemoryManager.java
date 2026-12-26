package com.panamamatrix.memory;

import com.panamamatrix.model.MarketParameters;
import com.panamamatrix.model.PricingConfiguration;
import com.panamamatrix.model.OptionType;

import java.lang.foreign.Arena;
import java.lang.foreign.MemoryLayout;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.StructLayout;
import java.lang.foreign.ValueLayout;
import java.util.Optional;

/**
 * Off-heap memory management component using Java's Foreign Function &amp; Memory (FFM) API.
 *
 * <p>This module provides reusable off-heap memory management primitives that:
 * - Use {@link Arena} for automatic memory lifecycle management
 * - Provide {@link MemorySegment} access for structured market data
 * - Define {@link StructLayout} schemas compatible with Module 1 domain models
 * - Support read/write operations for pricing data without copying to heap
 * - Integrate with Module 1 pricing engine and prepare for Module 3 SIMD operations
 *
 * <p>Key design principles:
 * - Memory is managed within {@link Arena} instances that auto-close
 * - {@link StructLayout} describes the structure of pricing data
 * - {@link MemorySegment} provides zero-copy access to off-heap memory
 * - No manual deallocation needed; arena lifetime governs memory freedom
 * - Thread-safe arena usage patterns for concurrent pricing calculations
 */
public final class ForeignMemoryManager {

    /** Prevent instantiation - utility class */
    private ForeignMemoryManager() {}

    /**
     * Creates a new shared arena with default settings.
     * The arena must be closed to deallocate its memory.
     *
     * @return a new {@link Arena} instance
     */
    public static Arena arena() {
        return Arena.ofShared();
    }

    /**
     * Defines the {@link StructLayout} for {@link MarketParameters}.
     * This layout describes the memory layout of market parameters in off-heap memory:
     * - stockPrice: double (8 bytes)
     * - strikePrice: double (8 bytes)
     * - riskFreeRate: double (8 bytes)
     * - volatility: double (8 bytes)
     * - timeToMaturity: double (8 bytes)
     * Total: 40 bytes
     *
     * @return {@link StructLayout} for MarketParameters
     */
    public static StructLayout marketParametersLayout() {
        return MemoryLayout.structLayout(
            ValueLayout.JAVA_DOUBLE.withName("stockPrice"),
            ValueLayout.JAVA_DOUBLE.withName("strikePrice"),
            ValueLayout.JAVA_DOUBLE.withName("riskFreeRate"),
            ValueLayout.JAVA_DOUBLE.withName("volatility"),
            ValueLayout.JAVA_DOUBLE.withName("timeToMaturity")
        );
    }

    /**
     * Defines the {@link StructLayout} for {@link PricingConfiguration}.
     * This layout describes the memory layout of pricing configuration in off-heap memory:
     * - numberOfSimulations: long (8 bytes)
     * - seed: long (8 bytes), 0 when null
     * - optionType: int (4 bytes), 0=CALL, 1=PUT
     * - padding (4 bytes) for struct alignment
     * Total: 24 bytes
     *
     * @return {@link StructLayout} for PricingConfiguration
     */
    public static StructLayout pricingConfigurationLayout() {
        return MemoryLayout.structLayout(
            ValueLayout.JAVA_LONG.withName("numberOfSimulations"),
            ValueLayout.JAVA_LONG.withName("seed"),
            ValueLayout.JAVA_INT.withName("optionType"),
            MemoryLayout.paddingLayout(4)
        );
    }

    /**
     * Allocates a MarketParameters structure in the given arena and fills it with values.
     *
     * @param arena  the arena in which to allocate memory
     * @param params the market parameters to populate
     * @return a {@link MemorySegment} pointing to the allocated and populated data
     * @throws IllegalArgumentException if params is null
     */
    public static MemorySegment allocateMarketParameters(Arena arena, MarketParameters params) {
        if (params == null) {
            throw new IllegalArgumentException("MarketParameters cannot be null");
        }
        StructLayout layout = marketParametersLayout();
        MemorySegment segment = arena.allocate(layout);

        // Write market parameter values to the segment using byte offsets from the layout.
        segment.set(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("stockPrice")), params.stockPrice());
        segment.set(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("strikePrice")), params.strikePrice());
        segment.set(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("riskFreeRate")), params.riskFreeRate());
        segment.set(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("volatility")), params.volatility());
        segment.set(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("timeToMaturity")), params.timeToMaturity());

        return segment;
    }

    /**
     * Reads a MarketParameters structure from the given {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment} containing market parameters
     * @return an {@link Optional} containing the parsed values, or empty if segment is null
     * @throws IllegalArgumentException if the segment size does not match the MarketParameters layout
     */
    public static Optional<MarketParameters> readMarketParameters(MemorySegment segment) {
        if (segment == null) {
            return Optional.empty();
        }

        StructLayout layout = marketParametersLayout();
        if (segment.byteSize() != layout.byteSize()) {
            throw new IllegalArgumentException(
                "Segment size does not match MarketParameters layout. Expected: " + layout.byteSize()
                    + " bytes, Got: " + segment.byteSize() + " bytes");
        }

        double stockPrice = segment.get(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("stockPrice")));
        double strikePrice = segment.get(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("strikePrice")));
        double riskFreeRate = segment.get(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("riskFreeRate")));
        double volatility = segment.get(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("volatility")));
        double timeToMaturity = segment.get(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("timeToMaturity")));

        return Optional.of(new MarketParameters(stockPrice, strikePrice, riskFreeRate, volatility, timeToMaturity));
    }

    /**
     * Allocates a PricingConfiguration structure in the given arena and fills it with values.
     *
     * @param arena  the arena in which to allocate memory
     * @param config the pricing configuration to populate
     * @return a {@link MemorySegment} pointing to the allocated and populated data
     * @throws IllegalArgumentException if config is null
     */
    public static MemorySegment allocatePricingConfiguration(Arena arena, PricingConfiguration config) {
        if (config == null) {
            throw new IllegalArgumentException("PricingConfiguration cannot be null");
        }
        StructLayout layout = pricingConfigurationLayout();
        MemorySegment segment = arena.allocate(layout);

        // Write pricing configuration values to the segment.
        segment.set(ValueLayout.JAVA_LONG,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("numberOfSimulations")),
            config.numberOfSimulations());

        // A seed of 0 represents "no seed" (non-reproducible).
        long seed = config.seed() != null ? config.seed() : 0L;
        segment.set(ValueLayout.JAVA_LONG,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("seed")), seed);

        int optionTypeValue = config.optionType().isCall() ? 0 : 1;
        segment.set(ValueLayout.JAVA_INT,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("optionType")), optionTypeValue);

        return segment;
    }

    /**
     * Reads a PricingConfiguration structure from the given {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment} containing pricing configuration
     * @return an {@link Optional} containing the parsed values, or empty if segment is null
     * @throws IllegalArgumentException if the segment size does not match the PricingConfiguration layout
     */
    public static Optional<PricingConfiguration> readPricingConfiguration(MemorySegment segment) {
        if (segment == null) {
            return Optional.empty();
        }

        StructLayout layout = pricingConfigurationLayout();
        if (segment.byteSize() != layout.byteSize()) {
            throw new IllegalArgumentException(
                "Segment size does not match PricingConfiguration layout. Expected: " + layout.byteSize()
                    + " bytes, Got: " + segment.byteSize() + " bytes");
        }

        long numberOfSimulations = segment.get(ValueLayout.JAVA_LONG,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("numberOfSimulations")));
        long seed = segment.get(ValueLayout.JAVA_LONG,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("seed")));
        int optionTypeVal = segment.get(ValueLayout.JAVA_INT,
            layout.byteOffset(MemoryLayout.PathElement.groupElement("optionType")));

        OptionType optionType = optionTypeVal == 0 ? OptionType.CALL : OptionType.PUT;
        // A seed of 0 is treated as "no seed" (non-reproducible).
        Long seedBoxed = seed != 0L ? seed : null;

        return Optional.of(new PricingConfiguration(numberOfSimulations, seedBoxed, optionType));
    }

    /**
     * Reads a double value from a named field of a struct layout within a {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment} to read from
     * @param layout  the struct layout describing the segment
     * @param path    the name of the double field within the layout
     * @return the double value, or {@link Double#NaN} if segment is null
     */
    public static double readDouble(MemorySegment segment, StructLayout layout, String path) {
        if (segment == null) {
            return Double.NaN;
        }
        return segment.get(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement(path)));
    }

    /**
     * Writes a double value to a named field of a struct layout within a {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment} to write to
     * @param layout  the struct layout describing the segment
     * @param path    the name of the double field within the layout
     * @param value   the double value to write
     * @throws IllegalArgumentException if the segment is null
     */
    public static void writeDouble(MemorySegment segment, StructLayout layout, String path, double value) {
        if (segment == null) {
            throw new IllegalArgumentException("MemorySegment cannot be null");
        }
        segment.set(ValueLayout.JAVA_DOUBLE,
            layout.byteOffset(MemoryLayout.PathElement.groupElement(path)), value);
    }

    /**
     * Reads a long value from a named field of a struct layout within a {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment} to read from
     * @param layout  the struct layout describing the segment
     * @param path    the name of the long field within the layout
     * @return the long value, or 0 if segment is null
     */
    public static long readLong(MemorySegment segment, StructLayout layout, String path) {
        if (segment == null) {
            return 0;
        }
        return segment.get(ValueLayout.JAVA_LONG,
            layout.byteOffset(MemoryLayout.PathElement.groupElement(path)));
    }

    /**
     * Writes a long value to a named field of a struct layout within a {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment} to write to
     * @param layout  the struct layout describing the segment
     * @param path    the name of the long field within the layout
     * @param value   the long value to write
     * @throws IllegalArgumentException if the segment is null
     */
    public static void writeLong(MemorySegment segment, StructLayout layout, String path, long value) {
        if (segment == null) {
            throw new IllegalArgumentException("MemorySegment cannot be null");
        }
        segment.set(ValueLayout.JAVA_LONG,
            layout.byteOffset(MemoryLayout.PathElement.groupElement(path)), value);
    }

    /**
     * Reads an int value from a named field of a struct layout within a {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment} to read from
     * @param layout  the struct layout describing the segment
     * @param path    the name of the int field within the layout
     * @return the int value, or 0 if segment is null
     */
    public static int readInt(MemorySegment segment, StructLayout layout, String path) {
        if (segment == null) {
            return 0;
        }
        return segment.get(ValueLayout.JAVA_INT,
            layout.byteOffset(MemoryLayout.PathElement.groupElement(path)));
    }

    /**
     * Writes an int value to a named field of a struct layout within a {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment} to write to
     * @param layout  the struct layout describing the segment
     * @param path    the name of the int field within the layout
     * @param value   the int value to write
     * @throws IllegalArgumentException if the segment is null
     */
    public static void writeInt(MemorySegment segment, StructLayout layout, String path, int value) {
        if (segment == null) {
            throw new IllegalArgumentException("MemorySegment cannot be null");
        }
        segment.set(ValueLayout.JAVA_INT,
            layout.byteOffset(MemoryLayout.PathElement.groupElement(path)), value);
    }

    /**
     * Checks if a {@link MemorySegment} has valid (non-null, non-zero-size) content.
     *
     * @param segment the {@link MemorySegment} to check
     * @return true if the segment is valid and has content
     */
    public static boolean isValidSegment(MemorySegment segment) {
        return segment != null && segment.byteSize() > 0;
    }

    /**
     * Gets the byte size of a {@link MemorySegment}.
     *
     * @param segment the {@link MemorySegment}
     * @return the byte size, or 0 if segment is null
     */
    public static long segmentSize(MemorySegment segment) {
        if (segment == null) {
            return 0;
        }
        return segment.byteSize();
    }

    /**
     * Demonstrates off-heap memory usage for pricing calculations.
     * Allocates memory for market parameters, demonstrates read/write operations,
     * and ensures proper cleanup via the arena.
     *
     * @return a summary of the demonstration
     */
    public static String demonstrateOffHeapUsage() {
        try (Arena arena = arena()) {
            MarketParameters params = new MarketParameters(100.0, 100.0, 0.05, 0.2, 1.0);
            MemorySegment paramsSegment = allocateMarketParameters(arena, params);

            Optional<MarketParameters> readParams = readMarketParameters(paramsSegment);
            if (readParams.isEmpty()) {
                return "Failed to read back MarketParameters";
            }
            MarketParameters parsed = readParams.get();
            StringBuilder sb = new StringBuilder();
            sb.append("Off-heap MarketParameters demonstration:\n");
            sb.append(String.format("  Stock Price:      %,.2f%n", parsed.stockPrice()));
            sb.append(String.format("  Strike Price:     %,.2f%n", parsed.strikePrice()));
            sb.append(String.format("  Risk-Free Rate:   %.4f%n", parsed.riskFreeRate()));
            sb.append(String.format("  Volatility:       %.4f%n", parsed.volatility()));
            sb.append(String.format("  Time to Maturity: %.3f%n", parsed.timeToMaturity()));
            sb.append(String.format("  Moneyness:        %.3f%n", parsed.moneyness()));
            sb.append(String.format("  Discount Factor:  %.4f%n", parsed.discountFactor()));
            return sb.toString();
        }
    }

    /**
     * Demonstrates {@link StructLayout} and {@link MemorySegment} usage for pricing configuration.
     *
     * @return a summary of the configuration demonstration
     */
    public static String demonstrateConfigurationLayout() {
        try (Arena arena = arena()) {
            PricingConfiguration config = new PricingConfiguration(100_000L, 42L, OptionType.CALL);
            MemorySegment configSegment = allocatePricingConfiguration(arena, config);

            Optional<PricingConfiguration> readConfig = readPricingConfiguration(configSegment);
            if (readConfig.isEmpty()) {
                return "Failed to read back PricingConfiguration";
            }
            PricingConfiguration parsed = readConfig.get();
            StringBuilder sb = new StringBuilder();
            sb.append("Off-heap PricingConfiguration demonstration:\n");
            sb.append(String.format("  Number of Simulations: %,d%n", parsed.numberOfSimulations()));
            sb.append(String.format("  Seed:                  %s%n", parsed.seed()));
            sb.append(String.format("  Reproducible:          %b%n", parsed.isReproducible()));
            sb.append(String.format("  Option Type:           %s%n", parsed.optionType()));
            sb.append(String.format("  Option Type ordinal:   %d%n", parsed.optionType().ordinal()));
            return sb.toString();
        }
    }
}
