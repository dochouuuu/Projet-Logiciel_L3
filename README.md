# Image Management and Retrieval System

This project is a **client-server** application designed to:

- store images,
- manage image metadata (name, dimensions),
- associate keywords with images,
- search for images using histogram similarity or multiple filtering criteria.

The project is composed of two parts:

- a **Java / Spring Boot backend** connected to a PostgreSQL database,
- a **Vue.js frontend** used to interact with the image collection.

---

# Authors

- **Sahar Aabo-Aljaloo**
- **Tran Minh Chau Do**
- **Lea Drion**

Project developed as part of the _Software Development Project_ course (3rd year Computer Science, University of Bordeaux).

---

## Server Compatibility

The server was developed using:

- **Java JDK 21**
- **Spring Boot 3.5.x**
- **Spring JDBC**
- **PostgreSQL**

### Tested Operating Systems

- Windows 11
- Ubuntu 22.04

---

## Client Compatibility

The client side was developed using:

- **TypeScript**
- **Vue.js 3.x**

### Tested Browsers

- Google Chrome (version 120+)
- Firefox (version 120+)

---

# Running the Project

The backend and frontend can be launched separately or together.

## Backend

```bash
cd backend/
source java21.env
mvn clean compile
mvn spring-boot:run
```

Once started, the backend server is available at: http://localhost:8080

## Frontend

```bash
cd frontend/
export PATH=/opt/users/Node.js/bin:$PATH
npm run dev
```

The frontend client is available at: http://localhost:5173

## Run the Full Application

It is also possible to launch the entire application at once from the project root:

```bash
source java21.env
export PATH=/opt/users/Node.js/bin:$PATH
mvn clean install
mvn --projects backend spring-boot:run
```

This command compiles the project and starts the backend server, which then serves the application.

The project will then be accessible at: http://localhost:8080

If you encounter errors related to unit tests during startup, you can force execution by skipping tests using the `-DskipTests` option:

```bash
mvn --projects backend spring-boot:run -DskipTests
```

Alternatively, you can disable only the `BackendApplicationTests.java` test by adding the following two lines:

```java
import org.junit.jupiter.api.Disabled;
```

and above `@SpringBootTest`:

```java
@Disabled("Prevents the context from loading and blocking other tests")
```

---

## Running the Tests

Due to network file system caching, it is strongly recommended to clean generated files before running tests:

```bash
# Remove previously copied frontend files from the backend
rm -rf backend/src/main/resources/public/*
mvn clean
mvn test
```

If you have already compiled or run tests and want to restart the server, remember to clean the files with:

```bash
rm -rf backend/src/main/resources/public/*
```

before launching again.
