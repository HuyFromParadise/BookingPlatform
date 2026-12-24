package com.platform.location.security;

import com.platform.common.enums.RoleName;
import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.location.repository.ManagerLocationRepository;
import com.platform.user.entity.User;
import com.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
public class ManagerLocationGuard {
    private final UserRepository userRepository;
    private final ManagerLocationRepository managerLocationRepository;

    public void assertCanManageLocation(Authentication authentication, UUID locationId) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Authentication required");
        }

        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "User not found"));

        boolean isAdmin = user.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.ADMIN);
        if (isAdmin) {
            return;
        }

        boolean isManager = user.getRoles().stream()
                .anyMatch(role -> role.getName() == RoleName.MANAGER);
        if (!isManager) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Manager or admin role required");
        }

        boolean isAssigned = managerLocationRepository.existsByIdUserIdAndIdLocationId(user.getId(), locationId);
        if (!isAssigned) {
            throw new BusinessException(
                    ErrorCode.FORBIDDEN,
                    "Manager is not assigned to location " + locationId
            );
        }
    }
}
