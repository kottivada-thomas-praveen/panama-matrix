package com.panamamatrix;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Simple test for the main application class (non-Spring context).
 */
class PanamaMatrixApplicationTests {

	@Test
	void testApplicationCanBeInstantiated() {
		// Test that our main class can be instantiated without Spring context
		PanamaMatrixApplication app = new PanamaMatrixApplication();
		assertNotNull(app);
	}
}
