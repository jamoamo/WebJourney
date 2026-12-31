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

import io.github.jamoamo.webjourney.api.web.AElement;
import io.github.jamoamo.webjourney.api.web.IWebPage;
import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;
import org.openqa.selenium.By;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.remote.RemoteWebDriver;

/**
 *
 * @author James Amoore
 */
final class SeleniumPage implements IWebPage
{
	private final RemoteWebDriver webDriver;
	private final ElementLookup lookup;

	SeleniumPage(RemoteWebDriver webDriver)
	{
		this(webDriver, new ElementLookup(webDriver));
	}

	SeleniumPage(RemoteWebDriver webDriver, ElementLookup lookup)
	{
		this.webDriver = webDriver;
		this.lookup = lookup;
	}

	@Override
	public AElement getElement(String xPath)
	{
		return getElement(xPath, false);
	}
	
	@Override
	public AElement getElement(String xPath, boolean optional)
	{
		return getElement(xPath, optional, null);
	}

	@Override
	public AElement getElement(String xPath, boolean optional, Duration wait)
	{
		return new SeleniumElement(
			new SingleElementLocator(this.webDriver, By.xpath(xPath), optional, wait, this.lookup),
			new ScriptExecutor(this.webDriver), this.lookup);
	}

	@Override
	public List<? extends AElement> getElements(String xPath)
	{
		return getElements(xPath, null);
	}

	@Override
	public List<? extends AElement> getElements(String xPath, Duration wait)
	{
		return listItems(By.xpath(xPath), wait);
	}

	@Override
	public List<? extends AElement> getElementsByTag(String tag)
	{
		return listItems(By.tagName(tag), null);
	}

	/**
	 * Resolves the list once and hands each item its element, so reading the items does not re-run the list query for
	 * every item (ARM-465).
	 */
	private List<? extends AElement> listItems(By by, Duration wait)
	{
		List<WebElement> found = this.lookup.findAll(this.webDriver, by, wait);
		ScriptExecutor executor = new ScriptExecutor(this.webDriver);
		return IntStream.range(0, found.size())
			.mapToObj(i -> new ElementListItemLocator(this.webDriver, by, i, found.get(i), this.lookup))
			.map(locator -> new SeleniumElement(locator, executor, this.lookup))
			.toList();
	}
	
}
