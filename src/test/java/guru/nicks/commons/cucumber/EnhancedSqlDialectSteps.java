package guru.nicks.commons.cucumber;

import guru.nicks.commons.cucumber.world.TextWorld;
import guru.nicks.commons.jpa.domain.EnhancedSqlDialect;

import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import lombok.RequiredArgsConstructor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

/**
 * Step definitions for testing the validated SQL wrapper methods of {@link EnhancedSqlDialect}. All step patterns are
 * prefixed with 'SQL' or mention sequence/column/time zone to avoid duplicates with other steps.
 */
@RequiredArgsConstructor
public class EnhancedSqlDialectSteps {

    // DI
    private final TextWorld textWorld;

    private EnhancedSqlDialect dialect;
    private String producedSql;

    @Given("the PostgreSQL SQL dialect")
    public void givenPostgresDialect() {
        dialect = EnhancedSqlDialect.POSTGRES;
    }

    @When("the next sequence value SQL is created for sequence {string}")
    public void whenNextSequenceValueSqlIsCreated(String sequenceName) {
        var throwable = catchThrowable(() ->
                producedSql = dialect.createNextSequenceValueSql(toNullable(sequenceName)));
        textWorld.setLastException(throwable);
    }

    @When("the timestamp-to-date SQL is created for column {string} and time zone {string}")
    public void whenTimestampToDateSqlIsCreated(String column, String timeZone) {
        var throwable = catchThrowable(() ->
                producedSql = dialect.createTimestampToDateSql(toNullable(column), toNullable(timeZone)));
        textWorld.setLastException(throwable);
    }

    @When("the timestamp-to-date-as-date-range SQL is created for column {string} and time zone {string}")
    public void whenTimestampAsDateRangeSqlIsCreated(String column, String timeZone) {
        var throwable = catchThrowable(() ->
                producedSql = dialect.createTimestampAsDateRangeSql(toNullable(column), toNullable(timeZone)));
        textWorld.setLastException(throwable);
    }

    @When("the timestamp-to-date beginning-of-week SQL is created for column {string} and time zone {string}")
    public void whenTimestampToDateBeginningOfWeekSqlIsCreated(String column, String timeZone) {
        var throwable = catchThrowable(() ->
                producedSql = dialect.createTimestampToDateBeginningOfWeekSql(toNullable(column), toNullable(timeZone)));
        textWorld.setLastException(throwable);
    }

    @Then("the produced SQL should be {string}")
    public void thenProducedSqlShouldBe(String expectedSql) {
        assertThat(textWorld.getLastException())
                .as("lastException")
                .isNull();
        assertThat(producedSql)
                .as("producedSql")
                .isEqualTo(expectedSql);
    }

    private String toNullable(String value) {
        return "null".equals(value)
                ? null
                : value;
    }

}
