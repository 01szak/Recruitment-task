package com.example.demo.exception;

import org.springframework.http.HttpStatusCode;

public class GithubResponseException extends RuntimeException {

    public static final String messageTemplate =
                "Error while sending a request to Github api. Server responded with: Response: \n%s\nRequest sent: %s";


    private HttpStatusCode statusCode;
    private String request;
    private String response;

    public GithubResponseException(
            HttpStatusCode statusCode,
            String requestUri,
            String responseMessage
    ) {
        this.statusCode = statusCode;
        this.request = requestUri;
        this.response = responseMessage;
    }

    public HttpStatusCode getStatusCode() {
        return statusCode;
    }

    public String getRequest() {
        return request;
    }

    public String getResponse() {
        return response;
    }

    @Override
    public String getMessage() {
        return String.format(messageTemplate,statusCode, request, response);
    }
}
