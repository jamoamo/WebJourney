/*
 * The MIT License
 *
 * Copyright 2026 James Amoore.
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
package io.github.jamoamo.webjourney.reserved.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Tests for {@link CacheUrls}.
 */
public class CacheUrlsTest
{
	@Test
	public void dropsFragmentAndLowerCasesSchemeAndHost()
	{
		assertEquals("https://example.com/Path/x?Q=1%2F2",
			CacheUrls.normalise("HTTPS://Example.COM/Path/x?Q=1%2F2#frag"));
	}

	@Test
	public void keepsPort()
	{
		assertEquals("http://example.com:8080/a", CacheUrls.normalise("http://EXAMPLE.com:8080/a"));
	}

	@Test
	public void returnsNullForUnusableUrls()
	{
		assertNull(CacheUrls.normalise(null));
		assertNull(CacheUrls.normalise("/relative/path"));
		assertNull(CacheUrls.normalise("not a url"));
	}
}
