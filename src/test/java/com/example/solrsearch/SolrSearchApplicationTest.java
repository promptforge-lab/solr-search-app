package com.example.solrsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mockStatic;

import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;
import org.springframework.boot.SpringApplication;

class SolrSearchApplicationTest {

    @Test
    void mainStartsSpringApplication() {
        try (MockedStatic<SpringApplication> springApplication = mockStatic(SpringApplication.class)) {
            String[] arguments = {"--spring.main.banner-mode=off"};

            SolrSearchApplication.main(arguments);

            springApplication.verify(() -> SpringApplication.run(SolrSearchApplication.class, arguments));
        }
    }

    @Test
    void applicationClassCanBeInstantiated() {
        assertThat(new SolrSearchApplication()).isNotNull();
    }
}
