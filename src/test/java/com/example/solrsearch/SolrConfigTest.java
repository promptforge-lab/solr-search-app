package com.example.solrsearch;

import static org.assertj.core.api.Assertions.assertThat;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.junit.jupiter.api.Test;

class SolrConfigTest {

    @Test
    void solrClientIsHttpClientForGivenUrl() throws Exception {
        try (SolrClient solrClient = new SolrConfig().solrClient("http://localhost:8983/solr/mycore")) {
            assertThat(solrClient).isInstanceOf(HttpSolrClient.class);
            assertThat(((HttpSolrClient) solrClient).getBaseURL()).isEqualTo("http://localhost:8983/solr/mycore");
        }
    }
}
