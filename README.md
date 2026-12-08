# Employee Management System – Backend

A RESTful backend application built with **Java and Spring Boot** to manage employees and departments. The application provides CRUD operations, handles employee-department relationships, validates incoming requests, and persists data in a MySQL database.

This backend is part of a full-stack Employee Management System, with a separate frontend built using React and TypeScript.

## Technologies

| Technology | Purpose |
|---|---|
| Java 17 | Programming language |
| Spring Boot 4.1.0 | Backend application framework |
| Spring Web MVC | REST API development |
| Spring Security | Stateless API authentication and role-based authorization |
| JJWT | JSON Web Token creation and validation |
| Spring Data JPA | Database access and persistence |
| Hibernate | ORM implementation |
| MySQL | Relational database |
| Jakarta Bean Validation | Request data validation |
| Maven | Dependency and project management |
| Postman | API testing |

## Features

- **Employee Management:** Create, retrieve, update, and delete employee records.
- **Department Management:** Create, retrieve, update, and delete departments.
- **Employee-Department Relationship:** Associate each employee with a department.
- **Filtering by Department:** Retrieve employees belonging to a specific department.
- **Authentication:** Register and log in with username and password; receive a signed JWT for protected API requests.
- **Authorization:** Require authentication for employee and department endpoints, with an `ADMIN` role rule for `/api/admin/**`.
- **Password Security:** Hash user passwords with BCrypt rather than storing plaintext passwords.
- **CORS:** Allow browser requests from the configured frontend origin, including bearer-token authorization headers.
- **Data Validation:** Validate incoming requests using Jakarta Bean Validation.
- **DTO Mapping:** Separate API data transfer objects from database entities.
- **Exception Handling:** Handle missing resources and database integrity conflicts.
- **RESTful API:** Expose HTTP endpoints that communicate using JSON.

## Architecture

The application follows a layered architecture to separate responsibilities and make the code easier to maintain.

```text
src/main/java/me/employeemanagementsystem/
│
├── controller/
│   ├── AuthController.java
│   ├── DepartmentController.java
│   ├── EmployeeController.java
│   └── TestController.java
│
├── dto/
│   ├── AuthResponse.java
│   ├── DepartmentDto.java
│   ├── EmployeeDto.java
│   ├── LoginRequest.java
│   └── RegisterRequest.java
│
├── entity/
│   ├── Department.java
│   ├── Employee.java
│   ├── Role.java
│   └── User.java
│
├── exception/
│   ├── DuplicateResourceException.java
│   ├── GlobalExceptionHandler.java
│   └── ResourceNotFoundException.java
│
├── config/
│   ├── CorsConfig.java
│   └── SecurityConfig.java
│
├── mapper/
│   ├── DepartmentMapper.java
│   └── EmployeeMapper.java
│
├── repository/
│   ├── DepartmentRepository.java
│   ├── EmployeeRepository.java
│   └── UserRepository.java
│
├── security/
│   ├── JwtAuthenticationFilter.java
│   └── JwtService.java
│
├── service/
│   ├── DepartmentService.java
│   ├── EmployeeService.java
│   └── impl/
│       ├── DepartmentServiceImpl.java
│       ├── EmployeeServiceImpl.java
│       └── CustomUserDetailsService.java
│
└── EmployeeManagementSystemApplication.java
```

### Layer responsibilities

- **Controller:** Defines REST endpoints, receives HTTP requests, and returns HTTP responses.
- **Service:** Handles application logic, including resource lookups and employee-department assignments.
- **Repository:** Uses Spring Data JPA to interact with the database.
- **Entity:** Represents the database tables and their relationships.
- **DTO:** Defines the data exchanged between the frontend and backend.
- **Mapper:** Converts entities into DTOs and vice versa.
- **Exception:** Handles application errors, including missing resources and database integrity violations.
- **Security:** `SecurityConfig` defines public and protected routes, stateless sessions, password hashing, CORS integration, and role rules. `JwtAuthenticationFilter` validates bearer tokens, while `JwtService` creates and verifies JWTs.
- **Authentication service:** `CustomUserDetailsService` loads persisted users for Spring Security; `AuthController` exposes registration and login.

## Database Design

The application uses `Department` and `Employee` for organization data, plus a `User` entity for authentication and authorization.

A department can have multiple employees, while each employee must belong to one department. This relationship is implemented using JPA's `@ManyToOne` mapping.

```mermaid
erDiagram
    DEPARTMENT ||--o{ EMPLOYEE : contains

    DEPARTMENT {
        Long id PK
        String name
        String description
    }

    EMPLOYEE {
        Long id PK
        String firstName
        String lastName
        String email UK
        Long department_id FK
        String status
        String position
    }

    USER {
        Long id PK
        String username UK
        String password "BCrypt hash"
        String role
    }
```

`User` accounts are stored separately from employee records. Public registration creates accounts with the `USER` role; the API does not currently provide an admin-user management endpoint.

### Department

| Field | Description |
|---|---|
| id | Unique department identifier |
| name | Department name (required and unique) |
| description | Optional department description |

### Employee

| Field | Description |
|---|---|
| id | Unique employee identifier |
| firstName | Employee's first name |
| lastName | Employee's last name |
| email | Employee's unique email address |
| departmentId | ID of the employee's department |
| status | Employee status |
| position | Employee job position |

## API Endpoints

The API is available locally at `http://localhost:8080`.

### Authentication

Registration and login are public. Public registration always assigns the `USER` role.

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/auth/register` | Register a user and receive an access token |
| POST | `/api/auth/login` | Verify credentials and receive an access token |

Both endpoints accept a JSON body containing `username` and `password`:

```json
{
  "username": "jane",
  "password": "your-password"
}
```

On success, the response contains a JWT:

```json
{
  "token": "<access-token>"
}
```

Both authentication endpoints return **200 OK** on success. Registration with an existing username returns **400 Bad Request**.

All employee and department endpoints require the token in the `Authorization` header:

```http
Authorization: Bearer <access-token>
```

Tokens expire after one hour. JWTs are signed, not encrypted; do not put passwords or other sensitive information in token claims. The security configuration restricts `/api/admin/**` to users with the `ADMIN` role, although no admin endpoints are currently implemented.

Protected requests without valid authentication receive **401 Unauthorized**. A logged-in user without the required role receives **403 Forbidden**.

### Department Endpoints

Base path: `/api/departments`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/departments` | Create a department |
| GET | `/api/departments` | Retrieve all departments |
| GET | `/api/departments/{id}` | Retrieve a department by ID |
| PUT | `/api/departments/{id}` | Update a department |
| DELETE | `/api/departments/{id}` | Delete a department |

### Employee Endpoints

Base path: `/api/employees`

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/employees` | Create an employee |
| GET | `/api/employees` | Retrieve all employees |
| GET | `/api/employees/{id}` | Retrieve an employee by ID |
| GET | `/api/employees/department/{departmentId}` | Retrieve employees by department |
| PUT | `/api/employees/{id}` | Update an employee |
| DELETE | `/api/employees/{id}` | Delete an employee |

### Connection Test

| Method | Endpoint | Description |
|---|---|---|
| GET | `/api/test-connection` | Verify that the backend API is responding |

Example response:

```json
{
  "message": "Connection Successful!"
}
```

## Example Requests

The API accepts and returns JSON data.

### Create a Department

**POST** `/api/departments`

```json
{
  "name": "Engineering",
  "description": "Software development and technical operations"
}
```

### Create an Employee

**POST** `/api/employees`

```json
{
  "firstName": "Jane",
  "lastName": "Doe",
  "email": "jane.doe@company.com",
  "departmentId": 1000,
  "status": "Active",
  "position": "Software Developer"
}
```

The `departmentId` must correspond to an existing department.

## Validation and Exception Handling

Incoming requests are validated using Jakarta Bean Validation annotations.

Some of the implemented validation rules include:

- Department names are required and must contain between 2 and 50 characters.
- Employee first and last names are required and must contain between 2 and 50 characters.
- Employee emails must contain a valid email format.
- Employee department IDs, status, and position are required.
- Employee status and position must contain between 2 and 50 characters.
- Department descriptions have a maximum length of 255 characters.

The application also includes exception handling for common situations:

- **404 Not Found:** Returned when an employee, department, or requested resource does not exist.
- **409 Conflict:** Returned when a department cannot be deleted because employees are still associated with it.

## Getting Started

Follow these steps to run the backend locally.

### Prerequisites

Make sure you have installed:

- Java 17 or later.
- MySQL 8 or a compatible MySQL installation.
- Git.
- An IDE such as IntelliJ IDEA (optional).
- Postman (optional, for API testing).

### 1. Clone the Repository

```bash
git clone https://github.com/JandierR/employee-management-system.git
```

Navigate into the project directory:

```bash
cd Employee-management-system
```


### 2. Create the MySQL Database

Open MySQL and execute:

```sql
CREATE DATABASE employee_db;
```

The application uses this database to store employee and department information.

### 3. Configure Database Credentials

Open `src/main/resources/application.properties`.

Configure the database connection and JWT signing key using environment variables. Set these in your shell or IDE run configuration; do not put real secrets in source files or commit them:

```properties
spring.application.name=Employee-management-system

spring.datasource.url=${DB_URL}
spring.datasource.username=${DB_USER}
spring.datasource.password=${DB_PASSWORD}

spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true

jwt.secret=${JWT_SECRET}
jwt.expiration=3600000
```

Set the following environment variables before running the application:

- `DB_URL`: Your JDBC URL, for example `jdbc:mysql://localhost:3306/employee_db`.
- `DB_USER`: Your MySQL username.
- `DB_PASSWORD`: Your MySQL password.
- `JWT_SECRET`: A strong Base64-encoded random key with at least 32 bytes before encoding.
- `FRONTEND_URL` (optional): The allowed frontend origin for CORS; defaults to `http://localhost:5173`.

The application has no fallback JWT signing key and will fail to start if `JWT_SECRET` is missing. Generate a distinct value for each environment and store it in that environment's secret manager or local environment variables. The test profile uses an isolated H2 database and a test-only signing key.

The `spring.jpa.hibernate.ddl-auto=update` setting allows Hibernate to update the database schema based on the entity mappings. It is intended for development environments.

### 4. Run the Application

You can start the application using the Maven wrapper.

**Windows:**

```bash
mvnw.cmd spring-boot:run
```

**Linux / macOS:**

```bash
./mvnw spring-boot:run
```

Alternatively, if Maven is installed:

```bash
mvn spring-boot:run
```

Once the application starts successfully, the API will be available at:

`http://localhost:8080`

## API Testing

The REST endpoints can be tested using Postman or another API client.

You can test the main operations, including:

- Creating and retrieving departments.
- Creating employees and assigning them to departments.
- Updating employee and department information.
- Filtering employees by department.
- Deleting records.
- Checking the backend connection.

The project includes controller, service, repository, CRUD integration, and JWT security tests, including token rejection, CORS preflight, and role authorization coverage.

## Frontend Integration

This backend is designed to work with a separate frontend application built with React and TypeScript.

The frontend communicates with the REST API through HTTP requests using Axios. The backend processes those requests, applies the application logic, and interacts with MySQL through Spring Data JPA.

**Frontend Repository:**  
[Employee Management System – Frontend](https://github.com/JandierR/employee-management-system-frontend)

Cross-origin requests are allowed from the origin configured by `FRONTEND_URL` (default: `http://localhost:5173`). CORS permits the `Authorization` header used to send bearer tokens.

## Author

**Jandier R.**

[GitHub Profile](https://github.com/JandierR)
