package guru.nicks.commons.cucumber;

import guru.nicks.commons.cucumber.world.TextWorld;
import guru.nicks.commons.jpa.JpaInference;
import guru.nicks.commons.jpa.impl.EnhancedJpaSearchRepositoryFragmentImpl;
import guru.nicks.commons.jpa.it.domain.TestAuthorEntity;
import guru.nicks.commons.jpa.it.domain.TestEntity;
import guru.nicks.commons.jpa.it.domain.TestEntityFilter;
import guru.nicks.commons.jpa.it.domain.TestEntityNotFoundException;
import guru.nicks.commons.jpa.it.domain.WeightedTestEntity;
import guru.nicks.commons.jpa.it.repo.TestAuthorRepository;
import guru.nicks.commons.jpa.it.repo.TestRepository;
import guru.nicks.commons.jpa.it.repo.WeightedTestRepository;
import guru.nicks.commons.jpa.repository.EnhancedJpaSearchRepository;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.querydsl.core.BooleanBuilder;
import com.querydsl.core.types.Predicate;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Step definitions pinning {@code EnhancedJpaSearchRepositoryFragment}: filter predicates with pagination/sorting,
 * andIfNotNull/andIfNotBlank helpers, the JSON-contains predicate (executed against the PostgreSQL JSON_CONTAINS
 * function) and the full-text search ngram path (executed against the PostgreSQL FULL_TEXT_SEARCH function).
 */
@RequiredArgsConstructor
public class EnhancedJpaSearchRepositoryFragmentSteps {

    // DI
    private final TestRepository testRepository;
    private final TestAuthorRepository testAuthorRepository;
    private final WeightedTestRepository weightedTestRepository;
    //
    private final TransactionTemplate transactionTemplate;
    private final TextWorld textWorld;
    private final JpaInference jpaInference;
    private final EntityManager entityManager;
    // Jackson 2 mapper built locally: Boot 4 doesn't provide an ObjectMapper bean anymore
    private final ObjectMapper objectMapper = JsonMapper.builder().addModule(new JavaTimeModule()).build();
    private final ApplicationContext applicationContext;

    private Page<TestEntity> resultPage;
    private Page<WeightedTestEntity> weightedResultPage;
    private Predicate jsonPredicate;
    private BooleanBuilder builder;
    private AtomicBoolean conditionInvoked;
    private long rebuiltCount;

    /**
     * Persists the default entity set: three entities spread over two authors and users, with JSON metadata.
     */
    @Given("the default documents exist")
    public void theDefaultDocumentsExist() {
        transactionTemplate.executeWithoutResult(tx -> {
            testAuthorRepository.saveAll(List.of(
                    TestAuthorEntity.builder().id("author-alice").name("Alice Author").build(),
                    TestAuthorEntity.builder().id("author-bob").name("Bob Author").build()));
            testRepository.saveAll(List.of(
                    createEntity("doc-1", "Alpha red document", "user-1", "{\"color\":\"red\"}", "author-alice"),
                    createEntity("doc-2", "Beta blue document", "user-1", "{\"color\":\"blue\"}", "author-alice"),
                    createEntity("doc-3", "Gamma green document", "user-2", "{\"color\":\"green\"}", "author-bob")));
        });
    }

    /**
     * Searches entities with a name/user filter, pagination and sorting.
     *
     * @param name   substring to match the entity name against
     * @param userId exact user ID to match
     * @param page   1-based page number
     * @param size   page size
     */
    @When("documents are searched with a filter for name {string} and user {string} requesting page {int} of size {int} sorted by name")
    public void documentsAreSearchedWithAFilterForNameAndUser(String name, String userId, int page, int size) {
        var filter = new TestEntityFilter(name, userId, null, null);
        resultPage = testRepository.findByFilter(filter, PageRequest.of(page - 1, size, Sort.by("name")));
    }

    /**
     * Searches entities with a null filter (no conditions at all).
     */
    @When("documents are searched with a null filter")
    public void documentsAreSearchedWithANullFilter() {
        resultPage = testRepository.findByFilter(null, PageRequest.of(0, 10));
    }

    /**
     * Searches entities with an all-null filter (no conditions at all).
     */
    @When("documents are searched with an empty filter")
    public void documentsAreSearchedWithAnEmptyFilter() {
        resultPage = testRepository.findByFilter(new TestEntityFilter(null, null, null, null),
                PageRequest.of(0, 10));
    }

    /**
     * Searches entities by a value inside the JSON metadata column.
     *
     * @param color color value to look for in the metadata JSON
     */
    @When("documents are searched with a filter for metadata color {string}")
    public void documentsAreSearchedWithAFilterForMetadataColor(String color) {
        resultPage = testRepository.findByFilter(new TestEntityFilter(null, null, color, null),
                PageRequest.of(0, 10));
    }

    /**
     * Searches entities by full-text (ngram fuzzy) search text.
     *
     * @param searchText search text, may be deliberately misspelled
     */
    @When("documents are searched with a full-text search for {string}")
    public void documentsAreSearchedWithAFullTextSearchFor(String searchText) {
        resultPage = testRepository.findByFilter(new TestEntityFilter(null, null, null, searchText),
                PageRequest.of(0, 10));
    }

    /**
     * Searches entities with a null full-text search text (no FTS condition applied).
     */
    @When("documents are searched with a null full-text search")
    public void documentsAreSearchedWithANullFullTextSearch() {
        resultPage = testRepository.findByFilter(new TestEntityFilter(null, null, null, null),
                PageRequest.of(0, 10));
    }

    /**
     * Searches entities with a blank full-text search text (no FTS condition applied).
     */
    @When("documents are searched with a blank full-text search")
    public void documentsAreSearchedWithABlankFullTextSearch() {
        resultPage = testRepository.findByFilter(new TestEntityFilter(null, null, null, " "),
                PageRequest.of(0, 10));
    }

    /**
     * Persists two entities of the weighted-tsvector entity ({@code isWeightedTsvector()} on), whose stored ngram data
     * is the annotated {@code 'chunk':positionWeight} format ranked by the real {@code ts_rank} weights.
     *
     * @param name1 name of the first entity
     * @param name2 name of the second entity
     */
    @Given("weighted documents with names {string} and {string} exist")
    public void weightedDocumentsWithNamesExist(String name1, String name2) {
        transactionTemplate.executeWithoutResult(tx -> weightedTestRepository.saveAll(List.of(
                WeightedTestEntity.builder().id("wdoc-1").name(name1).build(),
                WeightedTestEntity.builder().id("wdoc-2").name(name2).build())));
    }

    /**
     * Searches weighted entities by full-text search text, sorted by search rank (desc).
     *
     * @param searchText search text whose chunks hit prefix ngrams of one entity and infix ngrams of the other
     */
    @When("weighted documents are searched with a full-text search for {string}")
    public void weightedDocumentsAreSearchedWithAFullTextSearchFor(String searchText) {
        weightedResultPage = weightedTestRepository.search(searchText, PageRequest.of(0, 10));
    }

    /**
     * Verifies the total element count of the last weighted search result page.
     *
     * @param expected expected total elements
     */
    @Then("the weighted total elements should be {int}")
    public void theWeightedTotalElementsShouldBe(int expected) {
        assertThat(weightedResultPage.getTotalElements())
                .as("weighted total elements")
                .isEqualTo(expected);
    }

    /**
     * Verifies the first (highest-ranked) entity name of the last weighted search result page.
     *
     * @param name expected first entity name
     */
    @Then("the first weighted page content name should be {string}")
    public void theFirstWeightedPageContentNameShouldBe(String name) {
        assertThat(weightedResultPage.getContent())
                .as("weighted page content")
                .isNotEmpty();

        assertThat(weightedResultPage.getContent().getFirst().getName())
                .as("first (highest-ranked) weighted page content name")
                .isEqualTo(name);
    }

    /**
     * Verifies the total element count of the last search result page.
     *
     * @param expected expected total elements
     */
    @Then("the total elements should be {int}")
    public void theTotalElementsShouldBe(int expected) {
        assertThat(resultPage.getTotalElements())
                .as("total elements")
                .isEqualTo(expected);
    }

    /**
     * Verifies the total page count of the last search result page.
     *
     * @param expected expected total pages
     */
    @Then("the total pages should be {int}")
    public void theTotalPagesShouldBe(int expected) {
        assertThat(resultPage.getTotalPages())
                .as("total pages")
                .isEqualTo(expected);
    }

    /**
     * Verifies the entity names in the last search result page, in order.
     *
     * @param names comma-separated expected names, in order
     */
    @Then("the page content names should be {string}")
    public void thePageContentNamesShouldBe(String names) {
        assertThat(resultPage.getContent())
                .extracting(TestEntity::getName)
                .containsExactly(names.split(","));
    }

    /**
     * Corrupts the stored ngram data of all entities via a bulk JPQL update, bypassing {@code @PreUpdate} callbacks.
     * This simulates rows left stale by a change in ngram generation logic (e.g. a lemmatization fix): the checksum
     * still matches the raw text (which is untouched), so a regular save would never rebuild the ngrams.
     */
    @When("the full-text search data of all documents is corrupted by a bulk JPQL update")
    public void theFullTextSearchDataOfAllDocumentsIsCorruptedByABulkJpqlUpdate() {
        transactionTemplate.executeWithoutResult(tx ->
                entityManager.createQuery(
                                "UPDATE TestEntity d SET d.fullTextSearchData = :corrupted")
                        .setParameter("corrupted", "stale")
                        .executeUpdate());
    }

    /**
     * Invokes the batch reindex on the entity repository.
     */
    @When("the full-text search data is rebuilt")
    public void theFullTextSearchDataIsRebuilt() {
        rebuiltCount = testRepository.rebuildFullTextSearchData();
    }

    /**
     * Verifies the number of entities processed by the last batch reindex.
     *
     * @param expected expected processed entity count
     */
    @Then("the number of processed documents should be {int}")
    public void theNumberOfProcessedDocumentsShouldBe(int expected) {
        assertThat(rebuiltCount)
                .as("processed documents")
                .isEqualTo(expected);
    }

    /**
     * Verifies the first (highest-ranked) entity name of the last search result page.
     *
     * @param name expected first entity name
     */
    @Then("the first page content name should be {string}")
    public void theFirstPageContentNameShouldBe(String name) {
        assertThat(resultPage.getContent())
                .as("page content")
                .isNotEmpty();
        assertThat(resultPage.getContent().getFirst().getName())
                .as("first (highest-ranked) page content name")
                .isEqualTo(name);
    }

    /**
     * Invokes the batch reindex on a fragment wired for a non-FTS entity type (constructed directly, without the
     * repository proxy) and captures the failure.
     */
    @When("the full-text search data is rebuilt for a repository of a non-FTS entity type")
    public void theFullTextSearchDataIsRebuiltForARepositoryOfANonFtsEntityType() {
        try {
            new EnhancedJpaSearchRepositoryFragmentImpl<>(entityManager, NonFtsSearchRepository.class, jpaInference,
                    applicationContext, objectMapper).rebuildFullTextSearchData();
        } catch (RuntimeException e) {
            textWorld.setLastException(e);
        }
    }

    /**
     * Invokes andIfNotNull with a supplier yielding null.
     */
    @When("andIfNotNull is invoked with a null value")
    public void andIfNotNullIsInvokedWithANullValue() {
        invokeAndIfNotNull(() -> null);
    }

    /**
     * Invokes andIfNotNull with a supplier yielding a present value.
     */
    @When("andIfNotNull is invoked with a present value")
    public void andIfNotNullIsInvokedWithAPresentValue() {
        invokeAndIfNotNull(() -> "Alpha red document");
    }

    /**
     * Invokes andIfNotBlank with a supplier yielding a blank value.
     */
    @When("andIfNotBlank is invoked with a blank value")
    public void andIfNotBlankIsInvokedWithABlankValue() {
        invokeAndIfNotBlank(() -> " ");
    }

    /**
     * Invokes andIfNotBlank with a supplier yielding a non-blank value.
     */
    @When("andIfNotBlank is invoked with a non-blank value")
    public void andIfNotBlankIsInvokedWithANonBlankValue() {
        invokeAndIfNotBlank(() -> "text");
    }

    /**
     * Verifies that the condition lambda was not evaluated and the builder collected no value.
     */
    @Then("the condition should not be evaluated and the builder should stay empty")
    public void theConditionShouldNotBeEvaluatedAndTheBuilderShouldStayEmpty() {
        assertThat(conditionInvoked).as("condition evaluated").isFalse();
        assertThat(builder.hasValue()).as("builder value").isFalse();
    }

    /**
     * Verifies that the condition lambda was evaluated and the builder collected a value.
     */
    @Then("the condition should be evaluated and the builder should have a value")
    public void theConditionShouldBeEvaluatedAndTheBuilderShouldHaveAValue() {
        assertThat(conditionInvoked).as("condition evaluated").isTrue();
        assertThat(builder.hasValue()).as("builder value").isTrue();
    }

    /**
     * Creates a JSON-contains predicate, capturing failures for root-cause assertions.
     *
     * @param property property name to search in
     * @param value    value to search for
     */
    @When("a JSON contains predicate is created for property {string} and value {string}")
    public void aJsonContainsPredicateIsCreatedForPropertyAndValue(String property, String value) {
        try {
            jsonPredicate = testRepository.createJsonContainsPredicate(property, value);
        } catch (RuntimeException e) {
            textWorld.setLastException(e);
        }
    }

    /**
     * Verifies that the predicate references the JSON_CONTAINS function on the property with the JSON-quoted value.
     *
     * @param property expected property reference
     * @param value    expected JSON-quoted value
     */
    @Then("the predicate should reference JSON_CONTAINS on {string} with the JSON-quoted value {string}")
    public void thePredicateShouldReferenceJsonContainsOnWithTheJsonQuotedValue(String property, String value) {
        assertThat(textWorld.getLastException()).as("last exception").isNull();
        assertThat(jsonPredicate.toString())
                .contains("JSON_CONTAINS")
                .contains(property)
                .contains("\"" + value + "\"");
    }

    /**
     * Verifies that the attacker's double quote is JSON-escaped and cannot terminate the SQL string literal early.
     */
    @Then("the malicious double quote should be escaped so it cannot terminate the SQL string literal")
    public void theMaliciousDoubleQuoteShouldBeEscaped() {
        assertThat(jsonPredicate.toString())
                .contains("\\\"d;")
                // no UNESCAPED double quote directly before the payload (the escaped one is preceded by a backslash)
                .doesNotMatch(".*[^\\\\]\"d;.*");
    }

    /**
     * Verifies that the attacker's single quote is SQL-escaped (doubled) and cannot terminate the SQL string literal
     * early.
     */
    @Then("the malicious single quote should be escaped so it cannot terminate the SQL string literal")
    public void theMaliciousSingleQuoteShouldBeEscaped() {
        assertThat(jsonPredicate.toString())
                // every quote in the payload must be doubled
                .contains("x'' || (SELECT 1) || ''")
                // the raw, unescaped payload form must be gone
                .doesNotContain("x' || (SELECT 1) || '");
    }

    /**
     * Verifies that an invalid property name is rejected with IllegalArgumentException as the root cause (the
     * repository proxy wraps it into InvalidDataAccessApiUsageException).
     */
    @Then("IllegalArgumentException should be the root cause of the failure")
    public void illegalArgumentShouldBeTheRootCauseOfTheFailure() {
        assertThat(textWorld.getLastException())
                .as("captured exception")
                .isNotNull()
                .hasRootCauseInstanceOf(IllegalArgumentException.class);
    }

    /**
     * Invokes andIfNotNull on the repository with a condition lambda recording its invocation.
     *
     * @param valueSupplier supplier for the condition value
     */
    private void invokeAndIfNotNull(Supplier<String> valueSupplier) {
        builder = new BooleanBuilder();
        conditionInvoked = new AtomicBoolean(false);

        testRepository.andIfNotNull(valueSupplier, builder, value -> {
            conditionInvoked.set(true);
            return TestRepository.QDSL_PATH.getString(TestEntity.Fields.name).eq(value);
        });
    }

    /**
     * Invokes andIfNotBlank on the repository with a condition lambda recording its invocation.
     *
     * @param valueSupplier supplier for the condition value
     */
    private void invokeAndIfNotBlank(Supplier<String> valueSupplier) {
        builder = new BooleanBuilder();
        conditionInvoked = new AtomicBoolean(false);

        testRepository.andIfNotBlank(valueSupplier, builder, value -> {
            conditionInvoked.set(true);
            return TestRepository.QDSL_PATH.getString(TestEntity.Fields.name).eq(value);
        });
    }

    /**
     * Builds a test entity referencing an author by ID.
     *
     * @param id       entity ID
     * @param name     entity name
     * @param userId   owning user ID
     * @param metadata JSON-ish metadata value
     * @param authorId referenced author ID
     * @return new entity
     */
    private TestEntity createEntity(String id, String name, String userId, String metadata, String authorId) {
        var author = testAuthorRepository.getReferenceById(authorId);
        return TestEntity.builder()
                .id(id)
                .name(name)
                .userId(userId)
                .metadata(metadata)
                .author(author)
                .build();
    }

    /**
     * Enhanced search repository over a non-FTS entity ({@link TestAuthorEntity}), for pinning the fail-fast rejection
     * of {@code rebuildFullTextSearchData()}. Never registered as a bean: the fragment is instantiated directly in
     * steps, so no schema or repository scaffolding is needed.
     */
    private interface NonFtsSearchRepository
            extends EnhancedJpaSearchRepository<TestAuthorEntity, String, TestEntityNotFoundException, Void> {

        /**
         * {@inheritDoc}
         */
        @Override
        default BooleanBuilder convertToSearchBuilder(Void filter) {
            return new BooleanBuilder();
        }

        /**
         * {@inheritDoc}
         */
        @Override
        default Page<TestAuthorEntity> findByFilter(Void filter, Pageable pageable) {
            return Page.empty();
        }
    }
}
