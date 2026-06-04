package com.example.demo.service;

import com.example.demo.exception.GithubResponseException;
import com.example.demo.model.ApiResponse;
import com.example.demo.model.BranchDTO;
import com.example.demo.model.GithubRepoDTO;
import com.example.demo.model.UsersGithubRepoDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;

import static com.example.demo.service.GithubConstant.*;

@Service
public final class GithubRepoServiceImpl implements GithubRepoService {

    @Value("${github.base-url}")
    private String baseUrl;

    private final RestClient restClient;
    private final ExecutorService virtualExecutor;

    public GithubRepoServiceImpl(RestClient restClient, ExecutorService virtualExecutor) {
        this.restClient = restClient;
        this.virtualExecutor = virtualExecutor;
    }

    @Override
    public List<UsersGithubRepoDTO> getUsersGithubRepositories(final String username) {
        var repos = getGetReposFromApi(username);

        var unForkedRepos = repos.stream().filter(r -> r.fork() != null && !r.fork()).toList();
        
        return unForkedRepos.isEmpty() ? List.of() : insertBranchesToRepos(username, unForkedRepos);
    }

    private List<GithubRepoDTO> getGetReposFromApi(String username) {
        final var getRepoUri = UriComponentsBuilder
                .fromUriString(baseUrl)
                .path(GET_REPOS_PATH.getValue(username))
                .toUriString();
        final var result = callApi(getRepoUri, new ParameterizedTypeReference<List<GithubRepoDTO>>(){});

        throwExceptionIfBodyIsNull(result, getRepoUri);

        return result.body();
    }

    private List<UsersGithubRepoDTO> insertBranchesToRepos(
            final String username,
            final List<GithubRepoDTO> repos
    ) {
        var futureUsersGithubRepos = repos.stream().map(r ->
                CompletableFuture.supplyAsync(() ->
                        getBranchesFromApi(username, r), virtualExecutor)
        ).toList();

        return futureUsersGithubRepos.stream().map(CompletableFuture::join).toList();
    }

    private UsersGithubRepoDTO getBranchesFromApi(String username, GithubRepoDTO r) {
        final var getBranchUri = UriComponentsBuilder
                .fromUriString(baseUrl)
                .path(GET_BRANCHES_PATH.getValue(username, r.name()))
                .toUriString();

        final var apiResponse = callApi(getBranchUri, new ParameterizedTypeReference<List<BranchDTO>>(){});

        throwExceptionIfBodyIsNull(apiResponse, getBranchUri);

        return new UsersGithubRepoDTO(r.name(), r.owner().login(), apiResponse.body());
    }

    private void throwExceptionIfBodyIsNull(ApiResponse<?> apiResponse, String getRepoUri) {
        if (apiResponse.body() == null) {
            throw new GithubResponseException(apiResponse.statusCode(), getRepoUri, apiResponse.responseMessage());
        }
    }

    private <T> ApiResponse<T> callApi(final String uri, final ParameterizedTypeReference<T> ptr) {
        var apiResponse = restClient
                .get()
                .uri(uri)
                .accept(MediaType.parseMediaType(ACCEPT_HEADER.getValue()))
                .retrieve()
                .onStatus(HttpStatusCode::isError, (request, response) -> {
                    String errorMessage = new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
                    String requestUri = request.getMethod() + " " + request.getURI();
                    throw new GithubResponseException(response.getStatusCode(), requestUri, errorMessage);
                })
                .toEntity(ptr);

        return new ApiResponse<T>(apiResponse.getStatusCode(), apiResponse.getBody(), null);
    }

}
