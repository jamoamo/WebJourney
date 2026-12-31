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
package io.github.jamoamo.webjourney.reserved.selenium;

import io.github.jamoamo.webjourney.api.web.XElementDoesntExistException;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;

/**
 *
 * @author James Amoore
 */

class ChildElementLocator implements ISeleniumElementLocator
{
	private final SeleniumElement element;
	private final By by;
	private final boolean optional;
	private final Duration wait;
	private final ElementLookup lookup;

	ChildElementLocator(
		SeleniumElement element,
		By by,
		boolean optional)
	{
		this(element, by, optional, null, new ElementLookup(null));
	}

	ChildElementLocator(
		SeleniumElement element,
		By by,
		boolean optional,
		Duration wait,
		ElementLookup lookup)
	{
		this.element = element;
		this.by = by;
		this.optional = optional;
		this.wait = wait;
		this.lookup = lookup;
	}

	@Override
	public WebElement findElement() throws XElementDoesntExistException
	{
		WebElement parent = this.element.getWebElement();

		if (parent == null)
		{
			if (this.optional)
			{
				return null;
			}
			throw new XElementDoesntExistException(
				"Parent element missing for child identified by: " + this.by.toString());
		}

		WebElement child = this.lookup.find(parent, this.by, this.wait);
		return child == null ? handleMissingElement() : child;
	}

	/**
	 * Nothing is cached here, but the parent may have cached a list item that has gone stale (ARM-465).
	 */
	@Override
	public void invalidate()
	{
		this.element.invalidate();
	}

	private WebElement handleMissingElement() throws XElementDoesntExistException
	{
		if (this.optional)
		{
			return null;
		}
		throw new XElementDoesntExistException(
			"Element Identified By: " + this.by.toString() + " doesn't exist.");
	}

}
