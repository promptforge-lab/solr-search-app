package com.example.solrsearch;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.impl.HttpSolrClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SolrConfig {

    @Bean(destroyMethod = "close")
    SolrClient solrClient(@Value("${solr.url}") String url) {
        return new HttpSolrClient.Builder(url).build();
    }
}
