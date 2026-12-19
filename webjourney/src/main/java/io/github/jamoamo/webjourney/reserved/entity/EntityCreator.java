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

import io.github.jamoamo.webjourney.annotation.ExtractTextValue;
import io.github.jamoamo.webjourney.api.entity.IEntityCache;
import io.github.jamoamo.webjourney.api.entity.IEntityCreationListener;
import io.github.jamoamo.webjourney.api.event.EntityScrapeCompletedEvent;
import io.github.jamoamo.webjourney.api.event.EntityScrapeStartedEvent;
import io.github.jamoamo.webjourney.api.web.AElement;
import io.github.jamoamo.webjourney.api.web.IBrowser;
import java.lang.reflect.InvocationTargetException;
import java.util.Optional;
import java.util.List;
import org.apache.commons.beanutils.BeanUtils;
import org.apache.commons.beanutils.ConvertUtils;
import org.apache.commons.beanutils.converters.DoubleConverter;
import org.apache.commons.beanutils.converters.IntegerConverter;
import org.apache.commons.beanutils.converters.LongConverter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

/**
 * Creator of entities.
 *
 * @author James Amoore
 * @param <T> the type of the entity
 */
public final class EntityCreator<T>
{
	private static final String LOGGING_ENTITY_FIELD_LABEL = "labels.WebJourney.scrape.entity.field";
	private static final String LOGGING_ENTITY_CLASS_LABEL = "labels.WebJourney.scrape.entity.class";
	private static final String LOGGING_ENTITY_PATH_LABEL = "labels.WebJourney.scrape.entity.path";
	private static final Logger LOGGER = LoggerFactory.getLogger(EntityCreator.class);

	private EntityCreationContext context;
	private final EntityDefn<T> defn;
	private AElement element;
	private boolean useCache = false;
	private List<IEntityCreationListener> creationListeners;

	/**
	 * Creates a new instance.
	 * <p>
	 * This constructor is used when the entity will be scraped directly from a whole page (e.g. via
	 * {@code consumePage} or an {@code @ExtractFromUrl}-navigated page), rather than from a parent element. Such
	 * an entity cannot have fields using {@link ExtractTextValue}, which requires a parent element context - see
	 * {@link #EntityCreator(EntityDefn, AElement, List)}.
	 *
	 * @param defn              The entity definition to create an instance for
	 * @param useCache          if the cache should be used
	 * @param creationListeners the creation listeners
	 *
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XEntityDefinitionException if a field of the entity
	 * uses {@link ExtractTextValue}, which requires a parent element context unavailable to a page-level entity.
	 */
	public EntityCreator(
		EntityDefn<T> defn,
		boolean useCache,
		List<IEntityCreationListener> creationListeners)
		throws XEntityDefinitionException
	{
		this.defn = defn;
		this.useCache = useCache;
		this.creationListeners = creationListeners;
		validateNoTextNodeExtractionAtPageLevel(defn);
	}

	private static void validateNoTextNodeExtractionAtPageLevel(EntityDefn<?> defn)
		throws XEntityDefinitionException
	{
		for(EntityFieldDefn fieldDefn : defn.getEntityFields())
		{
			if(fieldDefn.getField().isAnnotationPresent(ExtractTextValue.class))
			{
				throw new XEntityDefinitionException(defn.getFieldType(),
					"field [" + fieldDefn.getFieldName() + "] uses @ExtractTextValue, which requires a parent "
					+ "element context and cannot be used on an entity scraped directly from a page (via "
					+ "consumePage or @ExtractFromUrl). Move this field to an entity that is itself extracted "
					+ "via @ExtractValue from a repeated or nested element.");
			}
		}
	}

	/**
	 * Creates a new instance.
	 *
	 * @param defn      The entity definition to create an instance for.
	 * @param element   The parent element.
	 * @param listeners the creation listeners
	 */
	public EntityCreator(
		EntityDefn<T> defn,
		AElement element,
		List<IEntityCreationListener> listeners)
	{
		this.defn = defn;
		this.element = element;
	}

	/**
	 * Looks up a previously scraped entity by its source URL. This is intended to be called <em>before</em>
	 * navigating to the URL, so that a hit avoids the page visit.
	 * <p>
	 * On a hit the creation listeners and journey passengers are notified (started, then created with the
	 * returned copy) so observers stay balanced. Cache failures are logged and treated as a miss.
	 *
	 * @param sourceUrl the source URL as extracted from the parent page
	 * @param context   the entity creation context
	 *
	 * @return an independent copy of the cached entity, or empty on a miss or if caching is not in use.
	 */
	Optional<T> findCached(String sourceUrl, EntityCreationContext context)
	{
		Optional<IEntityCache> cache = cacheFor(context);
		String url = CacheUrls.normalise(sourceUrl);
		if(cache.isEmpty() || url == null)
		{
			return Optional.empty();
		}
		try
		{
			Optional<Object> cached = cache.get().get(this.defn.getFieldType(), url);
			if(cached.isEmpty())
			{
				LOGGER.debug("Entity cache miss [{}:@:{}]", this.defn.getFieldType().getName(), url);
				return Optional.empty();
			}
			T entity = this.defn.getFieldType().cast(cached.get());
			LOGGER.debug("Retrieving entity from cache [{}:@:{}]", this.defn.getFieldType().getName(), url);
			fireEntityCreationStarted(context);
			fireEntityCreated(context, entity);
			return Optional.of(entity);
		}
		catch(RuntimeException ex)
		{
			LOGGER.warn("Entity cache lookup failed for {}; treating as a miss", url, ex);
			return Optional.empty();
		}
	}

	/**
	 * Stores a fully and successfully scraped entity under its source URL. Null entities are never stored and
	 * cache failures are logged and ignored.
	 *
	 * @param sourceUrl the source URL as extracted from the parent page (not the post-redirect URL)
	 * @param entity    the entity
	 * @param context   the entity creation context
	 */
	void storeCached(String sourceUrl, T entity, EntityCreationContext context)
	{
		Optional<IEntityCache> cache = cacheFor(context);
		String url = CacheUrls.normalise(sourceUrl);
		if(cache.isEmpty() || url == null || entity == null)
		{
			return;
		}
		try
		{
			LOGGER.debug("Storing entity to cache [{}:@:{}]", this.defn.getFieldType().getName(), url);
			cache.get().put(this.defn.getFieldType(), url, entity);
		}
		catch(RuntimeException ex)
		{
			LOGGER.warn("Entity cache store failed for {}; continuing without caching", url, ex);
		}
	}

	private Optional<IEntityCache> cacheFor(EntityCreationContext ctx)
	{
		if(!this.useCache || ctx == null)
		{
			return Optional.empty();
		}
		return ctx.getEntityCache();
	}

	/**
	 * Create a new entity.
	 *
	 * @param browser The browser to use.
	 *
	 * @return The newly created entity.
	 *
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XEntityFieldScrapeException if a field could
	 *                                                                                     not be
	 *                                                                                     scraped.
	 */
	public T createNewEntity(IBrowser browser) throws XEntityFieldScrapeException
	{
		return this.createNewEntity(browser, null);
	}

	/**
	 * Create a new entity.
	 *
	 * @param browser The browser to use.
	 * @param context The entity creation context if an entity creation is already in progress.
	 *
	 * @return The newly created entity.
	 *
	 * @throws io.github.jamoamo.webjourney.reserved.entity.XEntityFieldScrapeException if a field could
	 *                                                                                     not be
	 *                                                                                     scraped.
	 */
	public T createNewEntity(IBrowser browser, EntityCreationContext context) throws XEntityFieldScrapeException
	{
		MDC.put(LOGGING_ENTITY_CLASS_LABEL, this.defn.getFieldType().getCanonicalName());
		this.context = context == null ? new EntityCreationContext(
			this.defn) : context;
		T result = null;
		try
		{
			IValueReader reader = this.element == null ? new BrowserValueReader(
				browser)
				: new ParentElementValueReader(
					browser,
					this.element);
			result = createNewEntity(reader);
		}
		finally
		{
			MDC.remove(LOGGING_ENTITY_CLASS_LABEL);
			this.context = null;
		}
		return result;
	}

	/**
	 * Create a new entity.
	 *
	 * @param reader the value ready to use
	 *
	 * @return The newly created entity
	 */
	T createNewEntity(IValueReader reader) throws XEntityFieldScrapeException
	{
		MDC.put(LOGGING_ENTITY_CLASS_LABEL, this.defn.getFieldType().getCanonicalName());
		fireEntityCreationStarted(this.context);
		LOGGER.debug("Creating new entity of type " + this.defn.getFieldType().getCanonicalName());
		T instance = null;
		try
		{
			LOGGER.debug("Creating new entity of type " + this.defn.getFieldType().getCanonicalName());
			instance = this.defn.createInstance();
			for (EntityFieldDefn fieldDefn : this.defn.getEntityFields())
			{
				LOGGER.debug("Processing field: " + fieldDefn.getFieldName());
				processFieldDefn(fieldDefn, instance, reader);
				LOGGER.debug("Processed field: " + fieldDefn.getFieldName());
			}
			fireEntityCreated(this.context, instance);
		}
		finally
		{
			MDC.remove(LOGGING_ENTITY_CLASS_LABEL);
		}
		LOGGER.debug("Created new entity of type " + this.defn.getFieldType().getCanonicalName());
		return instance;
	}

	private void processFieldDefn(EntityFieldDefn fieldDefn, T instance, IValueReader reader)
		throws IllegalArgumentException,
		XEntityFieldScrapeException
	{
		try
		{
			this.context.processField(fieldDefn);
			MDC.put(LOGGING_ENTITY_FIELD_LABEL,
				this.defn.getFieldType().getCanonicalName() + "[" + fieldDefn.getFieldName() + "]");
			LOGGER.debug("Setting field: " + fieldDefn.getFieldName());
			scrapeField(fieldDefn, instance, reader);
		}
		finally
		{
			MDC.remove(LOGGING_ENTITY_FIELD_LABEL);
			this.context.fieldProcessComplete();
		}
	}

	private void scrapeField(EntityFieldDefn defn, T instance, IValueReader reader) throws XEntityFieldScrapeException
	{
		try
		{
			Object value = scrapeValue(defn, reader);
			LOGGER
				.debug("Set field value: " + defn.getFieldName() + " = " + (value == null ? "(null)" : value.toString()));
			ConvertUtils.register(new IntegerConverter(
				null), Integer.class);
			ConvertUtils.register(new LongConverter(
				null), Long.class);
			ConvertUtils.register(new DoubleConverter(
				null), Double.class);
			LOGGER
				.debug("Setting property: " + defn.getFieldName() + " = " + (value == null ? "(null)" : value.toString()));
			BeanUtils.setProperty(instance, defn.getFieldName(), value);
		}
		catch (IllegalAccessException | InvocationTargetException ex)
		{
			throw new XEntityFieldScrapeException(
				ex);
		}
		catch (XEntityEvaluationException ex)
		{
			LOGGER.atError()
				.setMessage("Failure scraping field")
				.setCause(ex)
				.addKeyValue(LOGGING_ENTITY_PATH_LABEL, this.context.getContext())
				.addKeyValue("error.message", ex.getMessage())
				.log();
			throw new XEntityFieldScrapeException(
				ex);
		}
	}

	private Object scrapeValue(EntityFieldDefn defn1, IValueReader reader) throws XEntityEvaluationException
	{
		LOGGER.debug("Scraping value for entity field: {}", defn1.getFieldName());
		return defn1.getEvaluator().evaluate(reader, this.creationListeners, this.context);
	}

	private void fireEntityCreated(EntityCreationContext ctx, T instance)
	{
		if (ctx != null && ctx.getJourneyContext() != null)
		{
			EntityScrapeCompletedEvent event = new EntityScrapeCompletedEvent(ctx.getJourneyContext(), instance);
			ctx.getJourneyContext().getJourneyPassengers().forEach(p ->
			{
				p.entityScrapeCompleted(event);
				p.onEvent(event);
			});
		}

		if (this.creationListeners == null)
		{
			return;
		}
		this.creationListeners.forEach(l -> l.entityCreated(instance));
	}

	private void fireEntityCreationStarted(EntityCreationContext ctx)
	{
		if (ctx != null && ctx.getJourneyContext() != null)
		{
			EntityScrapeStartedEvent event =
				new EntityScrapeStartedEvent(ctx.getJourneyContext(), this.defn.getFieldType());
			ctx.getJourneyContext().getJourneyPassengers().forEach(p ->
			{
				p.entityScrapeStarted(event);
				p.onEvent(event);
			});
		}

		if (this.creationListeners == null)
		{
			return;
		}
		this.creationListeners.forEach(listener -> listener.entityCreationStarted(this.defn.getFieldType()));
	}

}
