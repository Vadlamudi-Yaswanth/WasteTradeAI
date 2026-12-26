package com.example.SARVAM_AI_HACK.ai;

import com.example.SARVAM_AI_HACK.exception.DomainException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.ObjectMapper;

import java.net.SocketTimeoutException;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class SarvamClientTest {

    private SarvamClient clientWithMockRestClient(RestClient restClient) {
        SarvamProperties props = new SarvamProperties(
                "test-key", "https://api.sarvam.ai", 1000, 1000, "saaras:v4", "mayura:v1", "sarvam-105b"
        );
        SarvamClient client = new SarvamClient(props, new ObjectMapper());
        ReflectionTestUtils.setField(client, "restClient", restClient);
        return client;
    }

    @Test
    void wrappedSocketTimeoutInRestClientExceptionMapsTo504AiTimeout() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.header(anyString(), anyString())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.body(any(Map.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(String.class)).thenThrow(
                new RestClientException("Error while extracting response", new SocketTimeoutException("Read timed out"))
        );

        SarvamClient client = clientWithMockRestClient(restClient);

        assertThatThrownBy(() -> client.completeChat("system", "hi", 64))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    assertThat(de.getStatus()).isEqualTo(HttpStatus.GATEWAY_TIMEOUT);
                    assertThat(de.getCode()).isEqualTo("AI_TIMEOUT");
                });
    }

    @Test
    void nonTimeoutRestClientExceptionMapsTo502AiProviderError() {
        RestClient restClient = mock(RestClient.class);
        RestClient.RequestBodyUriSpec uriSpec = mock(RestClient.RequestBodyUriSpec.class);
        RestClient.RequestBodySpec bodySpec = mock(RestClient.RequestBodySpec.class);
        RestClient.ResponseSpec responseSpec = mock(RestClient.ResponseSpec.class);

        when(restClient.post()).thenReturn(uriSpec);
        when(uriSpec.uri(anyString())).thenReturn(bodySpec);
        when(bodySpec.header(anyString(), anyString())).thenReturn(bodySpec);
        when(bodySpec.contentType(any())).thenReturn(bodySpec);
        when(bodySpec.body(any(Map.class))).thenReturn(bodySpec);
        when(bodySpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.body(String.class)).thenThrow(new RestClientException("Unexpected content type"));

        SarvamClient client = clientWithMockRestClient(restClient);

        assertThatThrownBy(() -> client.completeChat("system", "hi", 64))
                .isInstanceOf(DomainException.class)
                .satisfies(ex -> {
                    DomainException de = (DomainException) ex;
                    assertThat(de.getStatus()).isEqualTo(HttpStatus.BAD_GATEWAY);
                    assertThat(de.getCode()).isEqualTo("AI_PROVIDER_ERROR");
                });
    }
}
