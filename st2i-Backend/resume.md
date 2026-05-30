# ST2I Backend - Full Project Context

Generated from local project inspection on 2026-05-25.

This repository is a Java/Spring microservices backend for an ST2I internal management platform. It contains service discovery, an API gateway, users/roles/RBAC management, departments, projects/teams, leave management, and traceability.

Security note: configuration files contain local development credentials and third-party secrets. This resume intentionally describes those settings without copying secret values. Before sharing the repository publicly, move secrets to environment variables or a secret manager and rotate exposed values.

## 1. Repository Structure

Root Maven aggregator:

- `pom.xml`: packaging `pom`, group `com.st2i`, artifact `st2i-backend`.

Modules:

- `eurekaserver`: Eureka service registry.
- `gatewayserver`: Spring Cloud Gateway API entry point.
- `users-roles-microservice`: Keycloak users, role metadata, professions, modules, permissions, RBAC.
- `Department-microservice`: department CRUD, department users, operational/support departments.
- `projects-microservice`: projects, teams, team members, project roles, role categories.
- `LeaveRequest-microservice`: leave types, employee leave balances, initial leave request logic.
- `traceability-microservice`: trace log persistence and search.

Extra project files:

- `logs_archive.csv`: archived/exported trace or log data.
- Maven wrappers exist inside services.
- `.idea` IntelliJ metadata exists and is currently modified/untracked in git.

## 2. Main Technologies

- Java 21.
- Spring Boot:
  - 3.3.2 in users/roles, department, projects.
  - 3.4.4 in traceability.
  - 4.0.x in gateway, Eureka, leave request.
- Spring Cloud:
  - Netflix Eureka Server and Client.
  - Spring Cloud Gateway WebFlux.
  - OpenFeign for service-to-service calls.
  - Optional Config Server import exists, but config is disabled locally.
- Spring Security OAuth2 Resource Server with JWT.
- Keycloak:
  - Realm: `pfe-realm`.
  - Users/roles service uses Keycloak Admin Client.
- PostgreSQL per service.
- Spring Data JPA and JPA Specifications.
- Hibernate.
- Lombok.
- Jakarta Bean Validation.
- MapStruct in `projects-microservice`.
- Manual mapper classes in the other services.
- WebClient for Supabase avatar upload.
- Custom shared libraries:
  - `com.st2i:st2i-shared-rbac:1.0.0`.
  - `com.st2i:st2i-shared-tracing:1.0.0`.

## 3. Local Runtime Configuration

Ports and service names:

| Module | Service name | Port | Database |
|---|---:|---:|---|
| `eurekaserver` | `eurekaserver` | `8761` | none |
| `gatewayserver` | `gatewayserver` | `8888` | none |
| `users-roles-microservice` | `users-roles-service` | `8082` | `users_roles_db` |
| `Department-microservice` | `department-microservice` | `8083` | `department_db` |
| `projects-microservice` | `projects-microservice` | `8084` | `projects_db` |
| `traceability-microservice` | `traceability-microservice` | `8085` | `traceability_db` |
| `LeaveRequest-microservice` | `LeaveRequest-microservice` | `8086` | `leave_request_db` |

Shared config patterns:

- PostgreSQL URL points to `localhost:5432`.
- Hibernate `ddl-auto: update`.
- SQL logging enabled in most services.
- Eureka URL: `http://localhost:8761/eureka/`.
- Keycloak issuer: `http://localhost:8080/realms/pfe-realm`.
- Gateway CORS allows `http://localhost:4200`.

## 4. Architecture Overview

The backend follows a microservices architecture:

- Each domain service owns its own database.
- Cross-service relationships are stored as logical IDs, not cross-database foreign keys.
- Eureka handles service discovery.
- Gateway forwards public API routes to services through Eureka load-balanced URIs.
- Feign clients perform service-to-service calls.
- Feign interceptors forward the incoming `Authorization: Bearer ...` token.
- Keycloak is the identity provider and JWT issuer.
- RBAC is based on modules plus actions.
- Traceability is centralized through a traceability microservice.

Logical cross-service references:

- `users-roles-microservice.UserMapperEntity.departmentId` references department service.
- `users-roles-microservice.Profession.idDepartment` references department service.
- `projects-microservice.ProjectDepartment.departmentId` references department service.
- `projects-microservice.TeamMember.userId` references Keycloak/user identity.
- `LeaveRequest-microservice.EmployeeLeaveBalance.idEmployee` references users/roles local user mapper ID.

## 5. Gateway Server

Module: `gatewayserver`

Main files:

- `GatewayserverApplication.java`.
- `SecurityConfig.java`.
- `RouteConfig.java`.

Dependencies:

- Spring Cloud Gateway WebFlux.
- Eureka Client.
- OAuth2 Resource Server.
- Actuator.
- `st2i-shared-tracing`.

Security:

- Uses `@EnableWebFluxSecurity`.
- CSRF disabled.
- CORS allows `http://localhost:4200`.
- All exchanges require authentication.
- JWT resource server enabled.

Routes:

- `users-roles-service`:
  - `/api/users/**`
  - `/api/roles/**`
  - `/api/permissions/**`
  - `/api/modules/**`
  - `/api/role-permissions/**`
  - `/api/rbac/**`
  - `/api/professions/**`
- `department-microservice`:
  - `/api/departments/**`
  - `/api/department-users/**`
- `traceability-microservice`:
  - `/api/traces/**`
- `projects-microservice`:
  - `/api/projects/**`
  - `/api/project-roles/**`
  - `/api/role-categories/**`
  - `/api/teams/**`
- `LeaveRequest-microservice`:
  - `/api/leave-types/**`
  - `/api/leave-requests/**`
  - `/api/leave-balances/**`
- Internal block:
  - `/internal/**` returns status 403.

Tracing config:

- Gateway declares:
  - `tracing.service-name=api-gateway`.
  - `tracing.service-url=http://localhost:8085/api/traces`.
  - `tracing.url-patterns=/**`.
- Actual tracing logic appears to come from `st2i-shared-tracing`.

## 6. Eureka Server

Module: `eurekaserver`

Main file:

- `EurekaserverApplication.java`.

Behavior:

- Annotated with `@EnableEurekaServer`.
- Runs on port `8761`.
- Does not register itself.
- Does not fetch registry.

## 7. Users/Roles Microservice

Module: `users-roles-microservice`

Main app:

- `UsersRolesMicroserviceApplication.java`.
- `@EnableFeignClients`.

Responsibilities:

- Manage Keycloak users.
- Mirror Keycloak users into local `user_mapper`.
- Manage Keycloak realm roles and local role metadata.
- Manage professions linked logically to departments.
- Manage modules, permissions, and role-permission assignments.
- Expose current-user permissions and permission checks.
- Upload avatars to Supabase Storage.

### 7.1 Entities

`UserMapperEntity`

- Table: `user_mapper`.
- Unique: `keycloak_id`, `username`, `email`, `cin`.
- Fields:
  - `id`.
  - `keycloakId`.
  - `username`.
  - `firstName`.
  - `lastName`.
  - `email`.
  - `emailVerified`.
  - `isActive`.
  - `cin`.
  - `phone`.
  - `photoUrl`.
  - `sex`.
  - `hireDate`.
  - `profession`: legacy text field.
  - `professionEntity`: many-to-one to `Profession`.
  - `roleMetadata`: many-to-one to `RoleMetadata`.
  - `departmentId`: logical reference to department service.
  - `createdAt`, `updatedAt`.

`RoleMetadata`

- Table: `role_metadata`.
- Unique: `keycloak_role_id`, `name`.
- Fields:
  - `id`.
  - `keycloakRoleId`.
  - `name`.
  - `level`: role hierarchy level from 0 to 100.
  - `description`.
  - `isSystemRole`.
  - `createdAt`, `updatedAt`.
  - `rolePermissions`: one-to-many.
  - `users`: one-to-many, no cascade.

`Profession`

- Table: `profession`.
- Unique: `code`.
- Fields:
  - `idProfession`.
  - `name`.
  - `code`.
  - `idDepartment`: logical department ID.
  - `uniqueByDepartment`: only one special profession per department.
  - `active`.
  - `createdAt`, `updatedAt`.

`Module`

- Table: `modules`.
- Fields:
  - `id`.
  - `name`: unique.
  - `permissions`: one-to-many, cascade and orphan removal.

`Permission`

- Table: `permissions`.
- Unique: `(action, module_id)`.
- Fields:
  - `id`.
  - `action`: `CREATE`, `READ`, `UPDATE`, `DELETE`.
  - `module`: many-to-one.
  - `rolePermissions`: one-to-many.

`RolePermission`

- Table: `role_permissions`.
- Unique: `(role_metadata_id, permission_id)`.
- Fields:
  - `id`.
  - `roleMetadata`.
  - `permission`.

`PermissionAction`

- Enum values: `CREATE`, `READ`, `UPDATE`, `DELETE`.

### 7.2 Repositories

- `UserMapperRepository`:
  - user lookup by Keycloak ID, username, email, CIN.
  - existence checks.
  - lookup by role metadata and department.
  - batch lookup by Keycloak IDs.
  - legacy distinct professions query.
- `RoleMetadataRepository`:
  - lookup by Keycloak role ID and name.
  - system role checks.
  - `findByLevelLessThan`.
  - `countSystemRoles`.
- `ProfessionRepository`:
  - lookup and duplicate checks by code.
  - active professions by department.
  - selectable professions exclude `uniqueByDepartment=true`.
  - unique special profession validation per department.
- `ModuleRepository`:
  - lookup/exists by name.
- `PermissionRepository`:
  - lookup by module/action.
- `RolePermissionRepository`:
  - lookup by role, permission, and both.
  - delete by role metadata ID.

### 7.3 DTOs

User DTOs:

- `UserCreateDTO`: username, firstName, lastName, email, isActive, CIN, phone, photoUrl, sex, hireDate, professionId, roleMetadataId, departmentId.
- `UserAdminUpdateDTO`: admin editable user fields plus role/department/profession.
- `UserProfileUpdateDTO`: self profile fields.
- `UserPasswordChangeDTO`: currentPassword, newPassword, confirmPassword.
- `UserSearchCriteria`: username, firstName, lastName, CIN, sex, professionId, roleMetadataId, active, emailVerified, departmentId, departmentIds, hire date range.
- `UserPrioritizedSearchRequest`: criteria plus priority Keycloak user IDs.
- `UserMapperResponseDTO`: local mapper ID, Keycloak ID, identity fields, profession fields, active flag, CIN, role info, department info.
- `UserResponseDTO`: older response DTO with Keycloak UUID and role/department info.

Role/RBAC DTOs:

- `RoleRequestDTO`: name, level, description.
- `RoleResponseDTO`: ID, Keycloak role ID, name, level, description, system role flag, timestamps.
- `RoleSearchCriteria`: name, system role flag.
- `CurrentUserPermissionsDTO`: role metadata, role name/level, system flag, permissions map.

Module/permission DTOs:

- `ModuleRequestDTO`, `ModuleResponseDTO`.
- `PermissionRequestDTO`, `PermissionResponseDTO`.
- `RolePermissionRequestDTO`, `RolePermissionResponseDTO`.

Profession DTOs:

- `ProfessionCreateDTO`, `ProfessionUpdateDTO`, `ProfessionSearchCriteria`, `ProfessionResponseDTO`.

Department DTO:

- `DepartmentResponseDTO` is used as a Feign response/enrichment type.

### 7.4 Services

`UserServiceImpl`

- Uses Keycloak Admin Client.
- Creates Keycloak user, assigns realm role, sends verify email, syncs local `user_mapper`.
- Updates user as admin with role-level restrictions.
- Updates own profile only if path ID matches JWT subject.
- Deletes user from Keycloak and local mapper.
- Assigns role by removing existing business realm roles and adding the new one.
- Sends reset/forgot password emails.
- Uploads avatar public URL into mapper and Keycloak attributes.
- Searches local mapper with department enrichment through Feign.
- Syncs `emailVerified` from Keycloak when local value is false.
- Role rules:
  - `SUPER_ADMIN` cannot be assigned to users.
  - target role level must be lower than current user's role level.
  - `ADMIN` and `SUPER_ADMIN` do not require department.
  - other roles require department.
- Profession rules:
  - profession is required.
  - profession must be active.
  - profession department must match selected department when department is required.

`RoleServiceImpl`

- Creates Keycloak realm role, then local `RoleMetadata`.
- Updates Keycloak role name and local metadata.
- Deletes Keycloak role and local metadata.
- Protects `SUPER_ADMIN` and `ADMIN`.
- Protects system roles.
- Prevents deleting own role, equal/higher roles, or roles assigned to users.
- Manageable roles are roles with `level < currentUser.level`.

`ProfessionServiceImpl`

- Validates department through department Feign client.
- Normalizes profession code to uppercase and underscores.
- Enforces unique special profession per department.
- Enriches responses with department name/code/type.

`ModuleServiceImpl`

- Creates module.
- Automatically creates standard CRUD permissions for that module.
- Updates, deletes, and lists modules.

`PermissionServiceImpl`

- Creates/updates/deletes permissions.
- Prevents duplicate action for same module.

`RolePermissionServiceImpl`

- Syncs selected permissions for a role.
- Cannot modify system role permissions.
- Cannot modify own role.
- Cannot modify equal/higher role.
- Auto-adds `READ` permission if `CREATE`, `UPDATE`, or `DELETE` is assigned for a module.

`RbacServiceImpl`

- Returns current user permissions grouped by module.
- `SUPER_ADMIN` gets all permissions.

`RbacAuthorizationServiceImpl`

- Checks whether current role has module/action.
- `SUPER_ADMIN` bypasses.
- Throws `ForbiddenException` on deny.

`SupabaseStorageService`

- Uploads multipart avatar file to Supabase Storage with WebClient.
- Returns public URL.

### 7.5 Controllers

`UserController` at `/api/users`

- `POST /`: create user.
- `PUT /{id}/admin`: admin update.
- `PUT /{id}/profile`: self profile update.
- `POST /{id}/change-password`.
- `POST /{id}/reset-password`.
- `POST /forgot-password`.
- `DELETE /{id}`.
- `POST /{id}/assign-role`.
- `GET /{id}`.
- `GET /`: paginated users.
- `POST /search`.
- `POST /search/prioritized`.
- Feign/open endpoints:
  - `GET /mapper/keycloak/{keycloakId}`.
  - `GET /mapper/{id}`.
  - `GET /mapper/by-department/{departmentId}`.
  - `POST /batch`.
- `POST /{id}/upload-avatar`.
- `GET /professions`: legacy distinct active professions.

`RoleController` at `/api/roles`

- Create, update, delete, list, search, manageable roles, get by name.

`ProfessionController` at `/api/professions`

- Create, get, search, update, activate, deactivate.
- Active professions by department.
- Selectable professions by department.

`ModuleController` at `/api/modules`

- Create, update, delete, list, get by name.

`PermissionController` at `/api/permissions`

- Create, update, delete, list, get by module.

`RolePermissionController` at `/api/role-permissions`

- Assign/sync permissions, get by role, delete by role, remove one permission.

`RbacController` at `/api/rbac`

- `GET /me`.
- `GET /check`.

### 7.6 Feign and Security

Feign:

- `DepartmentClient` targets `department-microservice`:
  - `GET /api/departments/{id}`.
  - `POST /api/departments/batch`.
- `FeignClientInterceptor` forwards the bearer token.

Security:

- MVC security filter chain.
- CSRF disabled.
- All requests authenticated.
- JWT resource server.
- Local RBAC annotation:
  - `security.rbac.RequirePermission`.
  - Aspect calls `RbacAuthorizationService`.

Keycloak:

- Admin client configured for `pfe-realm`.
- Client credentials flow.
- Secret exists in code/config and should be externalized.

## 8. Department Microservice

Module: `Department-microservice`

Responsibilities:

- CRUD departments.
- Search departments.
- Activate/deactivate departments.
- List active/operational departments.
- Enrich department details with users and department chef data from users/roles.
- Block deactivation if department is assigned to active/preparation projects.

### 8.1 Entity

`Department`

- Table: `departments`.
- Fields:
  - `id`.
  - `name`.
  - `code`: unique.
  - `description`.
  - `location`.
  - `phoneNumber`.
  - `email`.
  - `chefKeycloakId`.
  - `type`: `OPERATIONAL` or `SUPPORT`.
  - `active`.
  - `createdAt`, `updatedAt`.

### 8.2 DTOs

- `CreateDepartmentRequestDTO`: name, code, description, location, phone, email, type, chefKeycloakId.
- `UpdateDepartmentDTO`: partial update fields.
- `DepartmentResponseDTO`: full department fields, chef user, users list.
- `DepartmentSearchCriteria`: name, code, localisation, active, type, chefKeycloakId.
- `DepartmentUserResponseDTO`: departmentId and keycloakUserId.
- `dto.feign.UserMapperResponseDTO`: user details returned from users/roles.

### 8.3 Repository and Specification

`DepartmentRepository`

- `findByCode`.
- `existsByCode`.
- `findByActiveTrue`.
- `findByType`.
- `findByTypeAndActiveTrue`.

`DepartmentSpecification`

- Filters by name, code, location, active, type, chefKeycloakId.

### 8.4 Service

`DepartmentServiceImpl`

- Create:
  - prevents duplicate code.
- Get by ID/code:
  - fetches users by department.
  - fetches chef user by Keycloak ID.
- Get all:
  - lightweight, no Feign enrichment to avoid N+1.
- Search:
  - paginated, sorted by name.
- Activate/deactivate:
  - prevents duplicate state transitions.
  - deactivation checks projects service.
- Operational endpoints:
  - all operational.
  - active operational.
- Batch:
  - departments by IDs.
  - departments by user Keycloak IDs.

### 8.5 Controllers

`DepartmentController` at `/api/departments`

- `POST /`.
- `GET /{id}`.
- `GET /code/{code}`.
- `GET /`.
- `POST /search`.
- `PUT /{id}`.
- `PATCH /{id}/activate`.
- `PATCH /{id}/deactivate`.
- `GET /active`.
- `GET /operational`.
- `GET /operational/active`.
- `POST /batch`.
- `POST /department-users/batch`.

### 8.6 Feign and Security

Feign:

- `UserMapperClient` targets `users-roles-service`:
  - users by department.
  - users by Keycloak IDs.
- `ProjectClient` targets `projects-microservice`:
  - checks department deactivation block.
- Feign interceptor forwards Authorization bearer token.

Security:

- All requests authenticated.
- JWT resource server.
- Uses shared `@RequirePermission`.

Potential route mismatch:

- Projects client calls `/api/departments/users/batch`.
- Department controller exposes `/api/departments/department-users/batch`.
- Verify this before relying on that Feign call.

## 9. Projects Microservice

Module: `projects-microservice`

Responsibilities:

- Project CRUD/search.
- Team CRUD/search.
- Team members and hierarchy.
- Project roles and role categories.
- Project-to-team assignment.
- Project-to-department assignment.
- Department deactivation blocking check.

### 9.1 Entities

`BaseEntity`

- `createdAt`.
- `updatedAt`.

`Project`

- Table: `projects`.
- Fields:
  - id, name, description.
  - status: `DRAFT`, `READY`, `RUNNING`, `ON_HOLD`, `ENDED`, `CANCELLED`.
  - startDate, endDate, budget, clientName.
  - active.
  - team: one-to-one.
  - departments: one-to-many `ProjectDepartment`.
- Defaults:
  - status `DRAFT`.
  - active true.

`ProjectDepartment`

- Table: `project_departments`.
- Fields:
  - id.
  - departmentId.
  - assignedBy.
  - assignedAt.
  - project.

`Team`

- Table: `teams`.
- Fields:
  - id, name, description.
  - status: `FREE` or `ASSIGNED`.
  - active.
  - project.
  - members.

`TeamMember`

- Table: `team_members`.
- Fields:
  - id.
  - userId.
  - supervisor: self relation.
  - projectRole.
  - team.

`RoleCategory`

- Table: `role_categories`.
- Fields:
  - id, name, description, color, active.

`ProjectRole`

- Table: `project_roles`.
- Fields:
  - id, name, description.
  - active.
  - uniqueRole.
  - hierarchyLevel.
  - roleCategory.
- Lower hierarchy level means higher authority.

### 9.2 DTOs

Projects:

- `ProjectCreateDTO`: name, description, dates, budget, clientName.
- `ProjectUpdateDTO`: same plus status.
- `ProjectStatusUpdateDTO`: status.
- `ProjectSearchCriteriaDTO`: keyword, status, date range, client name, team ID.
- `ProjectResponseDTO`: full project fields, team info, department IDs, timestamps.

Teams:

- `TeamCreateDTO`, `TeamUpdateDTO`.
- `TeamSearchCriteriaDTO`: keyword, status, projectId.
- `TeamResponseDTO`: team fields, project info, members.
- `TeamMemberCreateDTO`: userId, supervisorId, projectRoleId.
- `TeamMemberUpdateDTO`: supervisorId, projectRoleId.
- `TeamHierarchyUpdateDTO`: memberId, supervisorId.
- `TeamMemberResponseDTO`: user/supervisor/role/category details.

Roles:

- `RoleCategoryCreateDTO`, `RoleCategoryUpdateDTO`, `RoleCategorySearchCriteriaDTO`, `RoleCategoryResponseDTO`.
- `ProjectRoleCreateDTO`, `ProjectRoleUpdateDTO`, `ProjectRoleSearchCriteriaDTO`, `ProjectRoleResponseDTO`.

External:

- `UserDTO`.
- `DepartmentDTO`.
- `DepartmentUserResponseDTO`.

### 9.3 Repositories

- `ProjectRepository`: project JPA/specification, fetch active project with team and departments.
- `ProjectDepartmentRepository`: assignment checks and blocking project query.
- `TeamRepository`: active team lookup, duplicate active name checks.
- `TeamMemberRepository`: membership, role usage, role-in-active-project usage.
- `ProjectRoleRepository`: active role name/category checks.
- `RoleCategoryRepository`: category JPA/specification.

### 9.4 Mappers

MapStruct mappers:

- `ProjectMapper`.
- `TeamMapper`.
- `TeamMemberMapper`.
- `ProjectRoleMapper`.
- `RoleCategoryMapper`.

### 9.5 Services

`ProjectServiceImpl`

- Create:
  - active project with status `DRAFT`.
- Update:
  - final projects cannot be updated.
  - running/on-hold projects allow only limited non-critical updates.
  - status transitions validated.
- Delete:
  - soft delete.
  - cannot delete running or on-hold project.
- Assign team:
  - only in `DRAFT` or `READY`.
  - team cannot already belong to another project.
  - old team is released if replaced.
  - project readiness status refreshed.
- Remove team:
  - only in preparation status.
  - team becomes `FREE`.
- Assign department:
  - only in preparation status.
  - validates department exists, active, and `OPERATIONAL`.
  - prevents duplicate department assignment.
- Remove department:
  - only in preparation status.
- Change status:
  - `READY -> RUNNING` requires team and at least one department.
- Department deactivation block:
  - true for linked projects in `DRAFT`, `READY`, `RUNNING`, `ON_HOLD`.

`ProjectStatusValidator`

- Allowed transitions:
  - `DRAFT -> CANCELLED`.
  - `READY -> RUNNING, CANCELLED`.
  - `RUNNING -> ON_HOLD, ENDED, CANCELLED`.
  - `ON_HOLD -> RUNNING, ENDED, CANCELLED`.
  - `ENDED` and `CANCELLED` are terminal.

`ProjectReadinessHelper`

- If project is `DRAFT` or `READY`, status becomes:
  - `READY` when it has a team and departments.
  - `DRAFT` otherwise.

`TeamServiceImpl`

- Creates active `FREE` teams.
- Prevents duplicate active names.
- Soft deletes only unassigned teams.
- Adds members after validating user exists in users/roles.
- Prevents duplicate user in same team.
- Validates supervisor belongs to same team.
- Validates supervisor authority by project-role hierarchy level.
- Saves full hierarchy:
  - must include all members.
  - exactly one leader.
  - no cycles.
  - supervisor role level must be higher authority.

`TeamHierarchyValidator`

- Prevents self-supervision.
- Prevents cycles.
- Enforces `supervisorLevel < memberLevel`.

`RoleCategoryServiceImpl`

- Creates active categories.
- Updates only active categories.
- Soft deletes category only if no active project roles use it.

`ProjectRoleServiceImpl`

- Prevents duplicate active role names.
- If role is already used by team members:
  - cannot change hierarchy level.
  - cannot change unique-role rule.
- Soft deletes project role only if not used by team members in active projects.

### 9.6 Controllers

`ProjectController` at `/api/projects`

- CRUD/search.
- Assign/remove team.
- Assign/remove department.
- Change status.
- Internal deactivation block endpoint:
  - `GET /api/projects/internal/departments/{departmentId}/deactivation-blocked`.

`TeamController` at `/api/teams`

- CRUD/search.
- Add/update/remove member.
- Save hierarchy.
- Get valid supervisors.

`ProjectRoleController` at `/api/project-roles`

- CRUD/search project roles.

`RoleCategoryController` at `/api/role-categories`

- CRUD/search role categories.

### 9.7 Feign and Security

Feign:

- `UserClient` targets users/roles:
  - users by department.
  - batch users.
  - user by Keycloak ID.
- `DepartmentClient` targets department:
  - operational departments.
  - active operational departments.
  - departments batch.
  - departments by user IDs.
- Feign interceptor forwards Authorization bearer token.

Security:

- JWT resource server.
- Uses shared `@RequirePermission`.

Implementation note:

- Validation files are stored under `service/validation`, but declare package `service.impl.validation`. Imports match the declared package, but path/package mismatch should be verified if build issues appear.

## 10. Leave Request Microservice

Module: `LeaveRequest-microservice`

Responsibilities:

- Manage leave types.
- Manage employee leave balances.
- Contains service logic for leave request creation/update/search/cancel.
- Stores approval and event entities.

### 10.1 Entities and Enums

`LeaveType`

- Table: `leave_type`.
- Fields:
  - idLeaveType, code, name, description.
  - unit.
  - incrementMode.
  - defaultBalance, monthlyIncrement, yearlyAllowance, maxBalance.
  - carryOverEnabled.
  - requiresJustification.
  - requiresApproval.
  - active.
  - timestamps.

`EmployeeLeaveBalance`

- Table: `employee_leave_balance`.
- Unique: `(id_employee, id_leave_type, year)`.
- Fields:
  - idBalance.
  - idEmployee.
  - leaveType.
  - year.
  - currentBalance.
  - usedBalance.
  - remainingBalance.
  - active.
  - timestamps.

`LeaveRequest`

- Table: `leave_request`.
- Fields:
  - idLeaveRequest.
  - idRequester.
  - idDepartment.
  - leaveType.
  - startDate/endDate.
  - numberOfDays.
  - reason.
  - justificationFileUrl.
  - status.
  - currentStep.
  - finalDecisionAt.
  - timestamps.

`LeaveApproval`

- Table: `leave_approval`.
- Unique: `(id_leave_request, id_approver)`.
- Fields:
  - idLeaveApproval.
  - leaveRequest.
  - idApprover.
  - approverType.
  - decision.
  - comment.
  - createdAt.
  - decidedAt.

`LeaveRequestEvent`

- Table: `leave_request_event`.
- Fields:
  - idEvent.
  - leaveRequest.
  - eventType.
  - message.
  - createdAt.

Enums:

- `ApproverType`: `GENERAL_DIRECTOR`, `DEPARTMENT_CHEF`, `TEAM_LEADER`, `HR`.
- `BalanceSource`: `INITIAL`, `MONTHLY_INCREMENT`, `YEARLY_RESET`, `MANUAL_ADJUSTMENT`, `LEAVE_APPROVAL`, `LEAVE_CANCELLATION`.
- `LeaveApprovalDecision`: `PENDING`, `APPROVED`, `REJECTED`.
- `LeaveIncrementMode`: `NONE`, `MONTHLY`, `YEARLY`, `FIXED`.
- `LeaveRequestEventType`: `CREATED`, `APPROVER_ADDED`, `APPROVED_BY_USER`, `REJECTED_BY_USER`, `ESCALATED_TO_HR`, `FINAL_APPROVED`, `FINAL_REJECTED`, `CANCELLED`.
- `LeaveRequestStatus`: `PENDING`, `APPROVED`, `REJECTED`, `CANCELLED`, `ESCALATED_TO_HR`.
- `LeaveRequestStep`: `GENERAL_DIRECTOR`, `DEPARTMENT_CHEF`, `TEAM_LEADERS`, `HR`, `FINISHED`.
- `LeaveUnit`: `DAY`, `MONTH`.

### 10.2 DTOs

Leave type:

- `LeaveTypeRequestDTO`.
- `LeaveTypeSearchDTO`.
- `LeaveTypeResponseDTO`.

Balance:

- `EmployeeLeaveBalanceRequestDTO`.
- `EmployeeLeaveBalanceUpdateDTO`.
- `EmployeeLeaveBalanceSearchDTO`.
- `EmployeeLeaveBalanceResponseDTO`.

Leave request:

- `LeaveRequestCreateDTO`.
- `LeaveRequestUpdateDTO`.
- `LeaveRequestSearchDTO`.
- `LeaveRequestResponseDTO`.
- `LeaveDecisionDTO`.
- `LeaveApprovalResponseDTO`.

Client:

- `UserMapperResponseDTO`.
- `TeamMemberDTO`.

### 10.3 Repositories

- `LeaveTypeRepository`: active lookup and duplicate code checks.
- `EmployeeLeaveBalanceRepository`: active unique balance checks and lookup.
- `LeaveRequestRepository`: JPA/specification.
- `LeaveApprovalRepository`: approvals by request, decision, approver.
- `LeaveRequestEventRepository`: events ordered by creation time.

### 10.4 Services

`LeaveTypeServiceImpl`

- Creates leave type.
- Prevents duplicate active code.
- Updates leave type.
- Searches by specification.
- Deactivates/reactivates with state checks.

`EmployeeLeaveBalanceServiceImpl`

- Validates active leave type.
- Validates employee through users/roles Feign by local mapper ID.
- Prevents duplicate active balance for employee/type/year.
- Updates current balance with rules:
  - current cannot be lower than used.
  - current cannot exceed max balance if max > 0.
  - remaining is recalculated.
- Deactivate/reactivate with duplicate check.

`LeaveRequestServiceImpl`

- Creates leave request:
  - validates dates.
  - requires request at least 24 hours before start.
  - calculates inclusive number of days.
  - status `PENDING`.
  - current step `DEPARTMENT_CHEF`.
- Updates only pending leave requests.
- Cancels only own pending leave request.
- Search via specification.

Important gap:

- I did not find `LeaveRequestController.java`.
- Gateway routes `/api/leave-requests/**`, and service logic exists, but leave request endpoints do not appear exposed yet.

### 10.5 Controllers

`LeaveTypeController` at `/api/leave-types`

- Create, update, get by ID, search, deactivate, reactivate.

`EmployeeLeaveBalanceController` at `/api/leave-balances`

- Create, update, get by ID, search, deactivate, reactivate.

### 10.6 Feign and Security

Feign:

- `UserClient` targets `users-roles-service`.
- `GET /api/users/mapper/{id}`.

Security:

- OAuth2 resource server is configured.
- Inspected leave controllers do not currently use RBAC annotations.

## 11. Traceability Microservice

Module: `traceability-microservice`

Responsibilities:

- Persist trace logs.
- Search trace logs.
- Provide repository methods for archive/statistics.

### 11.1 Entity

`TraceLog`

- Table: `trace_logs`.
- Fields:
  - `id`.
  - `userId`.
  - `username`.
  - `serviceName`.
  - `method`.
  - `endpoint`.
  - `ipAddress`.
  - `statusCode`.
  - `result`.
  - `latency`.
  - `timestamp`.
- Timestamp defaults to now.

### 11.2 DTOs

- `TraceLogRequestDTO`: trace payload.
- `TraceLogResponseDTO`: trace response.
- `TraceLogSearchDTO`: filters username, serviceName, method, endpoint, IP, status, from/to, page, size.
- `TraceLogPageResponseDTO`: content, currentPage, totalPages, totalElements, first, last, pageSize.

### 11.3 Repository and Specification

`TraceLogRepository`

- Extends JPA and specification executor.
- `findByTimestampBefore`.
- `deleteByTimestampBefore`.
- `countSince`.

`TraceLogSpecification`

- Filters by username, service, method, endpoint, IP, status, timestamp range.

### 11.4 Mapper, Service, Controller

`TraceLogMapper`

- Request to entity.
- Entity to response.
- Page to page response.

`TraceLogServiceImpl`

- Saves trace logs.
- Searches logs sorted by timestamp descending.
- Uses fixed page size `25`; DTO `size` is currently ignored.

`TraceLogController` at `/api/traces`

- `POST /`: save trace log.
- `POST /search`: RBAC-protected search with module `traçabilité`.

## 12. RBAC Model

There are two visible RBAC annotation sources:

- Local users/roles RBAC:
  - `com.st2i.usersrolesmicroservice.security.rbac.RequirePermission`.
- Shared RBAC:
  - `com.st2i.st2isharedrbac.annotation.RequirePermission`.

Core RBAC data:

- `Module`: business module name.
- `Permission`: module plus action.
- `PermissionAction`: `CREATE`, `READ`, `UPDATE`, `DELETE`.
- `RoleMetadata`: Keycloak role plus level/system flag.
- `RolePermission`: permissions assigned to roles.

Rules:

- `SUPER_ADMIN` bypasses permission checks and receives all permissions.
- Role levels prevent users from managing equal or higher roles/users.
- System roles cannot be changed/deleted.
- Write permissions auto-include `READ` in `RolePermissionServiceImpl`.

Module names used in controllers:

- Users: `gestion des utilisateurs`.
- Roles: `gestion des roles`.
- Modules/permissions: `gestion des des modules`.
- Professions: `gestion des professions`.
- Departments: `gestion des départments`.
- Projects/teams: `gestion des projets`.
- Project roles: `gestion les roles des projets`.
- Role categories: `gestion les Catégories des roles`.
- Traceability: `traçabilité`.

## 13. Cross-Service Communication Map

Gateway to services:

- Routes all `/api/...` traffic to service IDs through Eureka.

Department to users/roles:

- Fetch users in department.
- Batch fetch users by Keycloak IDs.

Department to projects:

- Check whether department deactivation is blocked.

Users/roles to department:

- Validate profession department.
- Enrich profession/user responses with department data.

Projects to department:

- Validate operational active departments.
- Batch resolve departments.

Projects to users/roles:

- Validate team members by Keycloak ID.
- Fetch users by department or batch.

Leave request to users/roles:

- Fetch employee by local mapper ID for leave balance.

Gateway/shared tracing to traceability:

- Posts trace logs to `/api/traces`.

## 14. Important Observations

- Secrets exist in code/config and should be externalized and rotated before sharing broadly.
- `LeaveRequestServiceImpl` exists, but no `LeaveRequestController.java` was found.
- Gateway routes `/api/leave-requests/**`, so the route exists before the controller appears implemented.
- Projects client calls `/api/departments/users/batch`, but department controller exposes `/api/departments/department-users/batch`.
- Traceability `TraceLogSearchDTO.size` is ignored; service hardcodes page size to 25.
- Users password change accepts `currentPassword`, but inspected service only compares new and confirm password before resetting.
- Spring Boot/Spring Cloud versions differ across modules. Since services are separate, this can work, but check compatibility during builds.
- Validation classes in projects declare package `service.impl.validation` while stored under `service/validation`.

## 15. Quick Summary for Another Chat

This backend is a Spring Cloud microservices system. Eureka provides discovery, Gateway authenticates and routes requests, Keycloak provides identities/JWTs, users/roles manages Keycloak users and local RBAC metadata, department manages departments, projects manages projects/teams/project roles, leave request manages leave types and balances with initial request logic, and traceability stores gateway/API traces.

The most important design point is that domains do not share databases. They store logical IDs and use Feign clients for enrichment and validation. RBAC is module/action based, tied to Keycloak realm roles through local `RoleMetadata`, and constrained by role hierarchy levels.
