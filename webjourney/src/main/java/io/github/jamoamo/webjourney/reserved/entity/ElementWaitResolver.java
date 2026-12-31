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
package io.github.jamoamo.webjourney.reserved.entity;

import io.github.jamoamo.webjourney.api.IJourneyContext;
import io.github.jamoamo.webjourney.api.ITravelOptions;
import java.time.Duration;

/**
 * Resolves the effective wait to apply when reading elements.
 *
 * <p>A field may specify its own wait. When it does not (a negative value), the default configured on the
 * journey's travel options is used: {@link ITravelOptions#getElementWaitTimeout()} for a required element, or
 * {@link ITravelOptions#getOptionalElementWaitTimeout()} for one the page may be without. When there are no travel
 * options, no wait is resolved and the read is left to apply its own default.
 *
 * @author James Amoore
 */
final class ElementWaitResolver
{
	private ElementWaitResolver()
	{
	}

	/**
	 * Resolves the wait to apply for an element read.
	 *
	 * @param waitSeconds  the field level wait in seconds. A negative value inherits the travel options' default.
	 * @param mayBeAbsent  whether the page may properly be without the element, as for optional elements and lists.
	 * @param context      the entity creation context, providing access to the travel options. May be {@code null}.
	 *
	 * @return the wait to apply, never negative, or {@code null} if none is configured.
	 */
	static Duration resolve(long waitSeconds, boolean mayBeAbsent, EntityCreationContext context)
	{
		if(waitSeconds >= 0)
		{
			return Duration.ofSeconds(waitSeconds);
		}
		ITravelOptions options = travelOptions(context);
		if(options == null)
		{
			return null;
		}
		Duration timeout = mayBeAbsent ? options.getOptionalElementWaitTimeout() : options.getElementWaitTimeout();
		return timeout == null || timeout.isNegative() ? Duration.ZERO : timeout;
	}

	private static ITravelOptions travelOptions(EntityCreationContext context)
	{
		IJourneyContext journeyContext = context == null ? null : context.getJourneyContext();
		return journeyContext == null ? null : journeyContext.getOptions();
	}
}
