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
 * A Web page containing elements to be manipulated.
 * @author James Amoore
 */
public interface IWebPage
{
	/**
	 * Find an element that matches the xpath expression.
	 *
	 * @param xPath xPath expression to the element.
	 *
	 * @return the found Element.
	 * @throws io.github.jamoamo.webjourney.api.web.XWebException if a browsing error occurs
	 */
	AElement getElement(String xPath) throws XWebException;
	
	/**
	 * Find an element that matches the xpath expression.
	 *
	 * @param xPath xPath expression to the element.
	 * @param optional indicates if the element is optional.
	 *
	 * @return the found Element.
	 * @throws io.github.jamoamo.webjourney.api.web.XWebException if a browsing error occurs
	 */
	AElement getElement(String xPath, boolean optional) throws XWebException;

	/**
	 * Find an element that matches the xpath expression, waiting for it to be present.
	 *
	 * @param xPath xPath expression to the element.
	 * @param optional indicates if the element is optional.
	 * @param wait the maximum time to wait for the element to be present. A zero or negative duration disables
	 * waiting.
	 *
	 * @return the found Element.
	 * @throws io.github.jamoamo.webjourney.api.web.XWebException if a browsing error occurs
	 */
	default AElement getElement(String xPath, boolean optional, Duration wait) throws XWebException
	{
		return getElement(xPath, optional);
	}

	/**
	 * Find a list of elements that match the xpath expression.
	 *
	 * @param xPath xPath expression to the elements.
	 *
	 * @return the found Elements.
	 * @throws io.github.jamoamo.webjourney.api.web.XWebException if a browsing error occurs
	 */
	List<? extends AElement> getElements(String xPath) throws XWebException;

	/**
	 * Find a list of elements that match the xpath expression, waiting for there to be at least one.
	 *
	 * @param xPath xPath expression to the elements.
	 * @param wait the maximum time to wait for an element to be present. A zero or negative duration disables
	 * waiting.
	 *
	 * @return the found Elements.
	 * @throws io.github.jamoamo.webjourney.api.web.XWebException if a browsing error occurs
	 */
	default List<? extends AElement> getElements(String xPath, Duration wait) throws XWebException
	{
		return getElements(xPath);
	}
	
	/**
	 * Find a list of elements that match the xpath expression.
	 *
	 * @param tag the tag of the children to return
	 *
	 * @return the found Elements.
	 * @throws io.github.jamoamo.webjourney.api.web.XWebException if a browsing error occurs
	 */
	List<? extends AElement> getElementsByTag(String tag) throws XWebException;
}
