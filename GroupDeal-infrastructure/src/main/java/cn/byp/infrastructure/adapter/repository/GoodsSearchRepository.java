package cn.byp.infrastructure.adapter.repository;

import cn.byp.domain.goods.adapter.repository.IGoodsSearchRepository;
import cn.byp.domain.goods.model.GoodsSearchText;
import cn.byp.domain.goods.model.GoodsSearchQueryExpander;
import cn.byp.domain.goods.model.entity.SpuEntity;
import cn.byp.infrastructure.elasticsearch.GoodsSearchDocument;
import co.elastic.clients.elasticsearch._types.query_dsl.Operator;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.core.ElasticsearchOperations;
import org.springframework.data.elasticsearch.core.IndexOperations;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

@Slf4j
@Repository
@ConditionalOnProperty(name = "goods.search.elasticsearch.enabled", havingValue = "true", matchIfMissing = true)
public class GoodsSearchRepository implements IGoodsSearchRepository {

    @Resource
    private ElasticsearchOperations elasticsearchOperations;

    private final AtomicBoolean mappingReady = new AtomicBoolean(false);

    @Override
    public boolean indexGoods(SpuEntity spuEntity) {
        if (spuEntity == null || spuEntity.getSpuId() == null) {
            return false;
        }
        try {
            ensureIndexMapping();
            String searchAsYouType = String.join(" ",
                    safe(spuEntity.getGoodsName()),
                    safe(spuEntity.getBrandName()),
                    safe(spuEntity.getSubTitle()));
            GoodsSearchDocument document = GoodsSearchDocument.builder()
                    .spuId(String.valueOf(spuEntity.getSpuId()))
                    .goodsName(spuEntity.getGoodsName())
                    .subTitle(spuEntity.getSubTitle())
                    .brandName(spuEntity.getBrandName())
                    .searchAsYouType(searchAsYouType)
                    .normalizedText(GoodsSearchText.normalize(searchAsYouType))
                    .categoryId(spuEntity.getCategoryId())
                    .salePrice(spuEntity.getMaxOriginalPrice())
                    .groupPrice(spuEntity.getMinGroupPrice())
                    .status(spuEntity.getStatus())
                    .mainImage(spuEntity.getMainImage())
                    .recommendWeight(spuEntity.getRecommendWeight())
                    .build();
            elasticsearchOperations.save(document);
            return true;
        } catch (Exception e) {
            log.warn("index goods to elasticsearch failed spuId:{} msg:{}", spuEntity.getSpuId(), e.getMessage());
            return false;
        }
    }

    @Override
    public void deleteGoods(Long spuId) {
        if (spuId == null) {
            return;
        }
        try {
            elasticsearchOperations.delete(String.valueOf(spuId), GoodsSearchDocument.class);
        } catch (Exception e) {
            log.warn("delete goods from elasticsearch failed spuId:{} msg:{}", spuId, e.getMessage());
        }
    }

    @Override
    public List<SpuEntity> search(String keyword, int page, int size) {
        if (StringUtils.isBlank(keyword)) {
            return new ArrayList<>();
        }
        try {
            int pageIndex = Math.max(page - 1, 0);
            int pageSize = size < 1 ? 20 : Math.min(size, 50);
            String normalized = GoodsSearchText.normalize(keyword);
            if (normalized.isEmpty()) {
                return new ArrayList<>();
            }
            boolean containsHan = keyword.codePoints()
                    .anyMatch(codePoint -> Character.UnicodeScript.of(codePoint)
                            == Character.UnicodeScript.HAN);
            ensureIndexMapping();

            Query exactModelMatch = Query.of(q -> q.wildcard(w -> w
                    .field("normalizedText")
                    .wildcard("*" + normalized + "*")
                    .caseInsensitive(true)
                    .boost(30.0f)));
            Query phrasePrefix = Query.of(q -> q.matchPhrasePrefix(m -> m
                    .field("goodsName")
                    .query(keyword.trim())
                    .maxExpansions(50)
                    .boost(5.0f)));
            Query fullText = containsHan
                    ? Query.of(q -> q.multiMatch(m -> m
                            .query(keyword.trim())
                            .fields("goodsName^5", "brandName^3", "subTitle^2")
                            .type(TextQueryType.BestFields)
                            .operator(Operator.And)
                            .minimumShouldMatch("100%")
                            .boost(3.0f)))
                    : Query.of(q -> q.multiMatch(m -> m
                            .query(keyword.trim())
                            .fields("goodsName^5", "brandName^3", "subTitle^2")
                            .type(TextQueryType.BestFields)
                            .fuzziness("AUTO")
                            .prefixLength(1)
                            .minimumShouldMatch("70%")
                            .boost(3.0f)));
            Query typeAhead = Query.of(q -> q.multiMatch(m -> m
                    .query(keyword.trim())
                    .fields("searchAsYouType", "searchAsYouType._2gram", "searchAsYouType._3gram")
                    .type(TextQueryType.BoolPrefix)
                    .operator(Operator.And)
                    .boost(2.0f)));

            List<Query> recallQueries = new ArrayList<>(
                    List.of(exactModelMatch, phrasePrefix, fullText, typeAhead));
            GoodsSearchQueryExpander.expand(keyword).stream()
                    .skip(1)
                    .forEach(relatedTerm -> {
                        String normalizedRelatedTerm = GoodsSearchText.normalize(relatedTerm);
                        recallQueries.add(Query.of(q -> q.wildcard(w -> w
                                .field("normalizedText")
                                .wildcard("*" + normalizedRelatedTerm + "*")
                                .caseInsensitive(true)
                                .boost(8.0f))));
                        recallQueries.add(Query.of(q -> q.multiMatch(m -> m
                                .query(relatedTerm)
                                .fields("goodsName^5", "brandName^3", "subTitle^2")
                                .type(TextQueryType.BestFields)
                                .boost(1.5f))));
                    });

            NativeQuery query = NativeQuery.builder()
                    .withQuery(q -> q.bool(b -> b
                            .filter(f -> f.term(t -> t.field("status").value("ON_SALE")))
                            .should(recallQueries)
                            .minimumShouldMatch("1")))
                    .withPageable(PageRequest.of(pageIndex, pageSize))
                    .build();
            SearchHits<GoodsSearchDocument> hits = elasticsearchOperations.search(query, GoodsSearchDocument.class);
            return hits.getSearchHits().stream()
                    .map(SearchHit::getContent)
                    .map(this::toSpuEntity)
                    .collect(Collectors.toList());
        } catch (Exception e) {
            log.warn("search goods from elasticsearch failed keyword:{} msg:{}", keyword, e.getMessage());
            return new ArrayList<>();
        }
    }

    private void ensureIndexMapping() {
        if (mappingReady.get()) {
            return;
        }
        IndexOperations indexOperations = elasticsearchOperations.indexOps(GoodsSearchDocument.class);
        if (!indexOperations.exists()) {
            indexOperations.createWithMapping();
        } else {
            indexOperations.putMapping(indexOperations.createMapping());
        }
        mappingReady.set(true);
    }

    private String safe(String value) {
        return value == null ? "" : value;
    }

    private SpuEntity toSpuEntity(GoodsSearchDocument document) {
        return SpuEntity.builder()
                .spuId(document.getSpuId() == null ? null : Long.valueOf(document.getSpuId()))
                .goodsName(document.getGoodsName())
                .subTitle(document.getSubTitle())
                .brandName(document.getBrandName())
                .categoryId(document.getCategoryId())
                .maxOriginalPrice(document.getSalePrice())
                .minGroupPrice(document.getGroupPrice())
                .status(document.getStatus())
                .mainImage(document.getMainImage())
                .recommendWeight(document.getRecommendWeight())
                .build();
    }
}
