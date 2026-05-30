# ST2I Backend Resume

Generated from local project inspection on 2026-05-28.

This file documents the backend architecture, microservices, runtime configuration, domain entities, relationships, repositories, services, endpoints, security model, and known integration notes for the ST2I backend project.

Security note: the project contains local credentials and third-party secrets in configuration classes/files. This resume intentionally documents the presence and purpose of those settings without reproducing secret values. Before sharing publicly, move secrets to environment variables or a secret manager and rotate any exposed values.

## 1. Executive Summary

The repository is a Java 21 Spring microservices backend for an internal management platform. It is organized as a Maven aggregator with independent Spring Boot services for:

- Service discovery.
- API gateway routing.
- Users, roles, permissions, professions, and RBAC.
- Departments.
- Projects, teams, project roles, and role categories.
- Leave request, leave balance, approval workflow, and escalation.
- Traceability and audit logs.

The architecture uses:

- Eureka for service discovery.
- Spring Cloud Gateway as the single public entry point.
- OAuth2 Resource Server JWT validation with Keycloak as issuer.
- OpenFeign for service-to-service calls.
- PostgreSQL databases per business microservice.
- JPA entities and repositories with Specification-based search.
- RBAC enforced with custom `@RequirePermission` annotations in several services.
- A shared trace library in the gateway, plus a traceability microservice that stores audit logs.

## 2. Repository Layout

Root directory:

```text
st2i-Backend/
  pom.xml
  resume.md
  logs_archive.csv
  eurekaserver/
  gatewayserver/
  users-roles-microservice/
  Department-microservice/
  projects-microservice/
  LeaveRequest-microservice/
  traceability-microservice/
```

Root Maven aggregator:

- File: `pom.xml`
- Packaging: `pom`
- Group: `com.st2i`
- Artifact: `st2i-backend`
- Version: `1.0-SNAPSHOT`
- Modules:
  - `gatewayserver`
  - `eurekaserver`
  - `users-roles-microservice`
  - `Department-microservice`
  - `traceability-microservice`
  - `projects-microservice`
  - `LeaveRequest-microservice`

Important non-service files:

- `logs_archive.csv`: archived/exported log data.
- `resume.md`: an existing project resume generated earlier.
- `.idea/`: IntelliJ metadata.
- Maven wrapper files exist in service modules.

## 3. Technology Stack

Core platform:

- Java 21.
- Spring Boot.
- Spring Cloud.
- Maven.
- PostgreSQL.
- Hibernate / Spring Data JPA.
- Jakarta Validation.
- Lombok.

Service discovery and routing:

- Netflix Eureka Server.
- Netflix Eureka Client.
- Spring Cloud Gateway WebFlux.

Security:

- Spring Security.
- OAuth2 Resource Server JWT.
- Keycloak realm: `pfe-realm`.
- Keycloak Admin Client in users/roles service.
- Custom RBAC with permissions grouped by module/action.

Communication:

- OpenFeign for synchronous service-to-service calls.
- Feign interceptors forward the current `Authorization: Bearer ...` header.
- Some internal endpoints are intentionally blocked at the gateway level.

Persistence:

- Separate PostgreSQL database per business service.
- Hibernate `ddl-auto: update` in local config.
- Specification classes for dynamic filtering/search.

Other:

- MapStruct in `projects-microservice`.
- WebClient in `users-roles-microservice` for Supabase avatar upload.
- `com.st2i:st2i-shared-rbac:1.0.0` in several services.
- `com.st2i:st2i-shared-tracing:1.0.0` in gateway.

## 4. Runtime Configuration

| Service | Spring application name | Port | Database |
|---|---|---:|---|
| `eurekaserver` | `eurekaserver` | 8761 | none |
| `gatewayserver` | `gatewayserver` | 8888 | none |
| `users-roles-microservice` | `users-roles-service` | 8082 | `users_roles_db` |
| `Department-microservice` | `department-microservice` | 8083 | `department_db` |
| `projects-microservice` | `projects-microservice` | 8084 | `projects_db` |
| `traceability-microservice` | `traceability-microservice` | 8085 | `traceability_db` |
| `LeaveRequest-microservice` | `LeaveRequest-microservice` | 8086 | `leave_request_db` |

Common local settings:

- PostgreSQL host: `localhost:5432`.
- Database user: configured as `postgres` in local YAML.
- Hibernate mode: `ddl-auto: update`.
- SQL logging enabled in most services.
- Eureka URL: `http://localhost:8761/eureka/`.
- Keycloak issuer URI: `http://localhost:8080/realms/pfe-realm`.
- Actuator exposure: `*` in most services.
- Optional Config Server import appears in some services, but config client is disabled locally.

Gateway-specific settings:

- Port: `8888`.
- CORS allowed origin: `http://localhost:4200`.
- Tracing:
  - service name: `api-gateway`
  - trace destination: `http://localhost:8085/api/traces`
  - URL patterns: `/**`

Leave workflow settings:

- `leave.workflow.approver-timeout-hours`: 48.
- `leave.workflow.joint-decision-window-hours`: 4.
- `leave.workflow.dg-department-code`: `DG`.
- `leave.workflow.hr-department-code`: `RH`.

Supabase settings:

- `users-roles-microservice` contains Supabase URL, bucket name, and service role key configuration for avatar upload.
- Secret value is intentionally not repeated in this document.

Keycloak admin settings:

- `users-roles-microservice` defines a Keycloak admin bean targeting `http://localhost:8080`, realm `pfe-realm`, and client `users-roles-admin`.
- Client secret is present in code and intentionally not repeated here.

## 5. High-Level Architecture

```mermaid
flowchart LR
  Client["Angular / frontend"] --> Gateway["gatewayserver :8888"]
  Gateway --> Eureka["eurekaserver :8761"]
  Gateway --> UR["users-roles-service :8082"]
  Gateway --> Dept["department-microservice :8083"]
  Gateway --> Projects["projects-microservice :8084"]
  Gateway --> Trace["traceability-microservice :8085"]
  Gateway --> Leave["LeaveRequest-microservice :8086"]

  UR --> Keycloak["Keycloak realm pfe-realm"]
  UR --> Supabase["Supabase avatars bucket"]
  UR --> Leave
  UR --> Dept

  Dept --> UR
  Dept --> Projects

  Projects --> UR
  Projects --> Dept

  Leave --> UR
  Leave --> Dept
  Leave --> Projects

  Gateway --> Trace
```

Main runtime flow:

1. Client calls the gateway.
2. Gateway authenticates JWT and routes by path to service names resolved through Eureka.
3. Services validate JWTs again as OAuth2 resource servers.
4. Services enforce RBAC at controller method level where `@RequirePermission` is present.
5. Business services call each other by OpenFeign and usually forward the caller token.
6. Gateway/shared tracing sends trace records to traceability.

## 6. Gateway Routes

`gatewayserver/src/main/java/com/st2i/gatewayserver/routes/RouteConfig.java`

| Route id | Public path patterns | Target service |
|---|---|---|
| `users-roles-service` | `/api/users/**`, `/api/roles/**`, `/api/permissions/**`, `/api/modules/**`, `/api/role-permissions/**`, `/api/rbac/**`, `/api/professions/**` | `lb://users-roles-service` |
| `department-microservice` | `/api/departments/**`, `/api/department-users/**` | `lb://department-microservice` |
| `traceability-microservice` | `/api/traces/**` | `lb://traceability-microservice` |
| `projects-microservice` | `/api/projects/**`, `/api/project-roles/**`, `/api/role-categories/**`, `/api/teams/**` | `lb://projects-microservice` |
| `leave-request-microservice` | `/api/leave-types/**`, `/api/leave-requests/**`, `/api/leave-balances/**` | `lb://LeaveRequest-microservice` |
| `block-internal` | `/internal/**` | returns 403 |

Gateway security:

- WebFlux security.
- CSRF disabled.
- CORS configured.
- All exchanges require authentication.
- OAuth2 resource server JWT validation.

Important routing note:

- Gateway blocks `/internal/**`.
- Internal endpoints under other prefixes can still be routed if their path matches a route. Example: `projects-microservice` has `/api/projects/internal/departments/{departmentId}/deactivation-blocked`, which is not under `/internal/**`.

## 7. Service Discovery

`eurekaserver`

- Spring Boot application with `@EnableEurekaServer`.
- Runs on port `8761`.
- Does not register itself.
- Does not fetch registry.
- Other services register with `http://localhost:8761/eureka/`.

## 8. Security And RBAC

Global security pattern:

- Services use OAuth2 Resource Server JWT validation against Keycloak issuer.
- Most services define `SecurityFilterChain` with:
  - CSRF disabled.
  - `anyRequest().authenticated()`.
  - JWT resource server enabled.

Per-service security notes:

- Gateway: all routes require authentication and gateway CORS allows local Angular.
- Users/Roles: all requests require JWT.
- Department: all requests require JWT.
- Projects: `/internal/**` is permitted by service config, all other requests require JWT.
- Traceability: `POST /api/traces` is anonymous/open so trace events can be saved; all other trace endpoints require JWT.
- Leave Request: no explicit `SecurityConfig.java` was found during inspection, but the service has OAuth2 resource server configuration/dependency.

RBAC implementation in users/roles:

- `PermissionAction`: `CREATE`, `READ`, `UPDATE`, `DELETE`.
- `Module`: business module name.
- `Permission`: action linked to module.
- `RoleMetadata`: local metadata for a Keycloak role, including role level and system-role flag.
- `RolePermission`: join table between role metadata and permissions.
- `RequirePermission` annotation marks protected controller methods.
- `RequirePermissionAspect` checks permission before method execution.
- `RbacAuthorizationServiceImpl`:
  - Reads current role from JWT via `JwtUtils.getPrimaryRole()`.
  - Grants everything for `SUPER_ADMIN` when it is a system role.
  - Otherwise checks `RolePermission` records for matching module/action.
- Shared RBAC library is also used in department, projects, and traceability services.

Role-level business rule:

- Lower numeric/higher authority is implied by code that prevents a user from managing or assigning a role with `level >= currentUserRole.level`.
- `SUPER_ADMIN` cannot be assigned through normal user creation/update flows.

## 9. Microservice: Users And Roles

Module:

- Directory: `users-roles-microservice`
- Service name: `users-roles-service`
- Port: `8082`
- Database: `users_roles_db`
- Main class: `UsersRolesMicroserviceApplication`
- Enabled features:
  - `@EnableDiscoveryClient`
  - `@EnableFeignClients`

Primary responsibility:

- Manage Keycloak users.
- Mirror Keycloak users into local `user_mapper` table.
- Manage local role metadata mapped to Keycloak roles.
- Manage RBAC modules, permissions, and role-permission assignments.
- Manage professions linked logically to departments.
- Upload avatar images to Supabase.
- Initialize leave balances for new users through Leave Request service.

### 9.1 Users/Roles Entities

`Module`

- Table: `modules`
- Fields:
  - `id`
  - `name`, unique, not null
  - `permissions`
- Relationships:
  - One module has many permissions.
  - Cascade delete and orphan removal on permissions.

`Permission`

- Table: `permissions`
- Unique constraint: `(action, module_id)`
- Fields:
  - `id`
  - `action`: `CREATE`, `READ`, `UPDATE`, `DELETE`
  - `module`
  - `rolePermissions`
- Relationships:
  - Many permissions belong to one module.
  - One permission can be assigned to many role-permission rows.

`RoleMetadata`

- Table: `role_metadata`
- Unique constraints:
  - `keycloak_role_id`
  - `name`
- Fields:
  - `id`
  - `keycloakRoleId`
  - `name`
  - `level`
  - `description`
  - `isSystemRole`
  - `createdAt`
  - `updatedAt`
  - `rolePermissions`
  - `users`
- Relationships:
  - One role metadata has many role permissions.
  - One role metadata has many local user mapper rows.
- Lifecycle:
  - `createdAt` and `updatedAt` set on persist.
  - `updatedAt` refreshed on update.

`RolePermission`

- Table: `role_permissions`
- Unique constraint: `(role_metadata_id, permission_id)`
- Fields:
  - `id`
  - `roleMetadata`
  - `permission`
- Relationships:
  - Many role-permission rows belong to one role metadata.
  - Many role-permission rows point to one permission.

`Profession`

- Table: `profession`
- Unique constraint: `code`
- Fields:
  - `idProfession`
  - `name`
  - `code`
  - `idDepartment`, logical reference to department service
  - `uniqueByDepartment`
  - `active`
  - `createdAt`
  - `updatedAt`
- Meaning:
  - `uniqueByDepartment = true` is for special visual/single professions per department, for example department chef or director roles.
  - `uniqueByDepartment = false` is selectable for normal users.

`UserMapperEntity`

- Table: `user_mapper`
- Unique constraints:
  - `keycloak_id`
  - `username`
  - `email`
  - `cin`
- Fields:
  - `id`
  - `keycloakId`
  - `username`
  - `firstName`
  - `lastName`
  - `email`
  - `emailVerified`
  - `isActive`
  - `cin`
  - `phone`
  - `photoUrl`
  - `sex`
  - `hireDate`
  - `profession`, legacy string field
  - `professionEntity`, relation to local profession
  - `roleMetadata`, relation to local role metadata
  - `departmentId`, logical reference to department service
  - `createdAt`
  - `updatedAt`
- Meaning:
  - Keycloak is the identity source.
  - `user_mapper` stores app-specific profile, department, role, and profession data.

### 9.2 Users/Roles Repositories

`ModuleRepository`

- `findByName`
- `existsByName`

`PermissionRepository`

- `findByModuleId`
- `findByAction`
- `findByModuleIdAndAction`

`RoleMetadataRepository`

- `findByKeycloakRoleId`
- `findByName`
- `existsByKeycloakRoleId`
- `existsByName`
- `existsByNameAndIsSystemRoleTrue`
- `existsByIdAndIsSystemRoleTrue`
- `findByIsSystemRoleTrue`
- `findByLevelLessThan`
- `countSystemRoles`
- Supports `JpaSpecificationExecutor`

`RolePermissionRepository`

- `findByRoleMetadataId`
- `findByPermissionId`
- `findByRoleMetadataIdAndPermissionId`
- `existsByRoleMetadataIdAndPermissionId`
- `deleteByRoleMetadataId`

`ProfessionRepository`

- `findByCode`
- `existsByCode`
- `existsByCodeAndIdProfessionNot`
- `findByIdDepartmentAndActiveTrue`
- `findByIdDepartmentAndActiveTrueAndUniqueByDepartmentFalse`
- `existsByIdDepartmentAndUniqueByDepartmentTrue`
- `existsByIdDepartmentAndUniqueByDepartmentTrueAndIdProfessionNot`
- Supports `JpaSpecificationExecutor`

`UserMapperRepository`

- Unique lookups by Keycloak id, username, email, CIN.
- Existence checks for same.
- `findByRoleMetadataId`
- `existsByRoleMetadataId`
- `findByDepartmentId`
- `findAllByKeycloakIdIn`
- `findDistinctProfessions`
- Supports `JpaSpecificationExecutor`

### 9.3 Users/Roles Services

`UserServiceImpl`

- Creates users in Keycloak.
- Assigns Keycloak realm role.
- Sends verification email.
- Syncs app profile into `user_mapper`.
- Initializes leave balances through `LeaveBalanceClient`.
- Enforces role hierarchy:
  - Cannot assign `SUPER_ADMIN`.
  - Cannot assign/manage a role whose level is greater than or equal to current role level.
  - Cannot delete own account.
  - Cannot modify/delete a user with equal or higher role level.
- Handles profile update:
  - Only current user can update own profile.
  - Email changes mark email unverified and trigger verify email.
- Handles admin update:
  - Updates Keycloak profile.
  - Replaces Keycloak realm role when changed.
  - Syncs mapper row.
- Handles passwords:
  - User changes own password.
  - Admin can trigger reset email if target email is verified.
  - Forgot password silently ignores unknown email.
- Handles avatar:
  - Uploads through Supabase service.
  - Updates local mapper and Keycloak attribute.
- Search:
  - Supports normal search with Specification.
  - Supports prioritized search.
  - Enriches user results with department data by Feign.

`RoleServiceImpl`

- Creates Keycloak realm role and local `RoleMetadata`.
- Prevents unsafe system-role deletion/modification.
- Updates Keycloak role and local metadata.
- Lists/searches roles.
- Returns manageable roles based on current user role level.

`RolePermissionServiceImpl`

- Assigns/synchronizes permissions to a role.
- Gets permissions for a role.
- Deletes all permissions from a role.
- Removes a single permission from a role.
- Usually validates permission ids and role metadata.

`ModuleServiceImpl`

- Creates module.
- Deletes module.
- Updates module name.
- Lists modules.
- Gets module by name.

`PermissionServiceImpl`

- Creates permission for module/action.
- Updates permission.
- Deletes permission.
- Lists permissions.
- Lists permissions by module.
- Has helper to create standard permissions for module.

`ProfessionServiceImpl`

- Creates profession.
- Validates unique profession code.
- Validates department through Department Feign client.
- Enforces one `uniqueByDepartment` profession per department.
- Updates, activates, deactivates.
- Searches with Specification.
- Lists active professions by department.
- Lists selectable active non-unique professions by department.

`RbacServiceImpl`

- Returns current user role metadata and grouped permissions.
- For `SUPER_ADMIN`, returns all permissions grouped by module.
- For other roles, returns only assigned permissions.

`RbacAuthorizationServiceImpl`

- Checks whether current user's role has required module/action.
- Throws forbidden exception when permission is missing.

`SupabaseStorageService`

- Uploads avatar files to Supabase bucket.
- Returns public URL.

### 9.4 Users/Roles Feign Clients

`DepartmentClient`

- Target: `department-microservice`
- Calls:
  - `GET /api/departments/{id}`
  - `POST /api/departments/batch`

`LeaveBalanceClient`

- Target: `LeaveRequest-microservice`
- Calls:
  - `POST /internal/leave-balances/init-user`

`FeignClientInterceptor`

- Reads the current HTTP request.
- If an Authorization Bearer token exists, forwards it to Feign requests.
- Logs warnings when request/token is missing.

### 9.5 Users/Roles Endpoints

Users: base `/api/users`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/users` | Create user | `gestion des utilisateurs:CREATE` |
| PUT | `/api/users/{id}/admin` | Admin update user | `gestion des utilisateurs:UPDATE` |
| PUT | `/api/users/{id}/profile` | User updates own profile | JWT only |
| POST | `/api/users/{id}/change-password` | Change own password | JWT only |
| POST | `/api/users/{id}/reset-password` | Admin reset password email | `gestion des utilisateurs:UPDATE` |
| POST | `/api/users/forgot-password?email=...` | Forgot password | JWT only by service config |
| DELETE | `/api/users/{id}` | Delete user | `gestion des utilisateurs:DELETE` |
| POST | `/api/users/{id}/assign-role?roleMetadataId=...` | Assign role | `gestion des utilisateurs:UPDATE` |
| GET | `/api/users/{id}` | Get user by Keycloak id | `gestion des utilisateurs:READ` |
| GET | `/api/users?page=&size=` | Page users | `gestion des utilisateurs:READ` |
| POST | `/api/users/search?page=&size=` | Search users | `gestion des utilisateurs:READ` |
| POST | `/api/users/search/prioritized?page=&size=` | Prioritized user search | `gestion des utilisateurs:READ` |
| GET | `/api/users/mapper/keycloak/{keycloakId}` | Internal mapper lookup by Keycloak id | JWT only |
| GET | `/api/users/mapper/{id}` | Internal mapper lookup by mapper id | JWT only |
| GET | `/api/users/mapper/by-department/{departmentId}` | Users by department | JWT only |
| POST | `/api/users/mapper/batch` | Users by mapper ids | JWT only |
| POST | `/api/users/batch` | Users by Keycloak ids | JWT only |
| POST | `/api/users/{id}/upload-avatar` | Upload avatar multipart file | JWT only |
| GET | `/api/users/professions` | Legacy distinct professions | JWT only |

Roles: base `/api/roles`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/roles` | Create role | `gestion des roles:CREATE` |
| PUT | `/api/roles/{name}` | Update role by name | `gestion des roles:UPDATE` |
| DELETE | `/api/roles/{name}` | Delete role | `gestion des roles:DELETE` |
| GET | `/api/roles` | List roles | `gestion des roles:READ` |
| GET | `/api/roles/search` | Search roles by name/system flag | `gestion des roles:READ` |
| GET | `/api/roles/manageable` | List manageable roles | `gestion des roles:READ` |
| GET | `/api/roles/{name}` | Get role by name | `gestion des roles:READ` |

Role permissions: base `/api/role-permissions`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/role-permissions` | Assign/sync permissions to role | `gestion des roles:UPDATE` |
| GET | `/api/role-permissions/{roleMetadataId}` | Get permissions by role | `gestion des roles:READ` |
| DELETE | `/api/role-permissions/{roleMetadataId}` | Delete all role permissions | `gestion des roles:DELETE` |
| DELETE | `/api/role-permissions/{roleMetadataId}/{permissionId}` | Remove one permission from role | `gestion des roles:DELETE` |

Modules: base `/api/modules`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/modules?name=...` | Create module | `gestion des des modules:CREATE` |
| DELETE | `/api/modules/{id}` | Delete module | `gestion des des modules:DELETE` |
| PUT | `/api/modules/{id}?newName=...` | Update module name | `gestion des des modules:UPDATE` |
| GET | `/api/modules` | List modules | `gestion des des modules:READ` |
| GET | `/api/modules/name/{name}` | Get module by name | `gestion des des modules:READ` |

Permissions: base `/api/permissions`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/permissions?action=&moduleId=` | Create permission | `gestion des des modules:CREATE` |
| PUT | `/api/permissions/{id}?action=&moduleId=` | Update permission | `gestion des des modules:UPDATE` |
| DELETE | `/api/permissions/{id}` | Delete permission | `gestion des des modules:DELETE` |
| GET | `/api/permissions` | List permissions | `gestion des des modules:READ` |
| GET | `/api/permissions/module/{moduleId}` | List permissions by module | `gestion des des modules:READ` |

Professions: base `/api/professions`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/professions` | Create profession | `gestion des professions:CREATE` |
| GET | `/api/professions/{id}` | Get profession | `gestion des professions:READ` |
| POST | `/api/professions/search?page=&size=` | Search professions | `gestion des professions:READ` |
| PUT | `/api/professions/{id}` | Update profession | `gestion des professions:UPDATE` |
| PATCH | `/api/professions/{id}/activate` | Activate profession | `gestion des professions:UPDATE` |
| PATCH | `/api/professions/{id}/deactivate` | Deactivate profession | `gestion des professions:DELETE` |
| GET | `/api/professions/department/{idDepartment}/active` | Active professions by department | JWT only |
| GET | `/api/professions/department/{idDepartment}/selectable` | Selectable non-unique professions by department | JWT only |

RBAC: base `/api/rbac`

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/rbac/me` | Current user's grouped permissions |
| GET | `/api/rbac/check?moduleName=&action=` | Check permission, returns true or throws |

Test controller: base `/api/test`

| Method | Path | Purpose |
|---|---|---|
| GET | `/api/test/public` | Test string |
| GET | `/api/test/secure` | Authenticated test greeting |
| GET | `/api/test/admin` | Admin test string, no method-level RBAC found |

## 10. Microservice: Department

Module:

- Directory: `Department-microservice`
- Service name: `department-microservice`
- Port: `8083`
- Database: `department_db`
- Main class: `DepartmentMicroserviceApplication`
- Enabled features:
  - `@EnableDiscoveryClient`
  - `@EnableFeignClients`

Primary responsibility:

- Manage departments.
- Support department activation/deactivation.
- Separate operational and support departments.
- Resolve department users through users/roles service.
- Prevent deactivation of departments assigned to active projects.

### 10.1 Department Entity

`Department`

- Table: `departments`
- Fields:
  - `id`
  - `name`
  - `code`, unique
  - `description`
  - `location`
  - `phoneNumber`
  - `email`
  - `chefKeycloakId`
  - `type`: `OPERATIONAL` or `SUPPORT`
  - `active`
  - `createdAt`
  - `updatedAt`
- Relationships:
  - No direct JPA relationship to users.
  - Users are linked logically by `departmentId` in users/roles service.
  - Projects link to departments by `departmentId` in projects service.

`DepartmentType`

- Values:
  - `OPERATIONAL`
  - `SUPPORT`

### 10.2 Department Repository

`DepartmentRepository`

- Extends `JpaRepository<Department, Long>`.
- Extends `JpaSpecificationExecutor<Department>`.
- Methods:
  - `findByCode`
  - `existsByCode`
  - `findByActiveTrue`
  - `findByType`
  - `findByTypeAndActiveTrue`

### 10.3 Department Service Rules

`DepartmentServiceImpl`

- Create:
  - Rejects duplicate department code.
- Get by id/code:
  - Loads department.
  - Calls users/roles service to fetch users in department.
  - Calls users/roles service to fetch chef department information by Keycloak id.
- Get all:
  - Lightweight local mapping only, avoids Feign N+1.
- Search:
  - Uses `DepartmentSpecification`.
  - Sorts by department name ascending.
- Update:
  - Updates entity through mapper.
- Activate:
  - Rejects already active department.
- Deactivate:
  - Rejects already inactive department.
  - Calls projects service to check blocking project assignments.
  - Throws if the department is assigned to a DRAFT, READY, RUNNING, or ON_HOLD project.
- Operational filters:
  - Gets all operational departments.
  - Gets active operational departments.
- Batch:
  - Resolves departments by ids.
  - Resolves user ids to department ids through users/roles service.

### 10.4 Department Feign Clients

`UserMapperClient`

- Target: `users-roles-service`
- Calls:
  - `GET /api/users/mapper/by-department/{departmentId}`
  - `POST /api/users/batch`

`ProjectClient`

- Target: `projects-microservice`
- Calls:
  - `GET /api/projects/internal/departments/{departmentId}/deactivation-blocked`

`FeignClientInterceptor`

- Forwards caller Bearer token to downstream services when available.

### 10.5 Department Endpoints

Base: `/api/departments`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/departments` | Create department | `gestion des departments:CREATE` |
| GET | `/api/departments/{id}` | Get by id with users and chef | `gestion des departments:READ` |
| GET | `/api/departments/code/{code}` | Get by code with users and chef | `gestion des departments:READ` |
| GET | `/api/departments` | List all | `gestion des departments:READ` |
| POST | `/api/departments/search?page=&size=` | Search departments | `gestion des departments:READ` |
| PUT | `/api/departments/{id}` | Update department | `gestion des departments:UPDATE` |
| PATCH | `/api/departments/{id}/activate` | Activate | `gestion des departments:UPDATE` |
| PATCH | `/api/departments/{id}/deactivate` | Deactivate | `gestion des departments:DELETE` |
| GET | `/api/departments/active` | Active departments | `gestion des departments:READ` |
| GET | `/api/departments/operational` | Operational departments | `gestion des departments:READ` |
| GET | `/api/departments/operational/active` | Active operational departments | `gestion des departments:READ` |
| POST | `/api/departments/batch` | Batch fetch by ids | JWT only |
| POST | `/api/departments/department-users/batch` | Resolve Keycloak user ids to department ids | JWT only |

## 11. Microservice: Projects

Module:

- Directory: `projects-microservice`
- Service name: `projects-microservice`
- Port: `8084`
- Database: `projects_db`
- Main class: `ProjectsMicroserviceApplication`
- Enabled features:
  - `@EnableFeignClients`

Primary responsibility:

- Manage projects.
- Manage team assignment to projects.
- Manage project departments.
- Manage teams, members, supervisors, and hierarchy.
- Manage project roles and role categories.
- Provide team membership data to Leave Request service.

### 11.1 Projects Entities

`BaseEntity`

- Mapped superclass.
- Fields:
  - `createdAt`
  - `updatedAt`

`Project`

- Table: `projects`
- Fields:
  - `id`
  - `name`
  - `description`
  - `status`
  - `startDate`
  - `endDate`
  - `budget`
  - `clientName`
  - `active`
  - `team`
  - `departments`
- Status enum:
  - `DRAFT`
  - `READY`
  - `RUNNING`
  - `ON_HOLD`
  - `ENDED`
  - `CANCELLED`
- Relationships:
  - One project has one team through `Team.project`.
  - One project has many `ProjectDepartment` rows.
- Defaults:
  - Status defaults to `DRAFT`.
  - Active defaults to `true`.

`ProjectDepartment`

- Table: `project_departments`
- Fields:
  - `id`
  - `departmentId`, logical reference to department service
  - `assignedBy`
  - `assignedAt`
  - `project`
- Relationships:
  - Many project-department rows belong to one project.

`RoleCategory`

- Table: `role_categories`
- Fields:
  - `id`
  - `name`
  - `description`
  - `color`
  - `active`

`ProjectRole`

- Table: `project_roles`
- Fields:
  - `id`
  - `name`
  - `description`
  - `active`
  - `uniqueRole`
  - `hierarchyLevel`
  - `roleCategory`
- Relationships:
  - Many project roles belong to one role category.
- Meaning:
  - `hierarchyLevel` drives supervisor validity. Lower number means higher authority according to validation.
  - `uniqueRole` is protected from change once used.

`Team`

- Table: `teams`
- Fields:
  - `id`
  - `name`
  - `description`
  - `status`: `FREE` or `ASSIGNED`
  - `active`
  - `project`
  - `members`
- Relationships:
  - One team can be assigned to one project.
  - One team has many team members.

`TeamMember`

- Table: `team_members`
- Fields:
  - `id`
  - `userId`, Keycloak id as logical user reference
  - `supervisor`, self-referencing team member relation
  - `projectRole`
  - `team`
- Relationships:
  - Many team members belong to one team.
  - Many team members use one project role.
  - Team member can have another team member as supervisor.

### 11.2 Projects Repositories

`ProjectRepository`

- Extends JPA and Specification executor.
- `findWithTeamAndDepartmentsByIdAndActiveTrue` with entity graph for team and departments.

`ProjectDepartmentRepository`

- `existsByProjectIdAndDepartmentId`
- `findByProjectId`
- `deleteByProjectIdAndDepartmentId`
- `existsBlockingProjectForDepartment(departmentId, blockingStatuses)`

`TeamRepository`

- `findByProjectId`
- `existsByProjectId`
- `existsByNameIgnoreCaseAndActiveTrue`
- `existsByNameIgnoreCaseAndActiveTrueAndIdNot`
- `findByActiveTrue`
- `findByIdAndActiveTrue`
- Supports Specification executor.

`TeamMemberRepository`

- `findByTeamId`
- `findByTeamIdAndUserId`
- `existsByTeamIdAndUserId`
- `existsByProjectRoleId`
- `findByUserId`
- `existsRoleInActiveProjects(projectRoleId, statuses)`

`ProjectRoleRepository`

- `existsByNameIgnoreCase`
- `existsByNameIgnoreCaseAndActiveTrue`
- `existsByRoleCategoryId`
- `existsByRoleCategoryIdAndActiveTrue`
- Supports Specification executor.

`RoleCategoryRepository`

- JPA repository and Specification executor.

### 11.3 Projects Service Rules

`ProjectReadinessHelper`

- If project is `DRAFT` or `READY`, status is recalculated:
  - Team assigned and at least one department assigned -> `READY`.
  - Otherwise -> `DRAFT`.
- Defines preparation statuses:
  - `DRAFT`
  - `READY`
- Defines execution statuses:
  - `RUNNING`
  - `ON_HOLD`
- Defines final statuses:
  - `ENDED`
  - `CANCELLED`

`ProjectStatusValidator`

- Allowed transitions:
  - `DRAFT` -> `CANCELLED`
  - `READY` -> `RUNNING`, `CANCELLED`
  - `RUNNING` -> `ON_HOLD`, `ENDED`, `CANCELLED`
  - `ON_HOLD` -> `RUNNING`, `ENDED`, `CANCELLED`
  - `ENDED` -> none
  - `CANCELLED` -> none

`ProjectServiceImpl`

- Create:
  - Creates project in `DRAFT`, active true.
- Update:
  - Blocks updates for final projects.
  - Allows only limited changes during `RUNNING` or `ON_HOLD`; critical changes include name, client name, budget.
  - Validates status transition if status is part of update.
- Delete:
  - Soft-deactivates project.
  - Blocks delete for `RUNNING` or `ON_HOLD`.
- Assign team:
  - Only allowed in preparation zone.
  - Rejects team already assigned to a different project.
  - Frees old team if replacing.
  - Sets team status to `ASSIGNED`.
  - Refreshes project readiness.
- Remove team:
  - Only allowed in preparation zone.
  - Clears team project and sets team status `FREE`.
  - Refreshes readiness.
- Assign department:
  - Only allowed in preparation zone.
  - Validates department exists, active, and operational through department service.
  - Rejects duplicate department assignment.
  - Refreshes readiness.
- Remove department:
  - Only allowed in preparation zone.
  - Removes project-department link.
  - Refreshes readiness.
- Change status:
  - Requires status.
  - Starting `RUNNING` from `READY` requires both team and at least one department.
  - Validates transition.
- Department deactivation check:
  - Returns true when department is assigned to active DRAFT, READY, RUNNING, or ON_HOLD project.

`TeamHierarchyValidator`

- Blocks self-supervision.
- Blocks hierarchy cycles.
- Requires both member and supervisor project roles.
- Requires hierarchy levels.
- Supervisor must have higher authority than member, expressed as lower `hierarchyLevel` value.

`TeamServiceImpl`

- Create:
  - Rejects duplicate active team name.
  - Starts as `FREE`, active true.
- Update:
  - Rejects duplicate active name.
- Delete:
  - Soft-deactivates.
  - Blocks deletion if assigned to a project.
- Add member:
  - Verifies user exists through users service.
  - Rejects duplicate user in same team.
  - Validates project role.
  - Validates supervisor belongs to same team.
  - Validates supervisor role level.
- Update member:
  - Validates member belongs to team.
  - Updates role and/or supervisor.
  - Revalidates hierarchy.
- Remove member:
  - Clears supervisor relation from children before deleting member.
- Save hierarchy:
  - Requires all members to be included.
  - Requires exactly one leader with no supervisor.
  - Validates all supervisor ids belong to same team.
  - Blocks self-supervision.
  - Blocks cycles.
  - Validates hierarchy levels.
- Valid supervisors:
  - Excludes current member.
  - Requires candidate supervisor role level to be above member level.
  - Excludes candidates that would create a cycle.
- Teams by member:
  - Returns summaries used by Leave Request workflow.
  - Includes team status, project status, members, and supervisor user ids.

`ProjectRoleServiceImpl`

- Creates active project roles.
- Requires unique active project role name.
- Requires valid role category.
- Defaults:
  - `uniqueRole` false.
  - `hierarchyLevel` 5.
- Updates:
  - Blocks inactive role updates.
  - Blocks duplicate active name.
  - If role already used by any team member, blocks changes to `hierarchyLevel` and `uniqueRole`.
- Delete:
  - Soft-deactivates.
  - Blocks deactivation if role is used by team members in READY, RUNNING, or ON_HOLD projects.

`RoleCategoryServiceImpl`

- Creates active role categories.
- Blocks inactive category updates.
- Lists and searches active categories by default.
- Delete:
  - Soft-deactivates.
  - Blocks deactivation if active project roles still use the category.

### 11.4 Projects Feign Clients

`DepartmentClient`

- Target: `department-microservice`
- Calls:
  - `GET /api/departments/operational`
  - `GET /api/departments/operational/active`
  - `POST /api/departments/batch`
  - `POST /api/departments/users/batch`

Observed integration note:

- Department controller currently exposes `POST /api/departments/department-users/batch`.
- Projects client calls `POST /api/departments/users/batch`.
- This mismatch may break that specific Feign call unless another route/controller exists elsewhere.

`UserClient`

- Target: `users-roles-service`
- Calls:
  - `GET /api/users/mapper/by-department/{departmentId}`
  - `POST /api/users/batch`
  - `GET /api/users/mapper/keycloak/{keycloakId}`

### 11.5 Projects Endpoints

Projects: base `/api/projects`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/projects` | Create project | `gestion des projets:CREATE` |
| PUT | `/api/projects/{id}` | Update project | `gestion des projets:UPDATE` |
| GET | `/api/projects/{id}` | Get project | `gestion des projets:READ` |
| GET | `/api/projects?page=&size=` | Page projects | `gestion des projets:READ` |
| POST | `/api/projects/search?page=&size=` | Search projects | `gestion des projets:READ` |
| DELETE | `/api/projects/{id}` | Soft-delete project | `gestion des projets:DELETE` |
| POST | `/api/projects/{projectId}/assign-team/{teamId}` | Assign team | `gestion des projets:UPDATE` |
| DELETE | `/api/projects/{projectId}/remove-team` | Remove team | `gestion des projets:UPDATE` |
| POST | `/api/projects/{projectId}/departments/{departmentId}?assignedBy=` | Assign department | `gestion des projets:UPDATE` |
| DELETE | `/api/projects/{projectId}/departments/{departmentId}` | Remove department | `gestion des projets:UPDATE` |
| PATCH | `/api/projects/{projectId}/status` | Change status | `gestion des projets:UPDATE` |
| GET | `/api/projects/internal/departments/{departmentId}/deactivation-blocked` | Internal department deactivation check | No method RBAC |

Teams: base `/api/teams`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/teams` | Create team | `gestion des projets:CREATE` |
| PUT | `/api/teams/{id}` | Update team | `gestion des projets:UPDATE` |
| GET | `/api/teams/{id}` | Get team | `gestion des projets:READ` |
| GET | `/api/teams?page=&size=` | Page teams | `gestion des projets:READ` |
| POST | `/api/teams/search?page=&size=` | Search teams | `gestion des projets:READ` |
| DELETE | `/api/teams/{id}` | Soft-delete team | `gestion des projets:DELETE` |
| POST | `/api/teams/{teamId}/members` | Add member | `gestion des projets:UPDATE` |
| PUT | `/api/teams/{teamId}/members/{memberId}` | Update member | `gestion des projets:UPDATE` |
| DELETE | `/api/teams/{teamId}/members/{memberId}` | Remove member | `gestion des projets:UPDATE` |
| PUT | `/api/teams/{teamId}/hierarchy` | Save hierarchy | `gestion des projets:UPDATE` |
| GET | `/api/teams/{teamId}/members/{memberId}/valid-supervisors` | Valid supervisors | `gestion des projets:READ` |
| GET | `/api/teams/member/{userId}` | Team summaries by member user id | `gestion des projets:READ` |

Project roles: base `/api/project-roles`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/project-roles` | Create project role | `gestion les roles des projets:CREATE` |
| PUT | `/api/project-roles/{id}` | Update project role | `gestion les roles des projets:UPDATE` |
| GET | `/api/project-roles/{id}` | Get project role | `gestion les roles des projets:READ` |
| GET | `/api/project-roles?page=&size=` | Page project roles | `gestion les roles des projets:READ` |
| POST | `/api/project-roles/search?page=&size=` | Search project roles | `gestion les roles des projets:READ` |
| DELETE | `/api/project-roles/{id}` | Soft-delete project role | `gestion les roles des projets:DELETE` |

Role categories: base `/api/role-categories`

| Method | Path | Purpose | RBAC |
|---|---|---|---|
| POST | `/api/role-categories` | Create category | `gestion les Categories des roles:CREATE` |
| PUT | `/api/role-categories/{id}` | Update category | `gestion les Categories des roles:UPDATE` |
| GET | `/api/role-categories/{id}` | Get category | `gestion les Categories des roles:READ` |
| GET | `/api/role-categories?page=&size=` | Page categories | `gestion les Categories des roles:READ` |
| POST | `/api/role-categories/search?page=&size=` | Search categories | `gestion les Categories des roles:READ` |
| DELETE | `/api/role-categories/{id}` | Soft-delete category | `gestion les Categories des roles:DELETE` |

## 12. Microservice: Leave Request

Module:

- Directory: `LeaveRequest-microservice`
- Service name: `LeaveRequest-microservice`
- Port: `8086`
- Database: `leave_request_db`
- Main class: `LeaveRequestMicroserviceApplication`
- Enabled features:
  - `@EnableDiscoveryClient`
  - `@EnableFeignClients`
  - `@EnableScheduling`

Primary responsibility:

- Manage leave types.
- Manage employee leave balances.
- Create/update/search/cancel leave requests.
- Resolve approvers from department, project team, and HR/DG rules.
- Store approval tasks and approval events.
- Deduct leave balance on final approval.
- Notify users when approval events occur.
- Scheduled leave accrual, yearly reset, year-end cap, and escalation processing.

### 12.1 Leave Entities

`LeaveType`

- Table: `leave_type`
- Fields:
  - `idLeaveType`
  - `code`, unique
  - `name`
  - `description`
  - `unit`: `DAY`, `MONTH`
  - `incrementMode`: `NONE`, `MONTHLY`, `YEARLY`, `FIXED`
  - `defaultBalance`
  - `monthlyIncrement`
  - `yearlyAllowance`
  - `maxBalance`
  - `carryOverEnabled`
  - `requiresJustification`
  - `requiresApproval`
  - `active`
  - `allowsHalfDay`
  - `genderRestriction`: `MALE`, `FEMALE`, or null
  - `createdAt`
  - `updatedAt`
- Defaults:
  - Active true.
  - Numeric balances default to zero.
  - Carry-over false.
  - Requires justification false.
  - Requires approval true.
  - Allows half-day false.

`EmployeeLeaveBalance`

- Table: `employee_leave_balance`
- Unique constraint: `(id_employee, id_leave_type, year)`
- Fields:
  - `idBalance`
  - `idEmployee`, logical user mapper id
  - `leaveType`
  - `year`
  - `currentBalance`
  - `usedBalance`
  - `remainingBalance`
  - `active`
  - `firstAccrualDate`
  - `createdAt`
  - `updatedAt`
- Relationships:
  - Many balances belong to one leave type.

`LeaveRequest`

- Table: `leave_request`
- Fields:
  - `idLeaveRequest`
  - `idRequester`, logical user mapper id
  - `idDepartment`, logical department id
  - `leaveType`
  - `startDate`
  - `endDate`
  - `numberOfDays`
  - `reason`
  - `justificationFileUrl`
  - `status`
  - `currentStep`
  - `isHalfDay`
  - `halfDayPeriod`
  - `finalDecisionAt`
  - `createdAt`
  - `updatedAt`
- Status values:
  - `PENDING`
  - `APPROVED`
  - `REJECTED`
  - `CANCELLED`
  - `ESCALATED_TO_HR`
- Step values:
  - `GENERAL_DIRECTOR`
  - `DEPARTMENT_CHEF`
  - `TEAM_LEADERS`
  - `HR`
  - `FINISHED`
- Half-day values:
  - `MORNING`
  - `AFTERNOON`

`LeaveApproval`

- Table: `leave_approval`
- Unique constraint: `(id_leave_request, id_approver)`
- Fields:
  - `idLeaveApproval`
  - `leaveRequest`
  - `idApprover`, logical user mapper id
  - `approverType`
  - `decision`
  - `comment`
  - `escalationDeadline`
  - `escalationTriggered`
  - `voteOrder`
  - `isJointVote`
  - `createdAt`
  - `decidedAt`
- Approver types:
  - `GENERAL_DIRECTOR`
  - `DEPARTMENT_CHEF`
  - `TEAM_LEADER`
  - `HR`
- Decision values:
  - `PENDING`
  - `APPROVED`
  - `REJECTED`

`LeaveRequestEvent`

- Table: `leave_request_event`
- Fields:
  - `idEvent`
  - `leaveRequest`
  - `eventType`
  - `message`
  - `createdAt`
- Event types:
  - `CREATED`
  - `APPROVER_ADDED`
  - `APPROVED_BY_USER`
  - `REJECTED_BY_USER`
  - `ESCALATED_TO_HR`
  - `FINAL_APPROVED`
  - `FINAL_REJECTED`
  - `CANCELLED`

### 12.2 Leave Repositories

`LeaveTypeRepository`

- `existsByCodeIgnoreCaseAndActiveTrue`
- `findByIdLeaveTypeAndActiveTrue`
- `findByCodeIgnoreCaseAndActiveTrue`
- `findByActiveTrue`
- Supports Specification executor.

`EmployeeLeaveBalanceRepository`

- `existsByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue`
- `findByIdBalanceAndActiveTrue`
- `findByIdEmployeeAndLeaveType_IdLeaveTypeAndYearAndActiveTrue`
- `findByActiveTrueAndLeaveType_IncrementMode`
- `findByIdEmployeeInAndYear`
- Supports Specification executor.

`LeaveRequestRepository`

- JPA repository and Specification executor.

`LeaveApprovalRepository`

- `findByLeaveRequest_IdLeaveRequest`
- `findByLeaveRequest_IdLeaveRequestAndDecision`
- `findByLeaveRequest_IdLeaveRequestAndIdApprover`
- `existsByLeaveRequest_IdLeaveRequestAndIdApprover`
- `countByLeaveRequest_IdLeaveRequestAndDecision`
- `findByIdApproverAndDecision`
- `findByDecisionAndEscalationTriggeredFalseAndEscalationDeadlineBefore`

`LeaveRequestEventRepository`

- `findByLeaveRequest_IdLeaveRequestOrderByCreatedAtAsc`

### 12.3 Leave Service Rules

`LeaveTypeServiceImpl`

- Creates leave type.
- Rejects duplicate active code.
- Updates leave type.
- Search uses Specification.
- Deactivates/reactivates with business checks.

`EmployeeLeaveBalanceServiceImpl`

- Creates balance for employee/leave type/year.
- Updates balances.
- Gets active balance by id.
- Searches balances.
- Deactivates/reactivates balances.
- Initializes balances for a new user from active leave types.
- Produces employee leave balance summaries.
- Used internally by users/roles service through `/internal/leave-balances/init-user`.

`LeaveRequestServiceImpl`

- Create leave request:
  - Validates start/end dates.
  - Blocks start date in past.
  - Requires request to be submitted at least 24 hours before leave start.
  - Loads leave type.
  - Validates half-day support:
    - Leave type must allow half-day.
    - Start and end date must be same for half-day.
    - Half-day period required.
  - Validates justification if leave type requires it.
  - Calculates number of days:
    - Half-day -> 0.5.
    - Otherwise inclusive day count.
  - Validates sufficient active balance for request year.
  - Creates request with status `PENDING` and initial step `DEPARTMENT_CHEF`.
  - Logs `CREATED`.
  - Calls workflow service to resolve approvers.
- Update:
  - Only `PENDING` requests can be updated.
  - Repeats date, 24-hour, half-day, justification, and balance validation.
- Cancel:
  - Only requester can cancel.
  - Only `PENDING` can be cancelled.
  - Sets status `CANCELLED`, step `FINISHED`, and final decision time.
- Decide:
  - Allows decisions only while request is `PENDING` or `ESCALATED_TO_HR`.
  - Verifies approver is assigned.
  - Blocks duplicate decision.
  - Saves decision/comment/decidedAt.
  - Logs approval/rejection event.
  - For joint vote and non-HR flow:
    - Waits for all joint approvals.
    - Majority approved -> final approval.
    - Majority rejected -> final rejection.
    - Tie -> escalate to HR.
  - For single approval:
    - Rejection finalizes rejected.
    - Approval finalizes approved.
- Final approval:
  - Deducts leave balance.
  - Status `APPROVED`.
  - Step `FINISHED`.
  - Logs `FINAL_APPROVED`.
  - Notifies requester.
- Final rejection:
  - Status `REJECTED`.
  - Step `FINISHED`.
  - Logs `FINAL_REJECTED`.
  - Notifies requester.
- Pending approvals:
  - Finds `PENDING` approvals by approver id.
  - Filters leave requests still pending or escalated.

`LeaveWorkflowServiceImpl`

- Resolves approvers based on requester, department, teams, and configured DG/HR departments.
- Reads requester from users/roles service by mapper id.
- Reads requester department from department service.
- If requester is department chef:
  - If requester belongs to DG department -> HR approval.
  - Otherwise -> General Director approval.
- If requester department is SUPPORT:
  - Department chef approval.
- If requester department is OPERATIONAL:
  - Gets active project teams from projects service.
  - Active project team means team status `ASSIGNED` and project status `READY`, `RUNNING`, or `ON_HOLD`.
  - If no active teams -> department chef approval.
  - If one active team:
    - If leader is requester or no leader -> department chef approval.
    - Else creates joint vote with team leader and department chef.
  - If multiple active teams:
    - Creates joint vote for department chef plus each team leader, deduplicated.
- Approval creation:
  - Skips null approver.
  - Skips duplicate approver for same request.
  - Sets escalation deadline.
  - Logs `APPROVER_ADDED`.
  - Notifies approver.
- Escalation:
  - Scheduled process finds pending approvals whose deadline passed and escalation not triggered.
  - Marks approval as escalated.
  - Logs `ESCALATED_TO_HR`.
  - Sets request status `ESCALATED_TO_HR`.
  - Creates HR approval.
  - Notifies requester.

`LeaveBalanceScheduler`

- Monthly accrual:
  - Cron: `0 1 0 1 * *`.
  - Runs at 00:01 on the first day of every month.
  - Applies monthly increment to active balances whose leave type increment mode is `MONTHLY`.
  - Skips balances before `firstAccrualDate`.
- Year-end monthly cap:
  - Cron: `0 59 23 31 12 *`.
  - Caps monthly-mode balances at leave type `maxBalance`.
- Annual grant reset:
  - Cron: `0 1 0 1 1 *`.
  - Runs on January 1 at 00:01.
  - For `YEARLY` mode balances, sets year to current year and resets used balance to zero.
- Escalation processor:
  - Cron: `0 */15 * * * *`.
  - Runs every 15 minutes.
  - Calls leave workflow escalation processing.

### 12.4 Leave Feign Clients

`UserClient`

- Target: `users-roles-service`
- Calls:
  - `GET /api/users/mapper/{id}`
  - `GET /api/users/mapper/keycloak/{keycloakId}`
  - `GET /api/users/mapper/by-department/{departmentId}`
  - `POST /api/users/mapper/batch`
  - `POST /api/users/search`

`DepartmentClient`

- Target: `department-microservice`
- Calls:
  - `GET /api/departments/{id}`
  - `GET /api/departments/code/{code}`

`ProjectClient`

- Target: `projects-microservice`
- Calls:
  - `GET /api/teams/member/{userId}`

### 12.5 Leave Endpoints

Leave types: base `/api/leave-types`

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/leave-types` | Create leave type |
| PUT | `/api/leave-types/{id}` | Update leave type |
| GET | `/api/leave-types/{id}` | Get leave type |
| POST | `/api/leave-types/search?page=&size=` | Search leave types |
| PATCH | `/api/leave-types/{id}/deactivate` | Deactivate leave type |
| PATCH | `/api/leave-types/{id}/reactivate` | Reactivate leave type |

Leave balances: base `/api/leave-balances`

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/leave-balances` | Create balance |
| PUT | `/api/leave-balances/{id}` | Update balance |
| GET | `/api/leave-balances/{id}` | Get balance |
| POST | `/api/leave-balances/search?page=&size=` | Search balances |
| PATCH | `/api/leave-balances/{id}/deactivate` | Deactivate balance |
| PATCH | `/api/leave-balances/{id}/reactivate` | Reactivate balance |
| POST | `/api/leave-balances/employees-summary?page=&size=` | Employee balance summaries |

Leave requests: base `/api/leave-requests`

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/leave-requests` | Create leave request |
| PUT | `/api/leave-requests/{id}` | Update leave request |
| GET | `/api/leave-requests/{id}` | Get leave request |
| POST | `/api/leave-requests/search?page=&size=` | Search leave requests |
| PATCH | `/api/leave-requests/{id}/cancel?idRequester=` | Cancel request |
| POST | `/api/leave-requests/{id}/decide?approverId=` | Approve/reject request |
| GET | `/api/leave-requests/pending-approvals?approverId=&page=&size=` | Pending approvals for approver |

Internal leave balances: base `/internal/leave-balances`

| Method | Path | Purpose |
|---|---|---|
| POST | `/internal/leave-balances/init-user` | Initialize leave balances for newly created user |

Gateway note:

- Gateway blocks `/internal/**`, so `/internal/leave-balances/init-user` is meant for service-to-service use, not public gateway access.

## 13. Microservice: Traceability

Module:

- Directory: `traceability-microservice`
- Service name: `traceability-microservice`
- Port: `8085`
- Database: `traceability_db`
- Main class: `TraceabilityMicroserviceApplication`
- Enabled features:
  - `@EnableDiscoveryClient`
  - `@EnableFeignClients`

Primary responsibility:

- Persist trace/audit logs.
- Search trace logs by user, service, method, endpoint, IP, status code, and time window.
- Receive trace logs from gateway/shared tracing without requiring JWT on `POST /api/traces`.

### 13.1 Trace Entity

`TraceLog`

- Table: `trace_logs`
- Fields:
  - `id`
  - `userId`
  - `username`
  - `serviceName`
  - `method`
  - `endpoint`
  - `ipAddress`
  - `statusCode`
  - `result`
  - `latency`
  - `timestamp`
- Lifecycle:
  - If timestamp is null, set to current time on persist.

### 13.2 Trace DTOs

`TraceLogRequestDTO`

- Input fields mirror trace entity.

`TraceLogResponseDTO`

- Output fields mirror trace entity plus id.

`TraceLogSearchDTO`

- Fields:
  - `username`
  - `serviceName`
  - `method`
  - `endpoint`
  - `ipAddress`
  - `statusCode`
  - `from`
  - `to`
  - `page`
  - `size`
- Date format: `yyyy-MM-dd'T'HH:mm:ss`.

`TraceLogPageResponseDTO`

- Fields:
  - `content`
  - `currentPage`
  - `totalPages`
  - `totalElements`
  - `first`
  - `last`
  - `pageSize`

### 13.3 Trace Repository And Service

`TraceLogRepository`

- JPA repository and Specification executor.
- Archive helpers:
  - `findByTimestampBefore`
  - `deleteByTimestampBefore`
- Stats:
  - `countSince(from)`

`TraceLogSpecification`

- Filters:
  - username contains, case-insensitive.
  - service contains, case-insensitive.
  - method contains, case-insensitive.
  - endpoint contains, case-insensitive.
  - IP address equals.
  - status code equals.
  - timestamp from/to.

`TraceLogServiceImpl`

- Save:
  - Maps request DTO to entity.
  - Saves log.
  - Logs summary.
- Search:
  - Uses fixed page size 25.
  - Sorts by timestamp descending.
  - Converts page to page DTO.

### 13.4 Trace Endpoints

Base: `/api/traces`

| Method | Path | Purpose | Security |
|---|---|---|---|
| POST | `/api/traces` | Save trace log | Permit all |
| POST | `/api/traces/search` | Search traces | JWT + `tracabilite:READ` equivalent shared RBAC annotation |

## 14. Cross-Service Relationships

Logical relationships across service boundaries:

| Owner service | Field | Points to | Relation type |
|---|---|---|---|
| Users/Roles | `UserMapperEntity.departmentId` | Department `id` | Logical FK |
| Users/Roles | `UserMapperEntity.keycloakId` | Keycloak user id | External identity |
| Users/Roles | `UserMapperEntity.roleMetadata` | RoleMetadata | Local JPA relation |
| Users/Roles | `UserMapperEntity.professionEntity` | Profession | Local JPA relation |
| Department | `Department.chefKeycloakId` | Keycloak user id | Logical FK |
| Projects | `ProjectDepartment.departmentId` | Department `id` | Logical FK |
| Projects | `TeamMember.userId` | Keycloak user id | Logical FK |
| Leave | `LeaveRequest.idRequester` | UserMapperEntity `id` | Logical FK |
| Leave | `LeaveRequest.idDepartment` | Department `id` | Logical FK |
| Leave | `LeaveApproval.idApprover` | UserMapperEntity `id` | Logical FK |
| Leave | `EmployeeLeaveBalance.idEmployee` | UserMapperEntity `id` | Logical FK |
| Traceability | `TraceLog.userId` | Keycloak/app user id | Logical value |

Important JPA relationships inside services:

- Module 1 -> many Permission.
- Permission many -> one Module.
- RoleMetadata 1 -> many RolePermission.
- RolePermission many -> one RoleMetadata.
- RolePermission many -> one Permission.
- RoleMetadata 1 -> many UserMapperEntity.
- Profession 1 -> many UserMapperEntity.
- Project 1 -> 1 Team.
- Project 1 -> many ProjectDepartment.
- Team 1 -> many TeamMember.
- TeamMember many -> one Team.
- TeamMember many -> one ProjectRole.
- TeamMember many -> one TeamMember supervisor.
- RoleCategory 1 -> many ProjectRole.
- LeaveType 1 -> many EmployeeLeaveBalance.
- LeaveType 1 -> many LeaveRequest.
- LeaveRequest 1 -> many LeaveApproval.
- LeaveRequest 1 -> many LeaveRequestEvent.

## 15. Main Business Workflows

### 15.1 User Creation Workflow

1. Admin calls `POST /api/users`.
2. Users/Roles service checks current user's role level.
3. Target role is loaded from `RoleMetadata`.
4. Service blocks assigning `SUPER_ADMIN` or equal/higher role level.
5. Department requirement is decided based on role name.
6. Profession is validated.
7. User is created in Keycloak.
8. Realm role is assigned in Keycloak.
9. Verification email is sent.
10. Local `user_mapper` row is synchronized.
11. Users/Roles calls Leave Request internal endpoint to initialize balances for new user.

### 15.2 Department Deactivation Workflow

1. Client calls `PATCH /api/departments/{id}/deactivate`.
2. Department service loads department.
3. If inactive, throws already inactive exception.
4. Department service calls projects service:
   - `/api/projects/internal/departments/{departmentId}/deactivation-blocked`
5. Projects service checks if department is attached to active DRAFT, READY, RUNNING, or ON_HOLD projects.
6. If blocked, department deactivation fails.
7. Otherwise `active=false`.

### 15.3 Project Readiness Workflow

1. Project starts in `DRAFT`.
2. Assigning a team and at least one operational active department makes it `READY`.
3. Removing team or departments can move it back to `DRAFT` while still in preparation status.
4. `READY` project can transition to `RUNNING`.
5. `RUNNING` can go to `ON_HOLD`, `ENDED`, or `CANCELLED`.
6. Final states cannot transition further.

### 15.4 Team Hierarchy Workflow

1. A team member is linked to a Keycloak user id and project role.
2. Supervisors are stored as self-references to another team member.
3. Supervisor must belong to same team.
4. Supervisor must have higher authority, represented by a lower hierarchy level.
5. Hierarchy save requires exactly one leader with no supervisor.
6. Cycles are rejected.

### 15.5 Leave Request Workflow

1. Employee creates leave request.
2. Service validates:
   - Dates.
   - 24-hour minimum before start.
   - Half-day rules.
   - Justification rules.
   - Sufficient balance.
3. Request is saved as `PENDING`.
4. Event `CREATED` is logged.
5. Workflow service resolves approvers:
   - Department chef.
   - Team leader plus department chef joint vote.
   - Multiple team leaders plus department chef joint vote.
   - General director.
   - HR.
6. Approval records are created with deadlines.
7. Approvers decide.
8. Single approval:
   - Approve -> final approved and balance deducted.
   - Reject -> final rejected.
9. Joint vote:
   - Wait for all joint voters.
   - Majority approve -> final approved.
   - Majority reject -> final rejected.
   - Tie -> escalated to HR.
10. Scheduled escalation:
   - Expired pending approvals escalate to HR.

### 15.6 Traceability Workflow

1. Gateway/shared tracing collects request details.
2. Gateway posts trace to `traceability-microservice` at `/api/traces`.
3. Traceability saves the record without requiring JWT.
4. Authenticated users with trace read permission can search logs.

## 16. DTO And Mapper Organization

DTO organization:

- Users/Roles:
  - `DTO/userDTO`
  - `DTO/roleDTO`
  - `DTO/rolePermissionDTO`
  - `DTO/moduleDTO`
  - `DTO/permissionDTO`
  - `DTO/professionDTO`
  - `DTO/departmentDTO`
  - `DTO/leaveDTO`
  - `DTO/rbacDTO`
- Department:
  - `dto/Department`
  - `dto/feign`
- Projects:
  - `dto/project`
  - `dto/team`
  - `dto/role`
  - `dto/external`
- Leave Request:
  - `dto/leavetype`
  - `dto/leaverequest`
  - `dto/balance`
  - `dto/approval`
  - `dto/client`
- Traceability:
  - trace request/response/search/page DTOs in `dto`

Mapper pattern:

- Projects uses MapStruct with processor configured in Maven.
- Users/Roles uses mapper classes such as:
  - `UserMapperEntityMapper`
  - `RoleMapper`
  - `PermissionMapper`
  - `ModuleMapper`
  - `ProfessionMapper`
  - `RolePermissionMapper`
- Department uses `DepartmentMapper`.
- Leave uses static/manual mappers for leave type, leave request, balance, approval.
- Traceability uses `TraceLogMapper`.

## 17. Search And Filtering

Specification classes:

- Users/Roles:
  - `UserMapperSpecification`
  - `RoleMetadataSpecification`
  - `ProfessionSpecification`
- Department:
  - `DepartmentSpecification`
- Projects:
  - `ProjectSpecification`
  - `TeamSpecification`
  - `ProjectRoleSpecification`
  - `RoleCategorySpecification`
- Leave:
  - `LeaveTypeSpecification`
  - `LeaveRequestSpecification`
  - `EmployeeLeaveBalanceSpecification`
- Traceability:
  - `TraceLogSpecification`

General pattern:

- Search endpoints usually accept request body criteria object.
- Pagination uses `page` and `size` request params.
- Sorting defaults vary:
  - Users by `lastName` ascending.
  - Departments by `name` ascending.
  - Projects/teams/roles by `createdAt` descending.
  - Leave by `createdAt` descending.
  - Trace logs by `timestamp` descending.

## 18. Exception Handling

Common pattern:

- Services define custom exceptions and `GlobalExceptionHandler`.
- Error response DTOs exist per service.
- Business exceptions are thrown for domain validation.

Department exceptions include:

- `DepartmentNotFoundException`
- `DepartmentCodeAlreadyExistsException`
- `DepartmentAlreadyActiveException`
- `DepartmentAlreadyInactiveException`
- `DepartmentAssignedToActiveProjectException`
- `DepartmentUserNotFoundException`

Projects exceptions include:

- `BadRequestException`
- `InvalidStateException`
- `ResourceNotFoundException`
- `GlobalExceptionHandler`
- `ErrorResponse`

Leave exceptions include:

- `BusinessException`
- `ResourceNotFoundException`
- `GlobalExceptionHandler`
- `ErrorResponse`

Users/Roles exceptions include:

- `ForbiddenException`
- `GlobalExceptionHandler`
- `ApiErrorResponse`

## 19. Tests

Each service has a generated Spring Boot application test class:

- `eurekaserver/.../EurekaserverApplicationTests.java`
- `gatewayserver/.../GatewayserverApplicationTests.java`
- `users-roles-microservice/.../UsersRolesMicroserviceApplicationTests.java`
- `Department-microservice/.../DepartmentMicroserviceApplicationTests.java`
- `projects-microservice/.../ProjectsMicroserviceApplicationTests.java`
- `LeaveRequest-microservice/.../LeaveRequestMicroserviceApplicationTests.java`
- `traceability-microservice/.../TraceabilityMicroserviceApplicationTests.java`

Observed test coverage:

- Tests appear to be default context-load tests.
- No deep unit/integration test suite was observed during file inspection.

## 20. Important Observations And Risks

Secrets in source/config:

- Keycloak client secret is in code.
- Supabase service role key is in YAML.
- Database password is in YAML.
- Recommendation: move to environment variables or a secret manager and rotate existing exposed values.

Spring version mismatch:

- Users/Roles, Department, Projects use Spring Boot 3.3.2.
- Traceability uses Spring Boot 3.4.4.
- Gateway/Eureka use Spring Boot 4.0.3.
- Leave Request uses Spring Boot 4.0.6.
- Spring Cloud versions also vary by module.
- Recommendation: align versions where possible to reduce dependency/runtime surprises.

Internal endpoint exposure:

- Gateway blocks `/internal/**`.
- Some internal-style endpoints are under `/api/.../internal/...`, for example projects department deactivation check.
- That route can pass through gateway because it matches `/api/projects/**`.
- Recommendation: decide whether `/api/**/internal/**` should also be blocked or protected by service-only authentication.

Feign endpoint mismatch:

- Projects `DepartmentClient` calls `/api/departments/users/batch`.
- Department controller exposes `/api/departments/department-users/batch`.
- Recommendation: align client/controller path.

RBAC gaps:

- Users/Roles, Department, Projects, Traceability have method-level RBAC on many endpoints.
- Leave Request controllers currently do not show method-level `@RequirePermission` annotations.
- Some mapper/internal lookup endpoints are JWT-only, not RBAC-protected.
- Recommendation: classify public, authenticated, RBAC, and service-only endpoints explicitly.

Trace save endpoint:

- `POST /api/traces` is intentionally permit-all.
- This is useful for tracing but can be abused if exposed publicly.
- Recommendation: protect by internal network, gateway-only source, service token, or rate limiting.

Service-to-service auth:

- Feign interceptors forward caller JWT when a request exists.
- Scheduled jobs and async flows may not have an HTTP request/token.
- Some interceptors log warnings when no token exists.
- Recommendation: use client credentials/service tokens for background service-to-service calls.

Database schema:

- Hibernate `ddl-auto: update` is convenient for local development.
- Recommendation: use migrations such as Flyway or Liquibase for production.

## 21. Quick Startup Order

Recommended local order:

1. PostgreSQL running with databases:
   - `users_roles_db`
   - `department_db`
   - `projects_db`
   - `leave_request_db`
   - `traceability_db`
2. Keycloak running at `http://localhost:8080` with realm `pfe-realm`.
3. Eureka server on port `8761`.
4. Business services:
   - users/roles on `8082`
   - department on `8083`
   - projects on `8084`
   - traceability on `8085`
   - leave request on `8086`
5. Gateway on `8888`.
6. Frontend on `http://localhost:4200`.

## 22. File Inventory By Module

Eureka:

- Application: `EurekaserverApplication.java`
- Config: `application.yml`
- POM: `eurekaserver/pom.xml`

Gateway:

- Application: `GatewayserverApplication.java`
- Routes: `RouteConfig.java`
- Security: `SecurityConfig.java`
- Config: `application.yml`
- POM: `gatewayserver/pom.xml`

Users/Roles:

- Application: `UsersRolesMicroserviceApplication.java`
- Config:
  - `KeycloakConfig.java`
  - `SupabaseProperties.java`
  - `WebClientConfig.java`
- Controllers:
  - `UserController.java`
  - `RoleController.java`
  - `RolePermissionController.java`
  - `ModuleController.java`
  - `PermissionController.java`
  - `ProfessionController.java`
  - `RbacController.java`
  - `TestController.java`
- Entities:
  - `UserMapperEntity.java`
  - `RoleMetadata.java`
  - `RolePermission.java`
  - `Module.java`
  - `Permission.java`
  - `PermissionAction.java`
  - `Profession.java`
- Repositories:
  - `UserMapperRepository.java`
  - `RoleMetadataRepository.java`
  - `RolePermissionRepository.java`
  - `ModuleRepository.java`
  - `PermissionRepository.java`
  - `ProfessionRepository.java`
- Services:
  - User, Role, RolePermission, Module, Permission, Profession, RBAC services.
  - `SupabaseStorageService.java`
- Security:
  - `SecurityConfig.java`
  - `JwtUtils.java`
  - RBAC annotation/aspect.
- Feign:
  - `DepartmentClient.java`
  - `LeaveBalanceClient.java`
  - `FeignClientInterceptor.java`

Department:

- Application: `DepartmentMicroserviceApplication.java`
- Controller: `DepartmentController.java`
- Entities:
  - `Department.java`
  - `DepartmentType.java`
- Repository: `DepartmentRepository.java`
- Service: `DepartmentService`, `DepartmentServiceImpl`
- Mapper: `DepartmentMapper.java`
- Specification: `DepartmentSpecification.java`
- Feign:
  - `UserMapperClient.java`
  - `ProjectClient.java`
  - `FeignClientInterceptor.java`
- Security:
  - `SecurityConfig.java`
  - `JwtUtils.java`
- Exceptions:
  - Department-specific exception classes and global handler.

Projects:

- Application: `ProjectsMicroserviceApplication.java`
- Controllers:
  - `ProjectController.java`
  - `TeamController.java`
  - `ProjectRoleController.java`
  - `RoleCategoryController.java`
- Entities:
  - `BaseEntity.java`
  - Project entities.
  - Team entities.
  - Role entities.
- Repositories:
  - Project repositories.
  - Team repositories.
  - Role repositories.
- Services:
  - Project service.
  - Team service.
  - Project role service.
  - Role category service.
  - Validation helpers.
- Mappers:
  - Project, team, team member, project role, role category mappers.
- Clients:
  - `DepartmentClient.java`
  - `UserClient.java`
- Config:
  - `OpenFeignConfig.java`
  - `FeignClientInterceptor.java`
- Security:
  - `SecurityConfig.java`
  - `JwtUtils.java`

Leave Request:

- Application: `LeaveRequestMicroserviceApplication.java`
- Controllers:
  - `LeaveTypeController.java`
  - `EmployeeLeaveBalanceController.java`
  - `LeaveRequestController.java`
  - `InternalLeaveBalanceController.java`
- Entities:
  - `LeaveType.java`
  - `EmployeeLeaveBalance.java`
  - `LeaveRequest.java`
  - `LeaveApproval.java`
  - `LeaveRequestEvent.java`
- Enums:
  - Leave unit, increment mode, gender restriction, status, step, event, approval decision, approver type, half-day period, balance source.
- Repositories:
  - Leave type, balance, request, approval, event repositories.
- Services:
  - Leave type service.
  - Balance service.
  - Leave request service.
  - Workflow service.
  - Event service.
  - Notification service.
- Scheduler:
  - `LeaveBalanceScheduler.java`
- Clients:
  - `UserClient.java`
  - `DepartmentClient.java`
  - `ProjectClient.java`
- Config:
  - `LeaveWorkflowProperties.java`
  - `FeignClientInterceptor.java`

Traceability:

- Application: `TraceabilityMicroserviceApplication.java`
- Controller: `TraceLogController.java`
- Entity: `TraceLog.java`
- DTOs:
  - request, response, search, page response.
- Repository:
  - `TraceLogRepository.java`
  - `TraceLogSpecification.java`
- Service:
  - `TraceLogService.java`
  - `TraceLogServiceImpl.java`
- Mapper:
  - `TraceLogMapper.java`
- Security:
  - `SecurityConfig.java`

## 23. Final Mental Model

This backend is a service-discovered Spring microservice system. Gateway handles public ingress and JWT validation, Eureka handles service lookup, and each domain service owns its own database. Cross-service relations are intentionally logical rather than foreign keys across databases.

Users/Roles is the identity and authorization center. Department owns department metadata. Projects owns project/team hierarchy and operational assignments. Leave Request depends on all three to decide who approves leave and when balances should be deducted. Traceability receives audit logs from the gateway and provides searchable operational history.
