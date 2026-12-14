package guru.nicks.commons.cucumber.domain;

import guru.nicks.commons.jpa.JpaInference;
import guru.nicks.commons.jpa.domain.FullTextSearchAwareEntity;
import guru.nicks.commons.utils.text.NgramUtilsConfig;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.annotation.Nonnull;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import lombok.experimental.FieldNameConstants;
import lombok.experimental.SuperBuilder;

import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

@NoArgsConstructor
@Getter
@Setter
@ToString(callSuper = true)
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
// for entity graphs
@FieldNameConstants
@SuperBuilder
public class TestEntity extends FullTextSearchAwareEntity<String> {

    @Getter(onMethod_ = @Override)
    @EqualsAndHashCode.Include
    private String id;

    private String name;
    private String field1;
    private String field2;
    private String field3;

    @Getter(value = AccessLevel.PROTECTED, onMethod_ = @Override)
    @JsonIgnore
    @ToString.Exclude
    @Transient
    private final Collection<Supplier<String>> fullTextSearchDataSuppliers = List.of(
            this::getField1, this::getField2, this::getField3);

    @ToString.Exclude
    private String fullTextSearchData;

    @Override
    public int getMaxFullTextSearchDataLength() {
        return JpaInference.DEFAULT_SQL_DIALECT.getMaxFullTextSearchDataLength();
    }

    @Nonnull
    @Override
    public NgramUtilsConfig getNgramUtilsConfig() {
        return NgramUtilsConfig.DEFAULT;
    }

}
