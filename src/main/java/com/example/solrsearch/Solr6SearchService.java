package com.example.solrsearch;

import org.apache.solr.client.solrj.SolrClient;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

/** Solr 6 用の検索サービス。 */
@Service
public class Solr6SearchService extends SearchService {

    public Solr6SearchService(@Qualifier("solr6Client") SolrClient solrClient) {
        super(solrClient);
    }
}
