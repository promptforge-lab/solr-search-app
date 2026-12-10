package com.example.solrsearch;

import java.util.List;
import java.util.Map;

import org.apache.solr.client.solrj.SolrClient;
import org.apache.solr.common.SolrInputDocument;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** 動作確認用: 起動時にサンプル文書を投入する(同一 id は上書きされるので冪等)。 */
@Component
public class SampleDataLoader implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataLoader.class);

    private final SolrClient solrClient;

    public SampleDataLoader(SolrClient solrClient) {
        this.solrClient = solrClient;
    }

    @Override
    public void run(String... args) {
        List<Map<String, String>> sampleDocuments = List.of(
            Map.of("id", "1", "title", "Apache Solr入門", "content", "Solrはオープンソースの全文検索プラットフォームです。"),
            Map.of("id", "2", "title", "Spring Bootで検索画面", "content", "Spring BootとThymeleafでシンプルな検索画面を作ります。"),
            Map.of("id", "3", "title", "SolrJの使い方", "content", "SolrJはSolrにアクセスするためのJavaクライアントライブラリです。"),
            Map.of("id", "4", "title", "Dockerで環境構築", "content", "Docker Composeを使ってSolrとアプリを一括で起動します。")
        );
        try {
            for (var sampleDocument : sampleDocuments) {
                SolrInputDocument solrInputDocument = new SolrInputDocument();
                sampleDocument.forEach(solrInputDocument::addField);
                solrClient.add(solrInputDocument);
            }
            solrClient.commit();
            log.info("サンプルデータを {} 件投入しました", sampleDocuments.size());
        } catch (Exception exception) {
            log.warn("サンプルデータの投入に失敗しました: {}", exception.getMessage());
        }
    }
}
