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
package io.github.jamoamo.webjourney.api.entity;

import java.util.Optional;

/**
 * A cache of entities scraped from a source URL (via {@code @ExtractFromUrl} style extraction).
 * <p>
 * The cache is consulted <em>before</em> the browser navigates to the source URL, so a hit skips the page visit
 * altogether. Entries are keyed on the entity class and the <em>source</em> URL (the URL as it appeared in the
 * parent page, normalised: fragment dropped, scheme and host lower-cased), never the post-redirect URL.
 * <p>
 * <b>Contract for implementations</b>
 * <ul>
 * <li>Implementations must be thread-safe; a single instance may be shared by concurrent journeys.</li>
 * <li>{@link #get(Class, String)} must return an <em>independent</em> instance on every call, so callers
 * mutating a returned entity never affect the cache or other callers.</li>
 * <li>{@link #put(Class, String, Object)} must store state independent of the caller's object, so later
 * mutation of the argument does not affect the cache.</li>
 * <li>Implementations should be bounded and/or expire entries; WebJourney does not manage eviction.</li>
 * <li>Only fully, successfully scraped entities are ever passed to {@code put}.</li>
 * <li>A failure thrown by an implementation is logged and treated as a cache miss (for {@code get}) or ignored
 * (for {@code put}); it never fails a scrape.</li>
 * </ul>
 *
 * @author James Amoore
 */
public interface IEntityCache
{
	/**
	 * Gets a cached entity.
	 *
	 * @param entityType the entity class.
	 * @param sourceUrl  the normalised source URL.
	 *
	 * @return an independent copy of the cached entity, or empty if there is no live entry.
	 */
	Optional<Object> get(Class<?> entityType, String sourceUrl);

	/**
	 * Stores an entity.
	 *
	 * @param entityType the entity class.
	 * @param sourceUrl  the normalised source URL.
	 * @param entity     the entity; the cache must not retain a reference to this instance.
	 */
	void put(Class<?> entityType, String sourceUrl, Object entity);

	/**
	 * Removes a single entry, if present.
	 *
	 * @param entityType the entity class.
	 * @param sourceUrl  the normalised source URL.
	 */
	void invalidate(Class<?> entityType, String sourceUrl);

	/**
	 * Removes all entries.
	 */
	void invalidateAll();
}
