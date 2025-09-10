# Enterprise Task Manager

A modern Java web application built with JSF 2.2 and ICEfaces for task management and team collaboration.

## Features

- **Task Management**: Create, edit, delete, and track tasks with priorities and due dates
- **User Management**: User authentication and role-based access control
- **Real-time UI**: Interactive data tables with inline editing capabilities
- **Task Assignment**: Assign tasks to team members with user selection
- **Status Tracking**: Visual indicators for task completion status
- **Responsive Design**: Clean, modern interface with ICEfaces components

## Technology Stack

- **Frontend**: JSF 2.2, ICEfaces 4.3, HTML5, CSS3
- **Backend**: Java 8+, Maven
- **Persistence**: JPA/Hibernate with H2 Database
- **Validation**: Bean Validation (JSR-303)
- **Server**: Jetty Maven Plugin
- **Build Tool**: Apache Maven

## Quick Start

### Prerequisites

- Java 8 or higher
- Apache Maven 3.6+

### Running the Application

1. Clone the repository:
   ```bash
   git clone <repository-url>
   cd enterprise-task-manager
   ```

2. Build and run:
   ```bash
   mvn clean compile
   mvn org.eclipse.jetty:jetty-maven-plugin:9.4.53.v20231009:run
   ```

3. Access the application:
   ```
   http://localhost:3000
   ```

### Default Users

The application comes with pre-configured user accounts for immediate use:
- System Administrator: `admin` / `admin123`
- Project Manager: `manager` / `manager123`  
- Regular Users: `user1` / `user123`, `user2` / `user123`

## Project Structure

```
src/
├── main/
│   ├── java/
│   │   └── com/example/
│   │       ├── entity/          # JPA entities
│   │       ├── service/         # Business logic
│   │       └── bean/            # JSF managed beans
│   ├── resources/
│   │   └── META-INF/           # JPA configuration
│   └── webapp/
│       ├── WEB-INF/            # Web configuration
│       └── *.xhtml             # JSF pages
└── test/                       # Unit tests
```

## Configuration

The application uses H2 in-memory database by default. Database configuration can be modified in `src/main/resources/META-INF/persistence.xml`.

## Contributing

1. Fork the repository
2. Create a feature branch
3. Commit your changes
4. Push to the branch
5. Create a Pull Request

## License

This project is licensed under the MIT License - see the LICENSE file for details.