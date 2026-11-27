package com.brayanmonteiro.starter.adapters.in.web.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Set;

public final class AdminDtos {
    private AdminDtos() {}

    public record CreateUserRequest(
            @NotBlank String name,
            @Email @NotBlank String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            Set<Long> roleIds
    ) {}

    public record UpdateUserRequest(
            @NotBlank String name,
            @Email @NotBlank String email,
            @Size(min = 8, max = 72) String password,
            Set<Long> roleIds
    ) {}

    public record CreateRoleRequest(@NotBlank String name, Set<Long> permissionIds) {}
    public record UpdateRoleRequest(@NotBlank String name, @NotNull Set<Long> permissionIds) {}

    /**
     * Exclusão em massa: lista explícita {@code userIds} (página) ou
     * {@code selectAll=true} com {@code excludeIds} opcional (universo menos exclusões).
     */
    public record BulkDeleteUsersRequest(
            List<Long> userIds,
            Boolean selectAll,
            List<Long> excludeIds
    ) {}

    /** Alvo total de usuários (admin + demos). Omitir = {@code app.seed.demo-users}. */
    public record SeedDemoUsersRequest(@Min(1) @Max(50_000) Integer target) {}
}
