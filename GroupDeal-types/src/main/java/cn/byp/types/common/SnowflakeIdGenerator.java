package cn.byp.types.common;

/**
 * 雪花算法ID生成器
 *
 * 雪花算法（Snowflake）是Twitter开源的分布式ID生成算法
 * 生成的ID是64位的Long类型，结构如下：
 *
 * 0 - 0000000000 0000000000 0000000000 0000000000 0 - 00000 - 00000 - 000000000000
 * |   |___________________________________________|   |_____|   |_____|   |__________|
 * |                      |                            |         |            |
 * 符号位(1bit)      时间戳(41bit)                 数据中心(5bit) 机器ID(5bit) 序列号(12bit)
 *
 * 1. 符号位：固定为0，表示正数
 * 2. 时间戳：41位，可以使用69年（2^41 / 365 / 24 / 60 / 60 / 1000 ≈ 69年）
 * 3. 数据中心ID：5位，最多支持32个数据中心（0-31）
 * 4. 机器ID：5位，每个数据中心最多支持32台机器（0-31）
 * 5. 序列号：12位，同一毫秒内最多生成4096个ID（0-4095）
 *
 * 优点：
 * - 全局唯一：不同机器、不同时间生成的ID不会重复
 * - 趋势递增：基于时间戳，ID大致有序，有利于数据库索引
 * - 高性能：本地生成，不依赖数据库，每秒可生成百万级ID
 * - 无网络依赖：不需要中心化的ID分配服务
 *
 * 注意事项：
 * - 时钟回拨问题：如果系统时钟回拨，可能生成重复ID
 * - 机器ID分配：需要保证不同机器的workerId和datacenterId不同
 */
public class SnowflakeIdGenerator {

    // 起始时间戳（2024-01-01 00:00:00）
    private static final long START_TIMESTAMP = 1704067200000L;

    // 各部分占用的位数
    private static final long SEQUENCE_BITS = 12L;      // 序列号占12位
    private static final long WORKER_ID_BITS = 5L;      // 机器ID占5位
    private static final long DATACENTER_ID_BITS = 5L;  // 数据中心ID占5位

    // 各部分的最大值
    private static final long MAX_SEQUENCE = ~(-1L << SEQUENCE_BITS);           // 4095
    private static final long MAX_WORKER_ID = ~(-1L << WORKER_ID_BITS);         // 31
    private static final long MAX_DATACENTER_ID = ~(-1L << DATACENTER_ID_BITS); // 31

    // 各部分向左的位移
    private static final long WORKER_ID_SHIFT = SEQUENCE_BITS;                                  // 12
    private static final long DATACENTER_ID_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS;            // 17
    private static final long TIMESTAMP_SHIFT = SEQUENCE_BITS + WORKER_ID_BITS + DATACENTER_ID_BITS; // 22

    // 数据中心ID（0-31）
    private final long datacenterId;
    // 机器ID（0-31）
    private final long workerId;
    // 序列号（0-4095）
    private long sequence = 0L;
    // 上次生成ID的时间戳
    private long lastTimestamp = -1L;

    /**
     * 构造函数
     * @param workerId 机器ID（0-31）
     * @param datacenterId 数据中心ID（0-31）
     */
    public SnowflakeIdGenerator(long workerId, long datacenterId) {
        if (workerId > MAX_WORKER_ID || workerId < 0) {
            throw new IllegalArgumentException(
                String.format("workerId不能大于%d或小于0", MAX_WORKER_ID));
        }
        if (datacenterId > MAX_DATACENTER_ID || datacenterId < 0) {
            throw new IllegalArgumentException(
                String.format("datacenterId不能大于%d或小于0", MAX_DATACENTER_ID));
        }
        this.workerId = workerId;
        this.datacenterId = datacenterId;
    }

    /**
     * 生成下一个ID（线程安全）
     * @return 雪花算法生成的唯一ID
     */
    public synchronized long nextId() {
        long currentTimestamp = System.currentTimeMillis();

        // 时钟回拨检测
        if (currentTimestamp < lastTimestamp) {
            throw new RuntimeException(
                String.format("时钟回拨，拒绝生成ID，回拨时间：%d毫秒",
                    lastTimestamp - currentTimestamp));
        }

        // 同一毫秒内，序列号自增
        if (currentTimestamp == lastTimestamp) {
            sequence = (sequence + 1) & MAX_SEQUENCE;
            // 序列号溢出，等待下一毫秒
            if (sequence == 0) {
                currentTimestamp = waitNextMillis(lastTimestamp);
            }
        } else {
            // 不同毫秒，序列号重置为0
            sequence = 0L;
        }

        lastTimestamp = currentTimestamp;

        // 组装64位ID
        return ((currentTimestamp - START_TIMESTAMP) << TIMESTAMP_SHIFT)
                | (datacenterId << DATACENTER_ID_SHIFT)
                | (workerId << WORKER_ID_SHIFT)
                | sequence;
    }

    /**
     * 生成下一个ID的字符串形式
     * @return ID字符串
     */
    public String nextIdStr() {
        return String.valueOf(nextId());
    }

    /**
     * 等待下一毫秒
     */
    private long waitNextMillis(long lastTimestamp) {
        long timestamp = System.currentTimeMillis();
        while (timestamp <= lastTimestamp) {
            timestamp = System.currentTimeMillis();
        }
        return timestamp;
    }

    // ==================== 单例实现 ====================

    private static volatile SnowflakeIdGenerator instance;

    /**
     * 获取单例实例（默认workerId=1, datacenterId=1）
     * 生产环境应该根据机器配置不同的workerId和datacenterId
     */
    public static SnowflakeIdGenerator getInstance() {
        if (instance == null) {
            synchronized (SnowflakeIdGenerator.class) {
                if (instance == null) {
                    // 默认配置，生产环境应从配置文件读取
                    instance = new SnowflakeIdGenerator(1, 1);
                }
            }
        }
        return instance;
    }

    /**
     * 初始化单例（用于生产环境配置不同的机器ID）
     * @param workerId 机器ID
     * @param datacenterId 数据中心ID
     */
    public static synchronized void init(long workerId, long datacenterId) {
        instance = new SnowflakeIdGenerator(workerId, datacenterId);
    }
}
