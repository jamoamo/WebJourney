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
import io.github.jamoamo.webjourney.api.web.IBrowser;
import java.net.URL;
import java.time.Duration;
import java.util.List;

/**
 * Reads a value from a source.
 * @author James Amoore
 */
public interface IValueReader
{
	/**
	 * Get the current URL.
	 * @return the current url.
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	String getCurrentUrl() throws XValueReaderException;
	
	/**
	 * Get the text of the element identified by the xpath.
	 * @param xPath the element xpath
	 * @param optional if the element is optional
	 * @return the element text
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	String getElementText(String xPath, boolean optional) throws XValueReaderException;

	/**
	 * Get the text of the element identified by the xpath, waiting for it to be present.
	 * @param xPath the element xpath
	 * @param optional if the element is optional
	 * @param wait the maximum time to wait for the element to be present. A zero or negative duration disables
	 * waiting.
	 * @return the element text
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	default String getElementText(String xPath, boolean optional, Duration wait) throws XValueReaderException
	{
		return getElementText(xPath, optional);
	}

	/**
	 * Get the text of the elements identified by the xpath.
	 * @param xPath the element xpath
	 * @return the element texts
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	List<String> getElementTexts(String xPath) throws XValueReaderException;

	/**
	 * Get the text of the elements identified by the xpath, waiting for there to be at least one element.
	 * @param xPath the element xpath
	 * @param wait the maximum time to wait for an element to be present. A zero or negative duration disables
	 * waiting.
	 * @return the values, empty if there are no elements
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	default List<String> getElementTexts(String xPath, Duration wait) throws XValueReaderException
	{
		return getElementTexts(xPath);
	}

	/**
	 * Get the string value of the text node identified by the xpath.
	 * <p>
	 * Default implementation throws {@link UnsupportedOperationException}; provided so that implementations of
	 * this interface predating this method remain source-compatible.
	 * @param xPath the xpath to the text node.
	 * @param optional if the text node is optional
	 * @return the value of the first matched text node, or null if none match and {@code optional} is true.
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error, or if no
	 * text node is matched and {@code optional} is false
	 */
	default String getTextNodeValue(String xPath, boolean optional) throws XValueReaderException
	{
		throw new UnsupportedOperationException("Text node extraction is not supported by this value reader.");
	}

	/**
	 * Get the string values of all text nodes identified by the xpath.
	 * <p>
	 * Default implementation throws {@link UnsupportedOperationException}; provided so that implementations of
	 * this interface predating this method remain source-compatible.
	 * @param xPath the xpath to the text node(s).
	 * @return the values of the matched text nodes, in document order. An empty list if none match.
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	default List<String> getTextNodeValues(String xPath) throws XValueReaderException
	{
		throw new UnsupportedOperationException("Text node extraction is not supported by this value reader.");
	}

	/**
	 * Get the element identified by the xpath.
	 * @param xPath the element xpath
	 * @param optional if the element is optional
	 * @return the element
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	AElement getElement(String xPath, boolean optional) throws XValueReaderException;

	/**
	 * Get the element identified by the xpath, waiting for it to be present.
	 * @param xPath the element xpath
	 * @param optional if the element is optional
	 * @param wait the maximum time to wait for the element to be present. A zero or negative duration disables
	 * waiting.
	 * @return the element
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	default AElement getElement(String xPath, boolean optional, Duration wait) throws XValueReaderException
	{
		return getElement(xPath, optional);
	}

	/**
	 * Get the elements identified by the xpath.
	 * @param xPath the element xpath
	 * @return the elements
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	List<? extends AElement> getElements(String xPath) throws XValueReaderException;

	/**
	 * Get the elements identified by the xpath, waiting for there to be at least one element.
	 * @param xPath the element xpath
	 * @param wait the maximum time to wait for an element to be present. A zero or negative duration disables
	 * waiting.
	 * @return the values, empty if there are no elements
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	default List<? extends AElement> getElements(String xPath, Duration wait) throws XValueReaderException
	{
		return getElements(xPath);
	}
	
	/**
	 * Get the attribute identified by the element xpath and attribute name.
	 * @param xPath the element xpath
	 * @param attr the arribute name
	 * @return the element attribute value
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	String getAttribute(String xPath, String attr) throws XValueReaderException;

	/**
	 * Get the attribute identified by the element xpath and attribute name, waiting for the element to be present.
	 * @param xPath the element xpath
	 * @param attr the arribute name
	 * @param wait the maximum time to wait for the element to be present. A zero or negative duration disables
	 * waiting.
	 * @return the element attribute value
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	default String getAttribute(String xPath, String attr, Duration wait) throws XValueReaderException
	{
		return getAttribute(xPath, attr);
	}

	/**
	 * Get the attribute identified by the element xpath and attribute name.
	 * @param xPath the element xpath
	 * @param attr the arribute name
	 * @return the element attribute value
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	List<String> getAttributes(String xPath, String attr) throws XValueReaderException;

	/**
	 * Get the attribute of the elements identified by the xpath, waiting for there to be at least one element.
	 * @param xPath the element xpath
	 * @param attr the attribute name
	 * @param wait the maximum time to wait for an element to be present. A zero or negative duration disables
	 * waiting.
	 * @return the values, empty if there are no elements
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	default List<String> getAttributes(String xPath, String attr, Duration wait) throws XValueReaderException
	{
		return getAttributes(xPath, attr);
	}
	
	/**
	 * Navigates to the provided url.
	 * @param url the target url
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	void navigateTo(URL url) throws XValueReaderException;
	
	/**
	 * Navigates back.
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	void navigateBack() throws XValueReaderException;
	
	/**
	 * Get the browser used by the value reader.
	 * @return the browser.
	 */
	IBrowser getBrowser();
	
	/**
	 * Opens a new browser window.
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	void openNewWindow() throws XValueReaderException;
	
	/**
	 * Closes the current browser window.
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XValueReaderException if there's an error
	 */
	void closeWindow() throws XValueReaderException;
	
	/**
	 * Gets the title of the current window.
	 * @return the title of the current window.
	 * @throws XValueReaderException if an error occurs
	 */
	String getWindowTitle() throws XValueReaderException;
}
