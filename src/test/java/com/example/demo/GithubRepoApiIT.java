package com.example.demo;

import com.github.tomakehurst.wiremock.junit5.WireMockTest;
import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;

import static com.example.demo.service.GithubConstant.GET_BRANCHES_PATH;
import static com.example.demo.service.GithubConstant.GET_REPOS_PATH;
import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@WireMockTest(httpPort = 8081)
class GithubRepoApiIT {

    @LocalServerPort
    private int port;

    @Autowired
    private RestClient restClient;

    private static final String OWNER_LOGIN = "octocat";
    private static final String REPO_NAME = "Hello-World";
    private static final String FORK_REPO_NAME = "Fork-World";

    private static final String GITHUB_REPOS_RESPONSE =
              """
              [
                {
                 "name": "Hello-World",
                 "owner": { "login": "octocat" },
                 "fork": false
                },
                {
                 "name": "Fork-World",
                 "owner": { "login": "octocat" },
                 "fork": true
                }
              ]
            """;

    private static final String GITHUB_BRANCH_RESPONSE =
            """
            [
              {
                "name": "master",
                "commit": { "sha": "c5b97d5ae6c19d5c5df71a34c7fbeeda2479ccbc" }
              }
            ]
            """;
    private static final String GITHUB_EMPTY_RESPONSE = "[]";

    private static final String GITHUB_NO_REPOS_RESPONSE = "[{}]";

    private static final String EXPECTED_SUCCESS_RESPONSE =
            """
            [
                {
                    "repositoryName": "Hello-World",
                    "ownerLogin": "octocat",
                    "branches": [
                        {
                            "name": "master",
                            "commit": {
                                "sha": "c5b97d5ae6c19d5c5df71a34c7fbeeda2479ccbc"
                            }
                        }
                    ]
                }
            ]
            """;

    private static final String EXPECTED_ERROR_JSON =
        """
        {
          "status": "404 NOT_FOUND",
          "message": "Error while sending a request to Github api. Server responded with: Response: \\n404 NOT_FOUND\\nRequest sent: GET http://localhost:8081/users/nonexistent/repos"
        }
        """;

    @Test
    void shouldReturnOnlyNonForkReposWithBranches() throws Exception {
        stubFor(get(urlPathEqualTo(GET_REPOS_PATH.getValue(OWNER_LOGIN)))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withStatus(200)
                        .withBody(GITHUB_REPOS_RESPONSE)));

        stubFor(get(urlPathEqualTo(GET_BRANCHES_PATH.getValue(OWNER_LOGIN, REPO_NAME)))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withStatus(200)
                        .withBody(GITHUB_BRANCH_RESPONSE)));
        
        stubFor(get(urlPathEqualTo(GET_BRANCHES_PATH.getValue(OWNER_LOGIN, FORK_REPO_NAME)))
                .willReturn(aResponse().withStatus(404)));

        var response = restClient.get()
                .uri("http://localhost:" + port + "/repo/" + OWNER_LOGIN)
                .retrieve()
                .toEntity(String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JSONAssert.assertEquals(EXPECTED_SUCCESS_RESPONSE, response.getBody(), false);
    }

    @Test
    void shouldReturn404WhenUserNotFound() throws Exception {
        var username = "nonexistent";
        stubFor(get(urlPathEqualTo(GET_REPOS_PATH.getValue(username)))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withHeader("Content-Type", "application/json")
                        .withBody(EXPECTED_ERROR_JSON)));

        var response = restClient.get()
                .uri("http://localhost:" + port + "/repo/" + username)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {})
                .toEntity(String.class);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        JSONAssert.assertEquals(EXPECTED_ERROR_JSON, response.getBody(), false);
    }

    @Test
    void shouldReturn404WhenEmptyBody() throws Exception {
        var username = "nonexistent";
        stubFor(get(urlPathEqualTo(GET_REPOS_PATH.getValue(username)))
                .willReturn(aResponse()
                        .withStatus(404)
                        .withHeader("Content-Type", "application/json")
                        .withBody(GITHUB_EMPTY_RESPONSE)));

        var response = restClient.get()
                .uri("http://localhost:" + port + "/repo/" + username)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (req, resp) -> {})
                .toEntity(String.class);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        JSONAssert.assertEquals(EXPECTED_ERROR_JSON, response.getBody(), false);
    }

    @Test
    void shouldReturnEmptyListWhenNoReposAreReturned() throws Exception {
        stubFor(get(urlPathEqualTo(GET_REPOS_PATH.getValue(OWNER_LOGIN)))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody(GITHUB_NO_REPOS_RESPONSE)));

        var response = restClient.get()
                .uri("http://localhost:" + port + "/repo/" + OWNER_LOGIN)
                .retrieve()
                .toEntity(String.class);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        JSONAssert.assertEquals("[]", response.getBody(), false);
    }
}
