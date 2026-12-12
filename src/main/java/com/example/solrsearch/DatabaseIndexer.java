package com.example.solrsearch;

import java.util.List;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/**
 * 起動時に DB の articles テーブルを全件読み込み、Solr に再インデックスする。
 * DB が正本なので、先に Solr の全文書を削除してから入れ直す(DB から消えた行も Solr から消える)。
 */
@Component
public class DatabaseIndexer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DatabaseIndexer.class);

    private record Article(long id, String title, String content) {}

    private final SolrClient solrClient;
    private final JdbcClient jdbcClient;

    public DatabaseIndexer(SolrClient solrClient, JdbcClient jdbcClient) {
        this.solrClient = solrClient;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public void run(String... args) {
        try {
            List<Article> articles = jdbcClient
                .sql("SELECT id, title, content FROM articles ORDER BY id")
                .query(Article.class)
                .list();

            solrClient.deleteByQuery("*:*");
            for (Article article : articles) {
                SolrInputDocument solrInputDocument = new SolrInputDocument();
                solrInputDocument.addField("id", String.valueOf(article.id()));
                solrInputDocument.addField("title", article.title());
                solrInputDocument.addField("content", article.content());
                solrClient.add(solrInputDocument);
            }
            solrClient.commit();
            log.info("DB から {} 件を Solr に再インデックスしました", articles.size());
        } catch (Exception exception) {
            log.warn("DB からのインデックス作成に失敗しました: {}", exception.getMessage());
        }
    }
}
