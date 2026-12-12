package com.example.solrsearch;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.jdbc.core.simple.JdbcClient;

class DatabaseIndexerTest {

    private final SolrClient solrClient = mock(SolrClient.class);
    private final JdbcClient jdbcClient = mock(JdbcClient.class, RETURNS_DEEP_STUBS);
    private final DatabaseIndexer databaseIndexer = new DatabaseIndexer(solrClient, jdbcClient);

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void stubArticles(List articles) {
        when(jdbcClient.sql(anyString()).query(any(Class.class)).list()).thenReturn(articles);
    }

    @Test
    void runReplacesIndexWithAllRowsFromDatabase() throws Exception {
        stubArticles(List.of(newArticle(1, "題名1", "本文1"), newArticle(2, "題名2", "本文2")));

        databaseIndexer.run();

        InOrder inOrder = inOrder(solrClient);
        inOrder.verify(solrClient).deleteByQuery("*:*");
        ArgumentCaptor<SolrInputDocument> documentCaptor = ArgumentCaptor.forClass(SolrInputDocument.class);
        inOrder.verify(solrClient, times(2)).add(documentCaptor.capture());
        inOrder.verify(solrClient).commit();

        SolrInputDocument firstDocument = documentCaptor.getAllValues().get(0);
        assertThat(firstDocument.getFieldValue("id")).isEqualTo("1");
        assertThat(firstDocument.getFieldValue("title")).isEqualTo("題名1");
        assertThat(firstDocument.getFieldValue("content")).isEqualTo("本文1");
    }

    @Test
    void runClearsIndexWhenDatabaseHasNoRows() throws Exception {
        stubArticles(List.of());

        databaseIndexer.run();

        verify(solrClient).deleteByQuery("*:*");
        verify(solrClient, never()).add(any(SolrInputDocument.class));
        verify(solrClient).commit();
    }

    @Test
    void runSwallowsFailureAndDoesNotCommit() throws Exception {
        when(jdbcClient.sql(anyString())).thenThrow(new IllegalStateException("DB 接続不可"));

        databaseIndexer.run();

        verify(solrClient, never()).deleteByQuery(anyString());
        verify(solrClient, never()).commit();
    }

    /** private record の Article をリフレクションで生成する(DatabaseIndexer の公開 API は run のみのため) */
    private static Object newArticle(long id, String title, String content) {
        try {
            Class<?> articleClass = Class.forName("com.example.solrsearch.DatabaseIndexer$Article");
            var constructor = articleClass.getDeclaredConstructor(long.class, String.class, String.class);
            constructor.setAccessible(true);
            return constructor.newInstance(id, title, content);
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
