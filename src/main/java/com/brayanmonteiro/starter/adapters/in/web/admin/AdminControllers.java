package com.brayanmonteiro.starter.adapters.in.web.admin;

import com.brayanmonteiro.starter.adapters.in.web.dto.AdminDtos;
import com.brayanmonteiro.starter.adapters.in.web.shared.SecuritySupport;
import com.brayanmonteiro.starter.application.admin.ActivityFeedUseCases;
import com.brayanmonteiro.starter.application.admin.AuditAdminUseCases;
import com.brayanmonteiro.starter.application.admin.BulkJobQueryUseCase;
import com.brayanmonteiro.starter.application.admin.DashboardUseCase;
import com.brayanmonteiro.starter.application.admin.EnqueueBulkUserDeleteUseCase;
import com.brayanmonteiro.starter.application.admin.RoleAdminUseCases;
import com.brayanmonteiro.starter.application.admin.SeedService;
import com.brayanmonteiro.starter.application.admin.UserAdminUseCases;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminControllers {
    private final DashboardUseCase dashboardUseCase;
    private final UserAdminUseCases userAdminUseCases;
    private final RoleAdminUseCases roleAdminUseCases;
    private final AuditAdminUseCases auditAdminUseCases;
    private final ActivityFeedUseCases activityFeedUseCases;
    private final EnqueueBulkUserDeleteUseCase enqueueBulkUserDeleteUseCase;
    private final BulkJobQueryUseCase bulkJobQueryUseCase;
    private final SeedService seedService;

    public AdminControllers(DashboardUseCase dashboardUseCase, UserAdminUseCases userAdminUseCases,
                            RoleAdminUseCases roleAdminUseCases, AuditAdminUseCases auditAdminUseCases,
                            ActivityFeedUseCases activityFeedUseCases,
                            EnqueueBulkUserDeleteUseCase enqueueBulkUserDeleteUseCase,
                            BulkJobQueryUseCase bulkJobQueryUseCase,
                            SeedService seedService) {
        this.dashboardUseCase = dashboardUseCase;
        this.userAdminUseCases = userAdminUseCases;
        this.roleAdminUseCases = roleAdminUseCases;
        this.auditAdminUseCases = auditAdminUseCases;
        this.activityFeedUseCases = activityFeedUseCases;
        this.enqueueBulkUserDeleteUseCase = enqueueBulkUserDeleteUseCase;
        this.bulkJobQueryUseCase = bulkJobQueryUseCase;
        this.seedService = seedService;
    }

    @GetMapping("/dashboard/stats")
    @PreAuthorize("hasAuthority('dashboard.view')")
    public Object dashboard(@RequestParam(defaultValue = "7") int days) {
        return dashboardUseCase.execute(days);
    }

    @GetMapping("/users")
    @PreAuthorize("hasAuthority('users.view')")
    public Object users(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "id") String sort,
            @RequestParam(defaultValue = "asc") String direction
    ) {
        return userAdminUseCases.list(page, size, sort, direction);
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAuthority('users.show')")
    public Object user(@PathVariable Long id) {
        return userAdminUseCases.get(id);
    }

    @PostMapping("/users")
    @PreAuthorize("hasAuthority('users.create')")
    @ResponseStatus(HttpStatus.CREATED)
    public Object createUser(@Valid @RequestBody AdminDtos.CreateUserRequest request, HttpServletRequest http) {
        return userAdminUseCases.create(request.name(), request.email(), request.password(), request.roleIds(),
                SecuritySupport.auditContext(http));
    }

    @PutMapping("/users/{id}")
    @PreAuthorize("hasAuthority('users.update')")
    public Object updateUser(@PathVariable Long id, @Valid @RequestBody AdminDtos.UpdateUserRequest request, HttpServletRequest http) {
        return userAdminUseCases.update(id, request.name(), request.email(), request.password(), request.roleIds(),
                SecuritySupport.auditContext(http));
    }

    @DeleteMapping("/users/{id}")
    @PreAuthorize("hasAuthority('users.delete')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteUser(@PathVariable Long id, HttpServletRequest http) {
        userAdminUseCases.delete(id, SecuritySupport.auditContext(http));
    }

    @PostMapping("/users/bulk-delete")
    @PreAuthorize("hasAuthority('users.delete')")
    public ResponseEntity<Map<String, Long>> bulkDeleteUsers(
            @Valid @RequestBody AdminDtos.BulkDeleteUsersRequest request,
            HttpServletRequest http
    ) {
        boolean selectAll = Boolean.TRUE.equals(request.selectAll());
        Long jobId = enqueueBulkUserDeleteUseCase.execute(
                request.userIds(),
                selectAll,
                request.excludeIds(),
                SecuritySupport.auditContext(http)
        );
        return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.of("jobId", jobId));
    }

    @GetMapping("/jobs/{id}")
    @PreAuthorize("hasAuthority('users.delete') or hasAuthority('users.view')")
    public Object job(@PathVariable Long id) {
        return bulkJobQueryUseCase.get(id);
    }

    @GetMapping("/activity-feed")
    @PreAuthorize("hasAuthority('audit.view')")
    public Object activityFeed(@RequestParam(defaultValue = "20") int limit) {
        return activityFeedUseCases.list(limit);
    }

    @PostMapping("/activity-feed/read-all")
    @PreAuthorize("hasAuthority('audit.view')")
    public Map<String, Integer> markActivityFeedRead() {
        return Map.of("updated", activityFeedUseCases.markAllRead());
    }

    @GetMapping("/roles")
    @PreAuthorize("hasAuthority('roles.view')")
    public Object roles() {
        return roleAdminUseCases.list();
    }

    @GetMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('roles.show')")
    public Object role(@PathVariable Long id) {
        return roleAdminUseCases.get(id);
    }

    @GetMapping("/permissions/catalog")
    @PreAuthorize("hasAuthority('roles.view')")
    public Object permissions() {
        return roleAdminUseCases.catalog();
    }

    @PostMapping("/roles")
    @PreAuthorize("hasAuthority('roles.create')")
    @ResponseStatus(HttpStatus.CREATED)
    public Object createRole(@Valid @RequestBody AdminDtos.CreateRoleRequest request, HttpServletRequest http) {
        return roleAdminUseCases.create(request.name(), request.permissionIds(), SecuritySupport.auditContext(http));
    }

    @PutMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('roles.update')")
    public Object updateRole(@PathVariable Long id, @Valid @RequestBody AdminDtos.UpdateRoleRequest request, HttpServletRequest http) {
        return roleAdminUseCases.update(id, request.name(), request.permissionIds(), SecuritySupport.auditContext(http));
    }

    @DeleteMapping("/roles/{id}")
    @PreAuthorize("hasAuthority('roles.delete')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRole(@PathVariable Long id, HttpServletRequest http) {
        roleAdminUseCases.delete(id, SecuritySupport.auditContext(http));
    }

    @GetMapping("/audits")
    @PreAuthorize("hasAuthority('audit.view')")
    public Object audits(@RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        return auditAdminUseCases.list(page, size);
    }

    @GetMapping("/audits/{id}")
    @PreAuthorize("hasAuthority('audit.view')")
    public Object audit(@PathVariable Long id) {
        return auditAdminUseCases.get(id);
    }

    /**
     * Re-seed de usuários demo sem rebuild (estilo {@code artisan db:seed}).
     * Body opcional: {@code {"target": 3000}} — total desejado de usuários.
     */
    @PostMapping("/seed/demo-users")
    @PreAuthorize("hasAuthority('users.create')")
    public Map<String, Object> seedDemoUsers(@RequestBody(required = false) AdminDtos.SeedDemoUsersRequest request) {
        int target = request != null && request.target() != null
                ? request.target()
                : seedService.defaultDemoUserTarget();
        var result = seedService.seedDemoUsers(target);
        return Map.of(
                "created", result.created(),
                "totalUsers", result.totalUsers(),
                "target", result.target()
        );
    }
}
