package erp.auth.user.dto;

import erp.auth.user.domain.UserStatus;
import jakarta.validation.constraints.NotNull;

public record UserStatusUpdateRequest(@NotNull UserStatus userStatus) {
}
