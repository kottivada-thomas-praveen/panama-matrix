# PanamaMatrix Project Summary

**Project**: PanamaMatrix — A high-performance quantitative pricing engine
**Built with**: Java 21, Maven, Spring Boot 4.2.0
**Model**: claude-fable-5.2 (Anthropic Fable 5.2)

---

## What We Built (Simple Overview)

PanamaMatrix is a **professional quantitative pricing engine** designed to price financial options and measure market risk with high speed and precision. 

In plain terms, it consists of three core pillars:
1. **The Pricing Engines**:
   - **Black-Scholes Pricer**: Uses exact mathematical formulas to compute the theoretical fair price of European options instantly.
   - **Monte Carlo Pricer**: Simulates thousands of random future stock market paths to price options and calculate confidence intervals.
   - **Black-Scholes Greeks Calculator**: Computes **Delta** (how much the option price moves when the stock moves), **Gamma** (how fast Delta changes), and **Theta** (how much the option price decays with time), which are essential for traders to manage risk.
2. **High-Performance Memory (Project Panama FFM)**:
   - Uses Java 21's Foreign Function & Memory API to store market data **off-heap** (outside standard Java memory), avoiding garbage collection pauses to achieve ultra-fast processing speeds.
3. **Robust Safety & Verification**:
   - Immutable data models, strict input validation, and a comprehensive test suite (86 tests passing) ensuring financial accuracy (such as Put-Call parity and Taylor-series consistency).

---

## Architecture Overview

The project is organized as a **headless quantitative computing engine** with these logical layers:

### 1. Core Pricing Engine & Greeks
- **Packages**: `com.panamamatrix.engine`, `com.panamamatrix.finance`, `com.panamamatrix.model`
- **Implements**: Black-Scholes closed-form pricing, Monte Carlo simulation, and analytical Greeks (`Delta`, `Gamma`, and `Theta`).
- **Pricing formulas**: Abramowitz & Stegun 26.2.17 rational approximation (~7.5e-8 accuracy).
- **Monte Carlo**: Geometric Brownian motion, Box-Muller / `Random.nextGaussian()`, thread-local Random + thread-local seed for reproducibility.
- **Convergence analysis**: Simulation counts 100 / 1K / 10K / 100K / 1M.
- **Put-call parity & Greeks consistency**: Verified analytically and via finite-difference derivative checks.

### 2. Foreign Memory Manager (Module 2)
- **Package**: `com.panamamatrix.memory`
- **API**: Java 21 Foreign Function & Memory (FFM) preview APIs (`--enable-preview`)
- **Off-heap structures**:
  - `MarketParameters`: 5 × `JAVA_DOUBLE` layout (40 bytes) — stockPrice, strikePrice, riskFreeRate, volatility, timeToMaturity
  - `PricingConfiguration`: `JAVA_LONG` numberOfSimulations + `JAVA_LONG` seed + `JAVA_INT` optionType + 4-byte padding (24 bytes)
- **Utility methods**: `allocateMarketParameters()`, `readMarketParameters()`, `allocatePricingConfiguration()`, `readPricingConfiguration()`, `demonstrateOffHeapUsage()`
- **29 JUnit 5 tests** covering allocation, round-trip read/write, layout validation, arena lifecycle, and integration with Module 1 domain models.

### 3. CLI Application
- **Main class**: `PanamaMatrixApplication.java` — argument parsing (`--stock-price`, `--strike`, `--rate`, `--volatility`, `--time`, `--simulations`, `--option-type`, `--seed`, `--with-stats`, `--convergence`, `--compare-bs`, `--help`)
- **Entry point**: Parses CLI flags → creates `PricingInput` → delegates to `PricingEngineImpl` → outputs `PricingResult`
- **Tested**: `PanamaMatrixApplicationTests` — instantiation test without Spring context.

---

## Key Domain Models (Records / Immutable Classes)

| Class | Fields | Purpose |
|---|---|---|
| `MarketParameters` | stockPrice, strikePrice, riskFreeRate, volatility, timeToMaturity | Pricing input parameters (off-heap compatible) |
| `PricingConfiguration` | numberOfSimulations, seed (Long), optionType | Monte Carlo config (reproducible via seed) |
| `PricingInput` | S, K, r, σ, T, N, optionType, seed | Final immutable class with Builder pattern + validation |
| `PricingResult` | optionPrice, numberOfSimulations, executionTimeMs, optionType, standardError/ciLower/ciUpper | Immutable result with optional statistics |
| `OptionGreeks` | delta, gamma, theta, optionType | Immutable Black-Scholes Greeks calculation result |
| `OptionType` | CALL, PUT | Enum with `isCall()`, `isPut()`, `fromString()` |

## Exception Handling

- `InvalidPricingInputException` extends `IllegalArgumentException`
- Fields: `fieldName`, `invalidValue`
- 3 constructors + custom `toString()`

## Build & Configuration

- **Maven**: `panama-matrix/pom.xml` (module)
- **Parent**: `org.springframework.boot:spring-boot-starter-parent:4.2.0`
- **Java**: 21 (`<source>21</source>`, `<target>21</target>`)
- **Compiler args**: `--enable-preview`, `--add-opens=jdk.incubator.memory/java.base=ALL-UNNAMED`, `--add-opens=jdk.incubator.foreign/java.base=ALL-UNNAMED`, `--add-opens=jdk.incubator.foreign/jdk.incubator.foreign=ALL-UNNAMED`
- **Maven Surefire**: 3.6.1 with `<argLine>--enable-preview</argLine>`
- **Dependencies**: actuator, validation, webmvc, devtools-runtime-optional; test starters: actuator-test, validation-test, webmvc-test; JUnit 5 (junit-jupiter-engine, junit-jupiter-params)

## Test Coverage (86 Tests Across 4 Classes)

| Test Class | Focus |
|---|---|
| `PanamaMatrixApplicationTests` | CLI instantiation |
| `PricingEngineTest` | Engine interface, input validation, reproducibility with fixed seed, convergence metadata |
| `Day3FeaturesTest` | Black-Scholes accuracy, put-call parity, standard error & 95% CI, convergence behavior |
| `BlackScholesGreeksTest` | Analytical Delta, Gamma, and Theta (Call/Put), bounds, input validation, put-call delta/theta parity, finite-difference derivative checks, deep ITM put positive theta, degenerate regime handling |
| `ForeignMemoryManagerTest` | FFM Arena allocation, MarketParameters/PricingConfiguration round-trip, MemoryLayout definitions, read/write helpers, arena lifecycle, integration tests |

## Project State

| Component | Status |
|---|---|
| Module 1 (Core Pricing Engine) | ✅ Committed to git |
| Module 2 (FFM Foreign Memory Manager) | ✅ Source present, untracked |
| Black-Scholes Greeks Feature | ✅ Implemented and fully tested (86/86 tests passing) — Delta, Gamma, Theta |
| Git branch | `Thomas` (working tree modified) |
