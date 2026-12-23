# PanamaMatrix — Module 1: Core Pricing Engine & Integration

## Overview

Module 1 implements the core pricing engine for PanamaMatrix, an off-heap quantitative pricing engine built on Java Project Panama. It provides:

- **Domain models** for market parameters, pricing configuration, and pricing results
- **A scalar (pure-Java) pricing baseline** using Monte Carlo simulation
- **A clean pricing interface** designed for future FFM (Foreign Function & Memory) and SIMD integration
- **Input validation** and meaningful exception handling
- **JUnit 5 tests** covering normal inputs, invalid inputs, boundary conditions, determinism, and numerical correctness

This module is the **correctness reference** — later modules (FFM memory manager, SIMD math engine) will be measured against the scalar implementation here.

---

## Project Structure

```
panama-matrix/
├── pom.xml                                          # Maven build (Java 21, JUnit 5)
├── src/
│   ├── main/
│   │   ├── java/com/panamamatrix/
│   │   │   ├── PanamaMatrixApplication.java         # CLI orchestration
│   │   │   ├── engine/
│   │   │   │   ├── PricingEngine.java               # Pricing interface (contract)
│   │   │   │   └── PricingEngineImpl.java           # Scalar Monte Carlo engine impl
│   │   │   ├── exception/
│   │   │   │   └── InvalidPricingInputException.java# Custom validation exception
│   │   │   ├── finance/
│   │   │   │   ├── BlackScholesPricer.java          # Closed-form analytical benchmark
│   │   │   │   └── MonteCarloPricer.java            # Scalar Monte Carlo pricer
│   │   │   └── model/
│   │   │       ├── OptionType.java                  # CALL / PUT enum
│   │   │       ├── MarketParameters.java            # NEW: market data record
│   │   │       ├── PricingConfiguration.java        # NEW: simulation settings record
│   │   │       ├── PricingInput.java                # Combined input (builder + factories)
│   │   │       └── PricingResult.java               # Pricing result record-like class
│   │   └── resources/
│   │       └── application.properties
│   └── test/
│       └── java/com/panamamatrix/
│           ├── PanamaMatrixApplicationTests.java    # Application smoke test
│           ├── engine/
│           │   └── PricingEngineTest.java           # Engine tests (10 tests)
│           └── finance/
│               └── Day3FeaturesTest.java            # BS benchmark + stats tests (5 tests)
└── target/                                          # Build output
```

### Files created in Module 1
- `src/main/java/com/panamamatrix/model/MarketParameters.java` — market data record
- `src/main/java/com/panamamatrix/model/PricingConfiguration.java` — simulation settings record

### Files already present (staged, part of Module 1)
- All `engine/`, `finance/`, `model/`, `exception/` source files above
- All test files above
- `pom.xml` and `PanamaMatrixApplication.java` modifications

---

## Pricing Formula & Assumptions

### Black-Scholes Analytical Formula (ground truth)

For a European option on a non-dividend-paying stock:

**Call:**  C = S₀·N(d₁) − K·e^(−rT)·N(d₂)

**Put:**   P = K·e^(−rT)·N(−d₂) − S₀·N(−d₁)

where:

- d₁ = [ln(S₀/K) + (r + ½σ²)·T] / (σ·√T)
- d₂ = d₁ − σ·√T
- N(x) = standard normal cumulative distribution function

Implemented via the Abramowitz & Stegun (26.2.17) rational approximation, accurate to ~7.5×10⁻⁸.

### Monte Carlo Simulation (scalar baseline)

Stock price follows geometric Brownian motion:

dS = μS·dt + σS·dW

with risk-neutral drift μ = r − ½σ². The terminal stock price:

S_T = S₀·exp((r − ½σ²)·T + σ·√T·Z),  Z ~ N(0,1)

Payoff and discounting:

- Call payoff: max(S_T − K, 0)
- Put payoff:  max(K − S_T, 0)
- Price = e^(−rT) · average(payoffs)

### Assumptions

1. European exercise (exercise only at maturity)
2. Non-dividend-paying underlying
3. Constant volatility and risk-free rate over the option's life
4. Lognormal distribution of the underlying asset price
5. No transaction costs, taxes, or bid-ask spread
6. Continuous trading and risk-free borrowing/lending at rate r

---

## Architecture

### Layer separation

```
Application layer        PanamaMatrixApplication  (CLI orchestration)
      ↓
Engine layer             PricingEngine (interface)  →  PricingEngineImpl (scalar impl)
      ↓
Pricing layer            MonteCarloPricer  ←  BlackScholesPricer (analytical benchmark)
      ↓
Domain model layer       MarketParameters, PricingConfiguration, PricingInput,
                         PricingResult, OptionType
      ↓
Exception layer          InvalidPricingInputException
```

### Design principles

- **Dependency Inversion:** `PricingEngine` is an interface; `PricingEngineImpl` depends on abstractions, allowing Monte Carlo, Black-Scholes, FFM, and SIMD implementations to be swapped without changing callers.
- **Single Responsibility:** `MarketParameters` holds only market data; `PricingConfiguration` holds only simulation settings; `MonteCarloPricer` holds only the pricing algorithm; `PricingEngineImpl` orchestrates and times execution.
- **Immutability:** `MarketParameters`, `PricingConfiguration`, `OptionType`, and `PricingResult` are immutable records/final classes — thread-safe by construction.
- **Fail-fast validation:** `PricingInput.Builder`, `PricingConfiguration`, and `MarketParameters` validate at construction time; `MonteCarloPricer.validateInput` re-validates before calculation.

### Future integration points (Members 2 & 3)

- `PricingEngine` interface: future FFM/SIMD pricers implement this interface.
- `MarketParameters` record: market data can be passed directly to off-heap memory (Member 2) or SIMD vectors (Member 3) without simulation-configuration fields.
- `PricingConfiguration`: simulation count and seed are separable from market data, so FFM/SIMD modules can consume the same configuration object.

Memory ownership is kept **outside** this module — no off-heap allocation or native calls are made here.

---

## Input Validation

| Field | Constraint | Violates → |
|---|---|---|
| `stockPrice` | > 0 | `InvalidPricingInputException` |
| `strikePrice` | > 0 | `InvalidPricingInputException` |
| `riskFreeRate` | ≥ −1.0 | `InvalidPricingInputException` |
| `volatility` | ≥ 0 | `InvalidPricingInputException` |
| `timeToMaturity` | > 0 | `InvalidPricingInputException` |
| `numberOfSimulations` | > 0 | `InvalidPricingInputException` |
| `optionType` | non-null CALL/PUT | `IllegalArgumentException` |

`InvalidPricingInputException` extends `IllegalArgumentException` and carries an optional `fieldName` and `invalidValue` for precise diagnostics.

---

## Execution

### Build

```bash
./mvnw compile
```

### Run tests

```bash
./mvnw test
```

### Run the CLI

```bash
java com.panamamatrix.PanamaMatrixApplication \
  --stock-price 100 --strike 100 --rate 0.05 \
  --volatility 0.2 --time 1 --simulations 10000 \
  --option-type CALL --seed 42 --with-stats --compare-bs
```

---

## Test Coverage

16 tests across 3 test classes:

**`PricingEngineTest` (10 tests):**
- Call/PUT basic pricing with valid inputs
- Deep ITM put pricing
- Null input → `InvalidPricingInputException`
- Negative stock price → `InvalidPricingInputException`
- Result metadata correctness
- Engine name and status methods
- `toString()` and `getSummary()` formatting
- Reproducibility with fixed seed (identical seeds → identical prices)
- Non-reproducibility without seed

**`Day3FeaturesTest` (5 tests):**
- Black-Scholes ATM call ≈ $10.4506
- Black-Scholes ATM put ≈ $5.5735
- Put-call parity holds exactly
- Standard error and 95% confidence interval properties
- Convergence analysis: standard error strictly decreases as N increases

**`PanamaMatrixApplicationTests` (1 test):**
- Application instantiates without Spring context

---

## Known Limitations

1. **Scalar (non-vectorized) implementation** — uses `Math.exp`, `Math.log`, `Random.nextGaussian()` per path; no Java Vector API yet.
2. **No off-heap memory** — all data lives on the Java heap; Project Panama FFM is not used in this module.
3. **No native C interop** — no native libraries are called.
4. **Single-threaded simulation** — each calculation runs on one thread.
5. **No dividend handling** — assumes non-dividend-paying underlying.
6. **MarketParameters and PricingConfiguration are new additive records** — `PricingInput` remains the combined input used by existing code; the two new records are not yet wired into `PricingInput` construction (they exist as standalone, reusable domain models for future modules).

---

## Suggested Git Commit Message

```
feat: complete Module 1 - core pricing engine with market data and configuration records

Add MarketParameters and PricingConfiguration records to separate market data
from simulation configuration, preparing for FFM (Member 2) and SIMD (Member 3)
integration. Keep the existing PricingInput combined input and Monte Carlo
scalar baseline as the correctness reference. All 16 JUnit tests pass and
Maven compilation succeeds.

Co-Authored-By: Claude Code <noreply@anthropic.com>
```
