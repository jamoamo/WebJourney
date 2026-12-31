/*
 * The MIT License
 *
 * Copyright 2023 James Amoore.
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

import io.github.jamoamo.webjourney.api.web.AElement;
import java.time.Duration;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 *
 * @author James Amoore
 */
abstract class AElementsExtractor implements IExtractor<List<? extends AElement>>
{
	private static final Logger LOGGER = LoggerFactory.getLogger(AElementsExtractor.class);
	private final String xPath;
	private final ICondition condition;
	private final long waitSeconds;

	AElementsExtractor(
		String xPath,
		ICondition condition)
	{
		this(xPath, condition, -1);
	}

	AElementsExtractor(
		String xPath,
		ICondition condition,
		long waitSeconds)
	{
		this.xPath = xPath;
		this.condition = condition;
		this.waitSeconds = waitSeconds;
	}

	@Override
	public List<? extends AElement> extractRawValue(IValueReader reader, EntityCreationContext entityCreationContext)
		throws XExtractionException
	{
		try
		{
			LOGGER.debug("Extracting elements: {}", this.xPath);
			Duration wait = ElementWaitResolver.resolve(this.waitSeconds, true, entityCreationContext);
			return wait == null ? reader.getElements(this.xPath) : reader.getElements(this.xPath, wait);
		}
		catch (XValueReaderException ex)
		{
			throw new XExtractionException(
				ex);
		}
	}

	@Override
	public ICondition getCondition()
	{
		return this.condition;
	}

	@Override
	public String describe()
	{
		return "Elements: " + this.xPath + " on condition: " + this.condition.describe();
	}
}
