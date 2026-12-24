package com.platform.resource.repository;

import com.platform.common.enums.ResourceStatus;
import com.platform.resource.dto.ResourceSearchCriteria;
import com.platform.resource.entity.Resource;
import com.platform.resource.entity.ResourceFacility;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class ResourceSpecifications {

    private ResourceSpecifications() {}

    public static Specification<Resource> fromCriteria(ResourceSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (criteria.locationId() != null) {
                predicates.add(cb.equal(root.get("location").get("id"), criteria.locationId()));
            }
            if (criteria.categoryId() != null) {
                predicates.add(cb.equal(root.get("category").get("id"), criteria.categoryId()));
            }
            if (criteria.minCapacity() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("capacity"), criteria.minCapacity()));
            }
            if (criteria.minPrice() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("pricePerHour"), criteria.minPrice()));
            }
            if (criteria.maxPrice() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("pricePerHour"), criteria.maxPrice()));
            }
            if (criteria.status() != null) {
                predicates.add(cb.equal(root.get("status"), criteria.status()));
            }
            if (criteria.facilityIds() != null && !criteria.facilityIds().isEmpty()) {
                query.distinct(true);
                Subquery<Long> sub = query.subquery(Long.class);
                var subRoot = sub.from(ResourceFacility.class);
                sub.select(subRoot.get("id").get("resourceId"))
                        .where(
                                cb.equal(subRoot.get("id").get("resourceId"), root.get("id")),
                                subRoot.get("id").get("facilityId").in(criteria.facilityIds())
                        )
                        .groupBy(subRoot.get("id").get("resourceId"))
                        .having(cb.equal(cb.countDistinct(subRoot.get("id").get("facilityId")), (long) criteria.facilityIds().size()));
                predicates.add(cb.exists(sub));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    public static Specification<Resource> activeOnly() {
        return (root, query, cb) -> cb.equal(root.get("status"), ResourceStatus.ACTIVE);
    }
}
