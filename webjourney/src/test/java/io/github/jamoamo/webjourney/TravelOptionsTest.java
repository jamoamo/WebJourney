/*
 * The MIT License
 *
 * Copyright 2024 James Amoore.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package io.github.jamoamo.webjourney;

import org.mockito.Mockito;
import io.github.jamoamo.webjourney.api.ITravelOptions;
import java.time.Duration;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertEquals;
import org.junit.jupiter.api.Test;

/**
 *
 * @author James Amoore
 */
public class TravelOptionsTest
{
	@Test
	public void testWaitTimeouts_DefaultToTenSeconds()
	{
		TravelOptions options = new TravelOptions();
		assertEquals(Duration.ofSeconds(10), options.getElementWaitTimeout());
		assertEquals(Duration.ofSeconds(10), options.getOptionalElementWaitTimeout());
	}

	@Test
	public void testSetOptionalElementWaitTimeout_LeavesTheOtherAlone()
	{
		TravelOptions options = new TravelOptions();
		options.setOptionalElementWaitTimeout(Duration.ZERO);
		assertEquals(Duration.ZERO, options.getOptionalElementWaitTimeout());
		assertEquals(Duration.ofSeconds(10), options.getElementWaitTimeout());
	}

	@Test
	public void testGetOptionalElementWaitTimeout_NullAndNegativeCoercedToZero()
	{
		TravelOptions options = new TravelOptions();
		options.setOptionalElementWaitTimeout(null);
		assertEquals(Duration.ZERO, options.getOptionalElementWaitTimeout());
		options.setOptionalElementWaitTimeout(Duration.ofSeconds(-5));
		assertEquals(Duration.ZERO, options.getOptionalElementWaitTimeout());
	}

	/** Implementations written before the option existed keep the wait they had for optional elements. */
	@Test
	public void testOptionalElementWaitTimeout_ImplementationWithoutIt()
	{
		ITravelOptions options = Mockito.mock(ITravelOptions.class, Mockito.CALLS_REAL_METHODS);
		Mockito.doReturn(Duration.ofSeconds(4)).when(options).getElementWaitTimeout();

		assertEquals(Duration.ofSeconds(4), options.getOptionalElementWaitTimeout());
		assertThrows(UnsupportedOperationException.class, () -> options.setOptionalElementWaitTimeout(Duration.ZERO));
	}

	@Test
	public void testSetElementWaitTimeout()
	{
		TravelOptions options = new TravelOptions();
		options.setElementWaitTimeout(Duration.ofSeconds(10));
		assertEquals(Duration.ofSeconds(10), options.getElementWaitTimeout());
	}

	@Test
	public void testGetElementWaitTimeout_NullCoercedToZero()
	{
		TravelOptions options = new TravelOptions();
		options.setElementWaitTimeout(null);
		assertEquals(Duration.ZERO, options.getElementWaitTimeout());
	}

	@Test
	public void testGetElementWaitTimeout_NegativeCoercedToZero()
	{
		TravelOptions options = new TravelOptions();
		options.setElementWaitTimeout(Duration.ofSeconds(-5));
		assertEquals(Duration.ZERO, options.getElementWaitTimeout());
	}
}
