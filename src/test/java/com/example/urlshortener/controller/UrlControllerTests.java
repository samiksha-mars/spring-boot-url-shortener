package com.example.urlshortener.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.urlshortener.repository.UrlRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class UrlControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UrlRepository repository;

    @BeforeEach
    void clearDatabase() {
        repository.deleteAll();
    }

    private String shorten(String originalUrl) throws Exception {
        String body = mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\": \"" + originalUrl + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.shortCode");
    }

    @Test
    void shortenReturns201WithShortCodeAndLink() throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalUrl": "https://spring.io/projects/spring-boot"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.shortCode").value(matchesPattern("[A-Za-z0-9]{6}")))
                .andExpect(jsonPath("$.originalUrl").value("https://spring.io/projects/spring-boot"))
                .andExpect(jsonPath("$.shortUrl").value(startsWith("http://localhost:8080/")))
                .andExpect(jsonPath("$.visitCount").value(0));
    }

    @Test
    void urlWithoutSchemeGetsHttps() throws Exception {
        String code = shorten("example.com/page");

        mockMvc.perform(get("/api/urls/{code}", code))
                .andExpect(jsonPath("$.originalUrl").value("https://example.com/page"));
    }

    @Test
    void schemeIsRecognisedRegardlessOfCase() throws Exception {
        String code = shorten("HTTP://Example.com/page");

        mockMvc.perform(get("/api/urls/{code}", code))
                .andExpect(jsonPath("$.originalUrl").value("HTTP://Example.com/page"));
    }

    @Test
    void invalidUrlsAreRejected() throws Exception {
        for (String url : new String[] {"not a url", "ftp://example.com/file", "https://", "javascript:alert(1)"}) {
            mockMvc.perform(post("/api/urls")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"originalUrl\": \"" + url + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.title").value("Invalid URL"));
        }
        assertThat(repository.count()).isZero();
    }

    @Test
    void urlThatOutgrowsTheLengthLimitOncePrefixedIsRejected() throws Exception {
        String host = "example.com/";
        // 2040 chars + "https://" = 2048: still fits.
        shorten(host + "a".repeat(2040 - host.length()));

        // 2048 chars passes @Size but becomes 2056 once "https://" is prepended.
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"originalUrl\": \"" + host + "a".repeat(2048 - host.length()) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid URL"));
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void redirectSendsFoundAndCountsVisits() throws Exception {
        String code = shorten("https://example.com/docs");

        mockMvc.perform(get("/{code}", code))
                .andExpect(status().isFound())
                .andExpect(header().string("Location", "https://example.com/docs"));
        mockMvc.perform(get("/{code}", code))
                .andExpect(status().isFound());

        mockMvc.perform(get("/api/urls/{code}", code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.visitCount").value(2));
    }

    @Test
    void unknownShortCodeReturns404() throws Exception {
        mockMvc.perform(get("/nope42"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/urls/nope42"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource not found"));
    }

    @Test
    void blankUrlIsRejected() throws Exception {
        mockMvc.perform(post("/api/urls")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"originalUrl": "  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.originalUrl").value("originalUrl must not be blank"));
        assertThat(repository.count()).isZero();
    }
}
