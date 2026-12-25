package com.ecommerce.product.service;

import co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.MultiMatchQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.RangeQuery;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import com.ecommerce.product.dto.PageResponse;
import com.ecommerce.product.dto.ProductSearchHitResponse;
import com.ecommerce.product.entity.Product;
import com.ecommerce.product.entity.ProductDocument;
import com.ecommerce.product.repository.ProductSearchRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
@ConditionalOnProperty(name = "app.elasticsearch.enabled", havingValue = "true")
public class ElasticsearchProductSearchService implements ProductSearchService {

    private static final Logger log = LoggerFactory.getLogger(ElasticsearchProductSearchService.class);

    private final ProductSearchRepository searchRepository;
    private final ElasticsearchOperations elasticsearchOperations;

    public ElasticsearchProductSearchService(
        ProductSearchRepository searchRepository,
        ElasticsearchOperations elasticsearchOperations
    ) {
        this.searchRepository = searchRepository;
        this.elasticsearchOperations = elasticsearchOperations;
    }

    @Override
    public void indexProduct(Product product) {
        try {
            searchRepository.save(ProductDocument.fromEntity(product));
            log.debug("Synced product id={} to Elasticsearch", product.getId());
        } catch (Exception ex) {
            log.warn("Failed to index product id={} in Elasticsearch: {}", product.getId(), ex.getMessage());
        }
    }

    @Override
    public void indexAll(List<Product> products) {
        List<ProductDocument> docs = products.stream().map(ProductDocument::fromEntity).toList();
        searchRepository.deleteAll();
        if (!docs.isEmpty()) {
            searchRepository.saveAll(docs);
        }
        log.info("Reindexed {} products into Elasticsearch", docs.size());
    }

    @Override
    public void deleteProduct(Long productId) {
        try {
            searchRepository.deleteById(String.valueOf(productId));
            log.debug("Removed product id={} from Elasticsearch", productId);
        } catch (Exception ex) {
            log.warn("Failed to remove product id={} from Elasticsearch: {}", productId, ex.getMessage());
        }
    }

    @Override
    public PageResponse<ProductSearchHitResponse> search(
        String keyword,
        Long categoryId,
        BigDecimal minPrice,
        BigDecimal maxPrice,
        int page,
        int size
    ) {
        BoolQuery.Builder bool = new BoolQuery.Builder();

        if (keyword != null && !keyword.isBlank()) {
            String trimmed = keyword.trim();
            String lowerPattern = "*" + trimmed.toLowerCase(Locale.ROOT) + "*";

            // 1. Typo-tolerant multi-field relevance query (name boosted highest)
            Query fuzzyQuery = MultiMatchQuery.of(m -> m
                .query(trimmed)
                .fields("name^3", "brand^2", "categoryName^2", "description^1")
                .type(TextQueryType.BestFields)
                .fuzziness("AUTO")
                .prefixLength(1)
            )._toQuery();

            // 2. Partial phrase-prefix query
            Query prefixQuery = MultiMatchQuery.of(m -> m
                .query(trimmed)
                .fields("name^3", "brand^2", "categoryName^2", "description^1")
                .type(TextQueryType.BoolPrefix)
            )._toQuery();

            // 3. Partial substring wildcard fallback for mid-word matches
            Query wildcardName = Query.of(q -> q.wildcard(w -> w
                .field("name")
                .value(lowerPattern)
                .caseInsensitive(true)
            ));
            Query wildcardCategory = Query.of(q -> q.wildcard(w -> w
                .field("categoryName")
                .value(lowerPattern)
                .caseInsensitive(true)
            ));

            bool.must(q -> q.bool(inner -> inner
                .should(fuzzyQuery)
                .should(prefixQuery)
                .should(wildcardName)
                .should(wildcardCategory)
                .minimumShouldMatch("1")
            ));
        }

        if (categoryId != null) {
            bool.filter(q -> q.term(t -> t.field("categoryId").value(categoryId)));
        }

        if (minPrice != null || maxPrice != null) {
            RangeQuery.Builder range = new RangeQuery.Builder().number(nr -> {
                nr.field("price");
                if (minPrice != null) nr.gte(minPrice.doubleValue());
                if (maxPrice != null) nr.lte(maxPrice.doubleValue());
                return nr;
            });
            bool.filter(range.build()._toQuery());
        }

        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        NativeQuery query = NativeQuery.builder()
            .withQuery(bool.build()._toQuery())
            .withPageable(PageRequest.of(safePage, safeSize))
            .build();

        SearchHits<ProductDocument> hits = elasticsearchOperations.search(query, ProductDocument.class);
        List<ProductSearchHitResponse> content = hits.getSearchHits().stream()
            .map(hit -> ProductSearchHitResponse.from(hit.getContent(), hit.getScore()))
            .toList();

        long total = hits.getTotalHits();
        int totalPages = (int) Math.ceil((double) total / safeSize);

        return new PageResponse<>(
            content,
            safePage,
            safeSize,
            total,
            totalPages,
            safePage == 0,
            totalPages == 0 || safePage >= totalPages - 1
        );
    }
}
