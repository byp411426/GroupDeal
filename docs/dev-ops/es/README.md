# Elasticsearch 本地搜索运维说明

## 启动

推荐小堆内存（本机磁盘紧张时尤其重要）：

```bash
cd docs/dev-ops/es/elasticsearch-8.15.3
ES_JAVA_OPTS="-Xms512m -Xmx512m" ./bin/elasticsearch -d -p /tmp/groupdeal-es.pid
```

或使用 Docker（需本机 Docker 已启动）：

```bash
cd docs/dev-ops
docker compose -f docker-compose-elasticsearch.yml up -d
```

`config/jvm.options` 已追加 `-Xms512m/-Xmx512m` 覆盖默认 8g。

## 磁盘水位

若本机磁盘占用 >90%，ES 会拒绝分配分片（cluster red）。本地开发可关闭水位：

```bash
curl -X PUT 'http://127.0.0.1:9200/_cluster/settings' \
  -H 'Content-Type: application/json' \
  -d '{"persistent":{"cluster.routing.allocation.disk.threshold_enabled":false}}'
```

索引 `goods_spu` 使用 1 shard / 0 replica（见 `@Setting`）。

## 重建索引

上架商品会尽力同步写入 ES；全量补偿：

```bash
curl -X POST 'http://127.0.0.1:18093/api/v1/goods/reindex'
```

搜索接口：

```bash
curl 'http://127.0.0.1:18093/api/v1/goods/search?keyword=皮套&page=1&size=20'
```

ES 不可用时，`GoodsService.searchGoods` 会降级为 MySQL 上架列表关键字过滤。
