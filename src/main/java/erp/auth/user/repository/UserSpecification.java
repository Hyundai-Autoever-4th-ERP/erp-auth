package erp.auth.user.repository;

import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;
import erp.auth.user.domain.User;
import erp.auth.user.domain.UserStatus;
import org.springframework.data.jpa.domain.Specification;

public class UserSpecification {
    public static Specification<User> searchLike(String search) {
        return (root, query, cb) -> {
            if (search == null || search.isBlank()) {
                return cb.conjunction();
            }

            String pattern = "%" + search + "%";
            return cb.or(
                    cb.like(root.get("name"), pattern),
                    cb.like(root.get("employeeNumber"), pattern)
            );

        };
    }

    public static Specification<User> roleEq(Role role) {
        return (root, query, cb) ->
                role == null ? cb.conjunction() : cb.equal(root.get("role"), role);
    }

    public static Specification<User> tenancyTypeEq(TenancyType tenancyType) {
        return (root, query, cb) ->
                tenancyType == null ? cb.conjunction() : cb.equal(root.get("tenancyType"), tenancyType);
    }

    public static Specification<User> userStatusEq(UserStatus userStatus) {
        return (root, query, cb) ->
                userStatus == null ? cb.conjunction() :
                        cb.equal(root.get("userStatus"), userStatus);
    }
}
