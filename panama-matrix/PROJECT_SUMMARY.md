# PanamaMatrix Project Summary

**Project**: PanamaMatrix — A high-performance quantitative pricing engine
**Built with**: Java 21, Maven, Spring Boot 4.2.0
**Model**: claude-fable-5.2 (Anthropic Fable 5.2)

---

## Architecture Overview

The project is organized as a **headless quantitative computing engine** with three logical layers:

### 1. Core Pricing Engine (Module 1 — Committed)
- **Package**: `com.panamamatrix.engine`, `com.panamamatrix.finance`, `com.panamamatrix.model`
- **Implements**: Black-Scholes closed-form pricer + Monte Carlo simulation
- **Pricing formulas**: Abramowitz & Stegun 26.2.17 rational approximation (~7.5e-8 accuracy)
- **Monte Carlo**: Geometric Brownian motion, Box-Muller / `Random.nextGaussian()`, thread-local Random + thread-local seed for reproducibility
- **Convergence analysis**: Simulation counts 100 / 1K / 10K / 100K / 1M
- **Put-call parity**: Verified analytically for Black-Scholes pricer

### 2. Foreign Memory Manager (Module 2 — Uncommitted, untracked)
- **Package**: `com.panamamatrix.memory`
- **API**: Java 21 Foreign Function & Memory (FFM) preview APIs (`--enable-preview`)
- **Off-heap structures**:
  - `MarketParameters`: 5 × `JAVA_DOUBLE` layout (40 bytes) — stockPrice, strikePrice, riskFreeRate, volatility, timeToMaturity
  - `PricingConfiguration`: `JAVA_LONG` numberOfSimulations + `JAVA_LONG` seed + `JAVA_INT` optionType + 4-byte padding (24 bytes)
- **Utility methods**: `allocateMarketParameters()`, `readMarketParameters()`, `allocatePricingConfiguration()`, `readPricingConfiguration()`, `demonstrateOffHeapUsage()`
- **29 JUnit 5 tests** covering allocation, round-trip read/write, layout validation, arena lifecycle, and integration with Module 1 domain models

### 3. CLI Application
- **Main class**: `PanamaMatrixApplication.java` — argument parsing (`--stock-price`, `--strike`, `--rate`, `--volatility`, `--time`, `--simulations`, `--option-type`, `--seed`, `--with-stats`, `--convergence`, `--compare-bs`, `--help`)
- **Entry point**: Parses CLI flags → creates `PricingInput` → delegates to `PricingEngineImpl` → outputs `PricingResult`
- **Tested**: `PanamaMatrixApplicationTests` — instantiation test without Spring context

---

## Key Domain Models (Records)

| Class | Fields | Purpose |
|---|---|---|
| `MarketParameters` | stockPrice, strikePrice, riskFreeRate, volatility, timeToMaturity | Pricing input parameters (off-heap compatible) |
| `PricingConfiguration` | numberOfSimulations, seed (Long), optionType | Monte Carlo config (reproducible via seed) |
| `PricingInput` | S, K, r, σ, T, N, optionType, seed | Final immutable class with Builder pattern + validation |
| `PricingResult` | optionPrice, numberOfSimulations, executionTimeMs, optionType, standardError/ciLower/ciUpper | Immutable result with optional statistics |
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

## Test Coverage (30+ tests across 4 classes)

| Test Class | Focus |
|---|---|
| `PanamaMatrixApplicationTests` | CLI instantiation |
| `PricingEngineTest` | Engine interface, input validation, reproducibility with fixed seed, convergence metadata |
| `Day3FeaturesTest` | Black-Scholes accuracy, put-call parity, standard error & 95% CI, convergence behavior |
| `ForeignMemoryManagerTest` | FFM Arena allocation, MarketParameters/PricingConfiguration round-trip, MemoryLayout definitions, read/write helpers, arena lifecycle, integration tests |

## Project State

| Component | Status |
|---|---|
| Module 1 (Core Pricing Engine) | ✅ Committed to git |
| Module 2 (FFM Foreign Memory Manager) | ✅ Source present, **untracked** (not committed) |
| All main source files | ✅ Read and verified (22 files) |
| All test source files | ✅ Read and verified (4 test classes) |
| Build artifacts (`target/`) | ✅ Generated (26 dumpstream files, surefire reports) |
| Git branch | `Thomas` (working tree modified) |
| Recent commit | `8ad8547` — Core Pricing Engine & Integration |

## Files at Repository Root

```
panama-matrix/
├── README.md          # "A high-performance quantitative pricing engine..."
├── notes.txt          # Implementation notes (FFM Arena, 29 tests)
├── .gitignore         # Maven/IntelliJ/OS ignores
├── .gitattributes   # eol settings for mvnw
├── HELP.md            # Spring Boot generated reference doc
├── MEMORY.md          # Index: module-1 and module-2 memories
├── MODULE1.md         # Detailed Module 1 documentation
├── pom.xml            # Module POM (Spring Boot + FFM)
├── .idea/             # IDE configuration
├── .mvn/              # Maven wrapper (3.10.3)
├── mvnw, mvnw.cmd   # Maven wrappers
├── src/               # Main + test source
└── target/            # Build output (generated)
```

## What Would Be Needed for a "Complete" Project

- Commit Module 2 (FFM) source and tests
- Add CI/CD configuration (GitHub Actions for build/test)
- Add Dockerfile for containerized execution
- Add additional pricing models (Asian options, barrier options)
- Add more statistical features (Greeks, sensitivity analysis)
- Web UI or REST API layer (separate project/consumer)
- Database persistence for pricing history