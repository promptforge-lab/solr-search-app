package com.example.solrsearch;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Solr 9 と Solr 6 を並べて比較するため、SolrClient を 2 つ定義する。 */
@Configuration
public class SolrConfig {

    @Bean(destroyMethod = "close")
    SolrClient solr9Client(@Value("${solr9.url}") String url) {
        return new HttpSolrClient.Builder(url).build();
    }

    @Bean(destroyMethod = "close")
    SolrClient solr6Client(@Value("${solr6.url}") String url) {
        return new HttpSolrClient.Builder(url).build();
    }
}
