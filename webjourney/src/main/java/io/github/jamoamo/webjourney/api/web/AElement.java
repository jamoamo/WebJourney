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
package io.github.jamoamo.webjourney.api.web;

import java.time.Duration;
import java.util.List;

/**
 * A web element.
 * @author James Amoore
 */
public abstract class AElement
{
	/**
	 * Gets an attribute of the element by name.
	 * @param attribute the attribute name
	 * @return the value of the attribute
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public abstract String getAttribute(String attribute) throws XElementDoesntExistException;
	
	/**
	 * Get the text from the element.
	 * @return element text.
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public abstract String getElementText() throws XElementDoesntExistException;

	/**
	 * Finds a sub-element using the xpath.
	 * @param path the xpath.
	 * @return the sub-element
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public abstract AElement findElement(String path) throws XElementDoesntExistException;
	
	/**
	 * Finds a sub-element using the xpath.
	 * @param path the xpath.
	 * @param optional if the element is optional.
	 * @return the sub-element
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist and 
	 * is not optional
	 */
	public abstract AElement findElement(String path, boolean optional) throws XElementDoesntExistException;

	/**
	 * Finds a sub-element using the xpath, waiting for it to be present.
	 * @param path the xpath.
	 * @param optional if the element is optional.
	 * @param wait the maximum time to wait for the element to be present. A zero or negative duration disables
	 * waiting.
	 * @return the sub-element
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist and
	 * is not optional
	 */
	public AElement findElement(String path, boolean optional, Duration wait) throws XElementDoesntExistException
	{
		return findElement(path, optional);
	}

	/**
	 * Finds a list of sub-element using the xpath.
	 * @param path the xpath.
	 * @return list of sub-elements
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public abstract List<? extends AElement> findElements(String path) throws XElementDoesntExistException;

	/**
	 * Finds a list of sub-element using the xpath, waiting for there to be at least one.
	 * @param path the xpath.
	 * @param wait the maximum time to wait for a sub-element to be present. A zero or negative duration disables
	 * waiting.
	 * @return list of sub-elements
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public List<? extends AElement> findElements(String path, Duration wait) throws XElementDoesntExistException
	{
		return findElements(path);
	}
	
	/**
	 * Clicks the element.
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public abstract void click() throws XElementDoesntExistException;
	
	/**
	 * Enters Text to the element.
	 * @param text the text to enter in the element
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public abstract void enterText(String text) throws XElementDoesntExistException;

	/**
	 * Get children by tag name.
	 * @param childElementType the tag.
	 * @return all the children of the element that have the given tag.
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public abstract List<? extends AElement> getChildrenByTag(String childElementType) 
		throws XElementDoesntExistException;

	/**
	 * Get the tag of the element.
	 * @return the element's tag
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if the element doesn't exist
	 */
	public abstract String getTag() throws XElementDoesntExistException;

	/**
	 * Indicates if the element exists in the current context.
	 * @return true if the element exists
	 */
	public abstract boolean exists();

	/**
	 * Gets the string values of the text node(s) matched by the xpath, evaluated relative to this element.
	 * <p>
	 * Unlike {@link #findElement(String)} and {@link #findElements(String)}, the xpath here is expected to
	 * resolve directly to a text node or a set of text nodes (for example {@code following-sibling::text()[1]}),
	 * which cannot be represented as an {@link AElement}.
	 * @param xPath the xpath to the text node(s), evaluated relative to this element.
	 * @return the text values of the matched text nodes, in document order. An empty list if none match.
	 * @throws io.github.jamoamo.webjourney.api.web.XElementDoesntExistException if this element doesn't exist
	 */
	public abstract List<String> getTextNodeValues(String xPath) throws XElementDoesntExistException;

}
