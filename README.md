# Expense Tracker REST API

A RESTful Expense Tracker backend built with Spring Boot, MySQL, Spring Data JPA and Swagger.

## Features

- Add a new expense
- View all expenses
- Update an expense
- Delete an expense
- MySQL database integration
- Interactive API documentation using Swagger

## Tech Stack

- Java 21
- Spring Boot
- Spring Data JPA
- MySQL
- Maven
- Swagger (OpenAPI)

## API Endpoints

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | /expenses | Get all expenses |
| POST | /expenses | Add expense |
| PUT | /expenses/{id} | Update expense |
| DELETE | /expenses/{id} | Delete expense |

## Run the project

1. Clone the repository
2. Configure MySQL in `application.properties`
3. Run the application
4. Open Swagger:

http://localhost:8080/swagger-ui/index.html

## Author

Arghya Bose
