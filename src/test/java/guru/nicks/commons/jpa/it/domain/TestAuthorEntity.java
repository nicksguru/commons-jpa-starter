package guru.nicks.commons.jpa.it.domain;

import guru.nicks.commons.jpa.domain.AuditableEntity;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.FieldNameConstants;
import lombok.experimental.SuperBuilder;

/**
 * Plain test entity NOT extending any Enhanced interface: used to verify that stock repositories keep working in a
 * context where {@code EnhancedJpaRepositoryFactoryBean} is installed, and as the target of a lazy association from
 * {@link TestEntity}.
 */
@Entity
@Table(name = "test_author")
//
@NoArgsConstructor
@Getter
@Setter
@EqualsAndHashCode(onlyExplicitlyIncluded = true, callSuper = false)
@FieldNameConstants
@SuperBuilder
public class TestAuthorEntity extends AuditableEntity<String> {

    @Id
    @Getter(onMethod_ = @Override)
    @EqualsAndHashCode.Include
    private String id;

    private String name;

}
