package guru.nicks.commons.jpa.impl;

import guru.nicks.commons.jpa.JpaInference;
import guru.nicks.commons.jpa.domain.FullTextSearchAwareEntity;
import guru.nicks.commons.jpa.domain.JpaConstants;
import guru.nicks.commons.jpa.repository.EnhancedJpaRepository;
import guru.nicks.commons.jpa.repository.EnhancedJpaSearchRepository;
import guru.nicks.commons.jpa.repository.EnhancedJpaSearchRepositoryFragment;
import guru.nicks.commons.utils.text.FullTextSearchUtils;
import guru.nicks.commons.utils.text.NgramUtilsConfig;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.EntityPath;
import com.querydsl.core.types.Order;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.Predicate;
import com.querydsl.core.types.dsl.EntityPathBase;
import com.querydsl.core.types.dsl.Expressions;
import com.querydsl.core.types.dsl.PathBuilderFactory;
import com.querydsl.core.types.dsl.StringTemplate;
import com.querydsl.jpa.impl.JPAQuery;
import jakarta.persistence.EntityGraph;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.metamodel.EntityType;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Persistable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph.EntityGraphType;
import org.springframework.data.jpa.repository.support.Querydsl;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.transaction.annotation.Transactional;

import java.io.Serializable;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import static guru.nicks.commons.validation.dsl.ValiDsl.checkNotNull;

/**
 * Fragment implementation for {@link EnhancedJpaSearchRepositoryFragment}. Extends
 * {@link EnhancedJpaRepositoryFragmentImpl} and provides search-related functionality described in
 * {@link EnhancedJpaSearchRepositoryFragment}. It's a plain class, NOT a Spring bean: it's instantiated per repository
 * by {@code EnhancedJpaRepositoryFactory#getRepositoryFragments(...)} and therefore must never become a singleton.
 *
 * @param <T>  entity type
 * @param <ID> primary key type
 * @param <E>  exception type to throw when entity is not found
 * @param <F>  search filter type
 */
// fragment methods participate in the repository proxy's transaction interceptor, so mirror SimpleJpaRepository
// transactional semantics
@Transactional(readOnly = true)
@SuppressWarnings("java:S119")  // allow type names like 'ID'
@Slf4j
public class EnhancedJpaSearchRepositoryFragmentImpl<T extends Persistable<ID>,
        ID extends Serializable,
        E extends RuntimeException,
        F>
        extends EnhancedJpaRepositoryFragmentImpl<T, ID, E>
        implements EnhancedJpaSearchRepositoryFragment<T, ID, F> {

    /**
     * Keeps {@link FullTextSearchAwareEntity#getNgramUtilsConfig()} for {@code T}. The reason to not use atomics is
     * that they don't have a mechanism to guarantee that the Lambda computing a value is run only once.
     * <p>
     * WARNING: this approach assumes that the config is the same for all instances of each entity class.
     */
    private static final Cache<Class<? extends Persistable<?>>, NgramUtilsConfig> ngramUtilsConfigCache =
            Caffeine.newBuilder().build();

    private final ObjectMapper objectMapper;

    /**
     * Creates a new {@link EnhancedJpaSearchRepositoryFragmentImpl}.
     *
     * @param entityManager               must not be {@code null}
     * @param originalRepositoryInterface declared in the original repository via (after) {@code extends}
     * @param jpaInference                must not be {@code null}
     * @param applicationContext          must not be {@code null}
     * @param objectMapper                must not be {@code null}
     * @throws IllegalArgumentException if {@code originalRepositoryInterface} is not a subclass of
     *                                  {@link EnhancedJpaSearchRepository} or does not implement all required methods
     *                                  (as per {@link EnhancedJpaSearchRepositoryFragment#METHODS_TO_IMPLEMENT})
     */
    public EnhancedJpaSearchRepositoryFragmentImpl(EntityManager entityManager,
            Class<? extends EnhancedJpaRepository<T, ID, E>> originalRepositoryInterface,
            JpaInference jpaInference, ApplicationContext applicationContext, ObjectMapper objectMapper) {
        super(entityManager, originalRepositoryInterface, jpaInference, applicationContext);

        if (!EnhancedJpaSearchRepository.class.isAssignableFrom(originalRepositoryInterface)) {
            throw new IllegalArgumentException("Interface [" + originalRepositoryInterface.getName()
                    + "] must be a subclass of [" + EnhancedJpaSearchRepository.class.getName() + "]");
        }

        Set<String> defaultMethods = Arrays.stream(originalRepositoryInterface.getDeclaredMethods())
                .filter(Method::isDefault)
                .map(Method::getName)
                .collect(Collectors.toSet());
        // sort methods for better readability
        Collection<String> missingMethods = new TreeSet<>(METHODS_TO_IMPLEMENT);
        missingMethods.removeAll(defaultMethods);

        // check if all required methods are implemented in the interface i.e. are 'default' ones
        if (!missingMethods.isEmpty()) {
            throw new IllegalArgumentException("Interface [" + originalRepositoryInterface.getName()
                    + "] is missing the following 'default' methods declared in ["
                    + EnhancedJpaSearchRepository.class.getName() + "]: "
                    + missingMethods);
        }

        this.objectMapper = objectMapper;
        log.debug("Wrapped {}", originalRepositoryInterface.getName());
    }

    /**
     * Delegates to the original repository where this method must be implemented. If there's no implementation, Spring
     * Data calls this method again and again, which results in an eternal loop and a {@link StackOverflowError}.
     */
    @Override
    public BooleanBuilder convertToSearchBuilder(F filter) {
        return getOriginalRepositoryProxy().convertToSearchBuilder(filter);
    }

    /**
     * Delegates to the original repository where this method must be implemented. If there's no implementation, Spring
     * Data calls this method again and again, which results in an eternal loop and a {@link StackOverflowError}.
     */
    @Override
    public Page<T> findByFilter(F filter, Pageable pageable) {
        return getOriginalRepositoryProxy().findByFilter(filter, pageable);
    }

    @Override
    public Page<T> findByFilter(F filter, Supplier<String> fullTextSearchSupplier, Pageable pageable,
            EntityPathBase<T> queryDslEntity, Supplier<EntityGraph<T>> entityGraphSupplier) {
        log.debug("Finding [{}]: filter {} / pagination {}", getEntityClass().getName(), filter, pageable);

        var searchQuery = new JPAQuery<T>(getEntityManager())
                .select(queryDslEntity)
                .from(queryDslEntity);

        BooleanBuilder searchBuilder = convertToSearchBuilder(filter);
        Pageable oldPageable = pageable;
        pageable = setupFullTextSearch(fullTextSearchSupplier, pageable, queryDslEntity, searchBuilder, searchQuery);

        // by method contract, this means no FTS
        if (pageable == oldPageable) {
            searchQuery.where(searchBuilder);
            applyPaginationAndSort(searchQuery, pageable, queryDslEntity);
        }

        // no need to apply the entity graph because, being a set of LEFT JOINs, it doesn't affect the count
        var countQuery = new JPAQuery<>(getEntityManager())
                .select(queryDslEntity.count())
                .from(queryDslEntity)
                .where(searchBuilder);

        Optional.ofNullable(entityGraphSupplier.get())
                .ifPresent(graph -> searchQuery.setHint(EntityGraphType.FETCH.getKey(), graph));
        // this is how Spring Data applies pagination to queries (the query is already limited, see above)
        return PageableExecutionUtils.getPage(searchQuery.fetch(), pageable, countQuery::fetchOne);
    }

    @Override
    public Predicate createJsonContainsPredicate(String propertyName, Object value) {
        // validate property name to prevent SQL injection
        if (!SQL_COLUMN_NAME_PREDICATE.test(propertyName)) {
            throw new IllegalArgumentException("Invalid property name");
        }

        String fieldValueAsJson;
        // JSON escaping does NOT escape single quotes, therefore they are escaped separately below
        try {
            fieldValueAsJson = objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalArgumentException("JSON error: " + e.getMessage(), e);
        }

        // WARNING: don't pass '{0}' to booleanTemplate(), rather embed the value, or the query generated will have
        // invalid positional argument indexes (seems their bug)
        String sql = String.format(Locale.US, getSqlDialect().getJsonContainsTemplate(),
                propertyName, escapeSqlLiteral(fieldValueAsJson));
        return Expressions.booleanTemplate(sql);
    }

    @Transactional
    @Override
    public long rebuildFullTextSearchData() {
        checkFullTextSearchCapable();

        // route reads/writes through the repository proxy to preserve transactions and user overrides
        EnhancedJpaSearchRepository<T, ID, E, F> repository = getOriginalRepositoryProxy();
        String idAttributeName = getIdAttributeName();
        long processedCount = 0;
        int pageNumber = 0;
        Page<T> page;

        do {
            // sort by ID for deterministic pagination: rows change between page fetches, IDs don't
            page = repository.findAll(PageRequest.of(
                    pageNumber, JpaConstants.INTERNAL_PAGE_SIZE,
                    Sort.by(Sort.Direction.ASC, idAttributeName)));

            processedCount += rebuildAndPersist(page.getContent(), repository);
            pageNumber++;
        } while (page.hasNext());

        log.info("Rebuilt FTS data of [{}]: {} entities processed", getEntityClass().getName(), processedCount);
        return processedCount;
    }

    /**
     * Rebuilds the FTS data of the given (already loaded) entities and persists the batch: triggers an enforced
     * rebuild, saves the batch and clears the persistence context to keep memory bounded.
     * <p>
     * Enforced rebuild ignores a still-matching checksum: rows with stale ngrams but an unchanged raw-text checksum
     * (e.g. after a lemmatization fix) get rebuilt. The {@link PreUpdate @PreUpdate} callback at flush time then
     * cheaply short-circuits on the already-updated checksum instead of recomputing the ngrams a second time.
     *
     * @param entities   entities to rebuild, loaded fresh from DB
     * @param repository repository proxy to write through
     * @return number of entities processed
     */
    private int rebuildAndPersist(List<T> entities, EnhancedJpaSearchRepository<T, ID, E, F> repository) {
        for (T entity : entities) {
            var ftsAwareEntity = (FullTextSearchAwareEntity<?>) entity;
            ftsAwareEntity.rebuildFullTextSearchData(true);
        }

        repository.saveAllAndFlush(entities);
        // release memory
        getEntityManager().clear();

        return entities.size();
    }

    /**
     * Fails fast when the repository's domain type cannot participate in full-text search reindexing.
     *
     * @throws IllegalStateException domain type does not extend {@link FullTextSearchAwareEntity}
     */
    private void checkFullTextSearchCapable() {
        // a wrong domain type is a configuration error
        if (!FullTextSearchAwareEntity.class.isAssignableFrom(getEntityClass())) {
            throw new IllegalStateException("Entity class [" + getEntityClass().getName()
                    + "] must extend [" + FullTextSearchAwareEntity.class.getName()
                    + "] to support full-text search reindexing");
        }
    }

    @SuppressWarnings("unchecked")
    @Override // calls parent method and casts the result
    protected Class<? extends EnhancedJpaSearchRepository<T, ID, E, F>> getOriginalRepositoryInterface() {
        return (Class<? extends EnhancedJpaSearchRepository<T, ID, E, F>>) super.getOriginalRepositoryInterface();
    }

    @Override // calls parent method and casts the result
    protected EnhancedJpaSearchRepository<T, ID, E, F> getOriginalRepositoryProxy() {
        return (EnhancedJpaSearchRepository<T, ID, E, F>) super.getOriginalRepositoryProxy();
    }

    /**
     * Adds pagination and sorting, if any, to the query.
     *
     * @param query          query
     * @param pageable       pagination/sorting request
     * @param queryDslEntity retrieved from QueryDSL as {@code QSomeEntity.someEntity}
     */
    private void applyPaginationAndSort(JPAQuery<?> query, Pageable pageable, EntityPath<T> queryDslEntity) {
        var tmpQueryDsl = new Querydsl(getEntityManager(), (new PathBuilderFactory()).create(queryDslEntity.getType()));
        tmpQueryDsl.applyPagination(pageable, query);
    }

    /**
     * If search text returned by the given supplier is blank, does nothing and returns. Otherwise:
     * <ul>
     *  <li>instantiates {@link #getEntityClass()} (once) in order to retrieve
     *      {@link FullTextSearchAwareEntity#getNgramUtilsConfig()}</li>
     *  <li>adds search text and its ngrams (to match them against ngrams stored in DB) to {@code searchBuilder} as
     *      'OR'; the more ngrams match, the greater is the search rank</li>
     *  <li>if {@code pageable} specifies a field to sort by (but not
     *      {@value FullTextSearchAwareEntity#SEARCH_RANK_PSEUDOFIELD}), adds it to {@code query}</li>
     *  <li>otherwise, sets up sort by {@value FullTextSearchAwareEntity#SEARCH_RANK_PSEUDOFIELD} (desc) - adds it to
     *      {@code query} (offset and limit are borrowed from {@code pageable})</li>
     * </ul>
     *
     * @param fullTextSearchSupplier supplier for full-text search text, returns {@code null} if FTS is not needed
     * @param pageable               pagination/sorting request
     * @param queryDslEntity         retrieved from QueryDSL as {@code QSomeEntity.someEntity}
     * @param searchBuilder          already existing (possibly empty) QueryDSL predicate
     * @param query                  can have {@code SELECT} and {@code FROM} clauses only (no pagination or sorting)
     * @return {@code pageable} argument if no full-text search has been stored in {@code searchQuery}, or a new
     *         {@code pageable} otherwise (with sort criteria possibly altered as described above)
     * @throws IllegalArgumentException {@link #getEntityClass()} doesn't extend {@link FullTextSearchAwareEntity}
     */
    private Pageable setupFullTextSearch(Supplier<String> fullTextSearchSupplier, Pageable pageable,
            EntityPathBase<T> queryDslEntity, BooleanBuilder searchBuilder, JPAQuery<T> query) {
        String fts = fullTextSearchSupplier.get();
        // if no FTS was requested, don't check entity class (see below)
        if (StringUtils.isBlank(fts)) {
            return pageable;
        }

        // validate that entity supports full-text search
        if (!FullTextSearchAwareEntity.class.isAssignableFrom(getEntityClass())) {
            throw new IllegalArgumentException("Entity class [" + getEntityClass().getName()
                    + "] must extend [" + FullTextSearchAwareEntity.class.getName()
                    + "] to support full-text search");
        }

        SequencedSet<String> chunks = FullTextSearchUtils.createFtsChunks(fts, getNgramUtilsConfig());
        // the tokenizer strips punctuation (incl. quotes), but SQL safety must not depend on that invariant -
        // escape the final condition anyway
        String q = escapeSqlLiteral(getSqlDialect().createLenientFullTextSearchCondition(chunks));

        // WARNING: don't pass '{0}' to booleanTemplate(), rather embed the value, or the query generated will have
        // invalid positional argument indexes (seems their bug)
        String sql = String.format(Locale.US, getSqlDialect().getFullTextSearchTemplate(),
                FullTextSearchAwareEntity.FULL_TEXT_SEARCH_DATA_PROPERTY, q);
        searchBuilder.and(Expressions.booleanTemplate(sql));
        query.where(searchBuilder);

        return fixSortCriteria(pageable, queryDslEntity, query, q);
    }

    /**
     * Adjusts the sorting criteria for FTS. If the original {@code pageable} specifies a sort order other than by
     * {@value FullTextSearchAwareEntity#SEARCH_RANK_PSEUDOFIELD}, that order is applied. Otherwise, the query is sorted
     * by search rank in descending order.
     *
     * @param pageable       original pagination and sorting request
     * @param queryDslEntity QueryDSL entity path for the query.
     * @param query          query object to which the sorting and pagination will be applied
     * @param q              full-text search query string used to calculate the search rank
     * @return A new {@link Pageable} object reflecting the applied sort criteria. This will be a clone of the original
     *         if its sort was used, or a new instance with sorting by search rank.
     */
    private Pageable fixSortCriteria(Pageable pageable, EntityPathBase<T> queryDslEntity, JPAQuery<T> query, String q) {
        // caller intends to sort, but not by search rank - do it
        if (pageable.getSort().isSorted()
                && (pageable.getSort().getOrderFor(FullTextSearchAwareEntity.SEARCH_RANK_PSEUDOFIELD) == null)) {
            applyPaginationAndSort(query, pageable, queryDslEntity);

            // return a clone of the original pageable because FTS is in effect
            return pageable.isUnpaged()
                    ? Pageable.unpaged(pageable.getSort())
                    : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), pageable.getSort());
        }

        String sql = String.format(Locale.US, getSqlDialect().getFullTextSearchRankTemplate(),
                FullTextSearchAwareEntity.FULL_TEXT_SEARCH_DATA_PROPERTY, q);
        // WARNING: don't pass '{0}' to stringTemplate(), rather embed the value, or the query generated will have
        // invalid positional argument indexes (seems their bug)
        StringTemplate sortBySearchRank = Expressions.stringTemplate(sql);

        // sort by search rank (always desc) which is an SQL function
        query.offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .orderBy(new OrderSpecifier<>(Order.DESC, sortBySearchRank));

        // for caller, search rank looks like a special property
        Sort newSort = Sort.by(
                Sort.Order.desc(FullTextSearchAwareEntity.SEARCH_RANK_PSEUDOFIELD));
        return pageable.isUnpaged()
                ? Pageable.unpaged(newSort)
                : PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), newSort);
    }

    /**
     * Retrieves ngram configuration for {@link #getEntityClass()} once - using a cache. This approach assumes that the
     * ngram configuration is the same for all instances of each class.
     *
     * @return the ngram configuration for the entity class
     */
    private NgramUtilsConfig getNgramUtilsConfig() {
        return ngramUtilsConfigCache.get(getEntityClass(), clazz -> {
            // each entity must have a default constructor
            var entity = (FullTextSearchAwareEntity<?>) BeanUtils.instantiateClass(clazz);
            return checkNotNull(entity.getNgramUtilsConfig(), clazz.getName() + ".ngramUtilsConfig");
        });
    }

    /**
     * Resolves the ID attribute (property) name of {@link #getEntityClass()} from the JPA metamodel, for building the
     * deterministic sort used by {@link #rebuildFullTextSearchData()}.
     *
     * @return ID attribute name of the entity
     */
    private String getIdAttributeName() {
        EntityType<T> entityType = getEntityManager().getMetamodel().entity(getEntityClass());
        return entityType.getId(entityType.getIdType().getJavaType()).getName();
    }

    /**
     * Doubles single quotes so the given text can be safely embedded into an SQL string literal: an unescaped quote
     * (e.g. in a search value like {@code x' || (SELECT 1) || '}) would terminate the literal and let the rest be
     * interpreted as SQL.
     *
     * @param s text to escape
     * @return escaped text
     */
    private static String escapeSqlLiteral(String s) {
        return s.replace("'", "''");
    }

}
