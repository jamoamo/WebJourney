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

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Normalises source URLs for use as entity cache keys.
 * <p>
 * <b>There is no gaurantee that backwards compatibility will be maintained for classes in reserved
 * packages</b>
 *
 * @author James Amoore
 */
final class CacheUrls
{
	private CacheUrls()
	{
	}

	/**
	 * Normalises a URL: drops the fragment and lower-cases the scheme and host.
	 *
	 * @param url the source URL as extracted
	 *
	 * @return the normalised URL, or null if the URL is not a usable absolute URL
	 */
	static String normalise(String url)
	{
		if(url == null)
		{
			return null;
		}
		try
		{
			URI uri = new URI(url.trim());
			if(!uri.isAbsolute() || uri.getHost() == null)
			{
				return null;
			}
			StringBuilder builder = new StringBuilder();
			builder.append(uri.getScheme().toLowerCase(Locale.ROOT)).append("://");
			if(uri.getRawUserInfo() != null)
			{
				builder.append(uri.getRawUserInfo()).append('@');
			}
			builder.append(uri.getHost().toLowerCase(Locale.ROOT));
			if(uri.getPort() != -1)
			{
				builder.append(':').append(uri.getPort());
			}
			if(uri.getRawPath() != null)
			{
				builder.append(uri.getRawPath());
			}
			if(uri.getRawQuery() != null)
			{
				builder.append('?').append(uri.getRawQuery());
			}
			return builder.toString();
		}
		catch(URISyntaxException ex)
		{
			return null;
		}
	}
}
