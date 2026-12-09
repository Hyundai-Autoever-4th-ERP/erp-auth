package erp.auth.user.dto;

import erp.auth.user.domain.Role;
import erp.auth.user.domain.TenancyType;

public record UserUpdateRequest(
        String name,
        String position,
        TenancyType tenancyType,
        String tenancyCode,
        Role role
) {}