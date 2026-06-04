# GitHub Repo Proxy

A lightweight Spring Boot application that acts as a proxy to the GitHub API, providing a filtered list of a user's non-fork repositories along with their branches and the latest commit SHA for each.

## Requirements
- Java 25
- Spring Boot 4.0.1
- Gradle

## API Endpoint
`GET /repo/{username}`

### Response Format
```json
[
  {
    "repositoryName": "string",
    "ownerLogin": "string",
    "branches": [
      {
        "name": "string",
        "sha": "string"
      }
    ]
  }
]
```

## Running the application
```bash
./gradlew bootRun
```

## Testing
The project includes integration tests using WireMock.
```bash
./gradlew test
```
