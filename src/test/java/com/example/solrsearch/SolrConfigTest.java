package com.example.solrsearch;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.junit.jupiter.api.Test;

class SolrConfigTest {

    private final SolrConfig solrConfig = new SolrConfig();

    @Test
    void solr9ClientIsHttpClientForGivenUrl() throws Exception {
        try (SolrClient solrClient = solrConfig.solr9Client("http://localhost:8983/solr/mycore")) {
            assertThat(solrClient).isInstanceOf(HttpSolrClient.class);
            assertThat(((HttpSolrClient) solrClient).getBaseURL()).isEqualTo("http://localhost:8983/solr/mycore");
        }
    }

    @Test
    void solr6ClientIsHttpClientForGivenUrl() throws Exception {
        try (SolrClient solrClient = solrConfig.solr6Client("http://localhost:8984/solr/mycore")) {
            assertThat(solrClient).isInstanceOf(HttpSolrClient.class);
            assertThat(((HttpSolrClient) solrClient).getBaseURL()).isEqualTo("http://localhost:8984/solr/mycore");
        }
    }
}
