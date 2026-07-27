export const GOODS_CATALOG = [
  {
    goodsId: '9890001',
    goodsName: '手写MyBatis渐进式源码实践',
    cover: '/images/sku-13811216-01.png',
    detail: '从执行链路到插件机制逐层拆解，跟着手写一遍，源码不再难啃。',
  },
  {
    goodsId: '9890002',
    goodsName: 'Spring Boot微服务实战手册',
    cover: '/images/sku-13811216-02.png',
    detail: '注册中心、配置中心、链路追踪一站打通，拿来就能落地的微服务指南。',
  },
  {
    goodsId: '9890003',
    goodsName: 'Redis高性能缓存设计',
    cover: '/images/sku-13811216-03.png',
    detail: '缓存一致性、热点治理、高并发优化，一本讲透缓存设计硬功夫。',
  },
  {
    goodsId: '9890004',
    goodsName: 'RabbitMQ消息驱动开发',
    cover: '/images/sku-13811216-01.png',
    detail: '可靠投递、重试补偿、顺序消费，帮你搭稳异步消息链路。',
  },
  {
    goodsId: '9890005',
    goodsName: 'DDD支付架构落地指南',
    cover: '/images/sku-13811216-02.png',
    detail: '以真实支付场景为例，讲清 DDD 分层、聚合与领域服务设计。',
  },
  {
    goodsId: '9890006',
    goodsName: 'Kafka实时数据流实践',
    cover: '/images/sku-13811216-03.png',
    detail: '实时处理、消费幂等、监控告警，端到端的 Kafka 实战手册。',
  },
]

export function findGoodsMeta(goodsId) {
  return GOODS_CATALOG.find(item => item.goodsId === goodsId) || GOODS_CATALOG[0]
}
