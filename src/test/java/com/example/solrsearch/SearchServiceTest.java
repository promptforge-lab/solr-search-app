package com.example.solrsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.client.solrj.SolrQuery;
import org.apache.solr.client.solrj.response.QueryResponse;
import org.apache.solr.common.SolrDocument;
import org.apache.solr.common.SolrDocumentList;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SearchServiceTest {

    private final SolrClient solrClient = mock(SolrClient.class);
    private final SearchService searchService = new Solr9SearchService(solrClient);

    private void stubResponse(SolrDocumentList documents, int elapsedMilliseconds) throws Exception {
        QueryResponse queryResponse = mock(QueryResponse.class);
        when(queryResponse.getResults()).thenReturn(documents);
        when(queryResponse.getQTime()).thenReturn(elapsedMilliseconds);
        when(solrClient.query(any(SolrQuery.class))).thenReturn(queryResponse);
    }

    @Test
    void searchMapsDocumentsAndSendsEdismaxQuery() throws Exception {
        SolrDocument solrDocument = new SolrDocument();
        solrDocument.addField("id", "1");
        solrDocument.addField("title", List.of("タイトル"));
        solrDocument.addField("content", "本文");
        SolrDocumentList documents = new SolrDocumentList();
        documents.add(solrDocument);
        documents.setNumFound(25);
        stubResponse(documents, 7);

        SearchService.Result result = searchService.search("solr", 10, 5);

        assertThat(result.totalHits()).isEqualTo(25);
        assertThat(result.elapsedMilliseconds()).isEqualTo(7);
        assertThat(result.hits()).containsExactly(new SearchService.Hit("1", "タイトル", "本文"));

        ArgumentCaptor<SolrQuery> solrQueryCaptor = ArgumentCaptor.forClass(SolrQuery.class);
        verify(solrClient).query(solrQueryCaptor.capture());
        SolrQuery solrQuery = solrQueryCaptor.getValue();
        assertThat(solrQuery.getQuery()).isEqualTo("solr");
        assertThat(solrQuery.get("defType")).isEqualTo("edismax");
        assertThat(solrQuery.get("qf")).isEqualTo("title^2 content");
        assertThat(solrQuery.getStart()).isEqualTo(10);
        assertThat(solrQuery.getRows()).isEqualTo(5);
    }

    @Test
    void searchReturnsEmptyStringForMissingFields() throws Exception {
        SolrDocument solrDocument = new SolrDocument();
        solrDocument.addField("id", "2");
        SolrDocumentList documents = new SolrDocumentList();
        documents.add(solrDocument);
        stubResponse(documents, 1);

        SearchService.Result result = searchService.search("solr", 0, 10);

        assertThat(result.hits()).containsExactly(new SearchService.Hit("2", "", ""));
    }

    @Test
    void searchReturnsNoHitsForEmptyResult() throws Exception {
        stubResponse(new SolrDocumentList(), 1);

        SearchService.Result result = searchService.search("none", 0, 10);

        assertThat(result.hits()).isEmpty();
        assertThat(result.totalHits()).isZero();
    }

    @Test
    void solr6SearchServiceSharesTheSearchLogic() throws Exception {
        SolrDocumentList documents = new SolrDocumentList();
        documents.setNumFound(0);
        stubResponse(documents, 1);

        SearchService.Result result = new Solr6SearchService(solrClient).search("solr", 0, 10);

        assertThat(result.totalHits()).isEqualTo(0);
        verify(solrClient).query(any(SolrQuery.class));
    }
}
