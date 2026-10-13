package sadnex.is.repository;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import org.springframework.data.jpa.domain.Specification;
import sadnex.is.dto.LabWorkFilter;
import sadnex.is.dto.PersonFilter;
import sadnex.is.entity.Discipline;
import sadnex.is.entity.LabWork;
import sadnex.is.entity.Location;
import sadnex.is.entity.Person;

import java.util.ArrayList;
import java.util.List;

public final class Specifications {
    private Specifications() {
    }

    public static Specification<LabWork> labWorks(LabWorkFilter filter) {
        return (root, query, cb) -> new Matcher(root, cb)
                .equal("name", filter.name())
                .equal("description", filter.description())
                .equal("difficulty", filter.difficulty())
                .equalInLinked("discipline", "name", filter.disciplineName())
                .equalInLinked("author", "name", filter.authorName())
                .toPredicate();
    }

    public static Specification<Person> persons(PersonFilter filter) {
        return (root, query, cb) -> new Matcher(root, cb)
                .equal("name", filter.name())
                .equal("eyeColor", filter.eyeColor())
                .equal("hairColor", filter.hairColor())
                .equalInLinked("location", "name", filter.locationName())
                .equal("passportID", filter.passportID())
                .toPredicate();
    }

    public static Specification<Discipline> disciplinesNamed(String name) {
        return (root, query, cb) -> new Matcher(root, cb).equal("name", name).toPredicate();
    }

    public static Specification<Location> locationsNamed(String name) {
        return (root, query, cb) -> new Matcher(root, cb).equal("name", name).toPredicate();
    }

    private static final class Matcher {
        private final Root<?> root;
        private final CriteriaBuilder cb;
        private final List<Predicate> predicates = new ArrayList<>();

        private Matcher(Root<?> root, CriteriaBuilder cb) {
            this.root = root;
            this.cb = cb;
        }

        Matcher equal(String attribute, Object value) {
            return add(root.get(attribute), value);
        }

        Matcher equalInLinked(String association, String attribute, Object value) {
            if (isSpecified(value)) {
                add(root.join(association).get(attribute), value);
            }
            return this;
        }

        Predicate toPredicate() {
            return cb.and(predicates.toArray(Predicate[]::new));
        }

        private Matcher add(Expression<?> expression, Object value) {
            if (isSpecified(value)) {
                predicates.add(cb.equal(expression, value));
            }
            return this;
        }

        private static boolean isSpecified(Object value) {
            return value != null && !(value instanceof String string && string.isEmpty());
        }
    }
}
