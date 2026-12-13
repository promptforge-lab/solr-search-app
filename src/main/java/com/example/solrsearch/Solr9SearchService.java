package com.example.solrsearch;

import org.apache.solr.client.solrj.SolrClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/** Solr 9 用の検索サービス。 */
@Service
public class Solr9SearchService extends SearchService {

    public Solr9SearchService(@Qualifier("solr9Client") SolrClient solrClient) {
        super(solrClient);
    }
}
