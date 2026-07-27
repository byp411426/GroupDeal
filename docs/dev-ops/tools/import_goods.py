#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
import_goods.py — 商品导入器
读取 goods_import_raw SQL → 清洗 → 分类映射 → 去重 → SPU/SKU → 图片 → 来源映射 → legacy 桥接

处理流程:
  1. 解析 2026-07-24-goods-import-raw.sql 中的 raw_json
  2. 清洗：过滤空标题/非法价格
  3. 去重：(source_platform, external_id)
  4. 生成 SPU (goods_spu)  spu_id: 10001+
  5. 生成 SKU (goods_sku)  sku_id: 100001+, sku_code = spu_id (legacy桥接)
  6. 生成 图片 (goods_image)
  7. 生成 来源映射 (goods_source_mapping)
  8. 生成 legacy 桥接:
     - sku 表 (goods_id=sku_code, goods_name=title, original_price=group_price)
     - group_buy_discount (3级折扣: 9折/8.5折/8折)
     - group_buy_activity (3级活动)
     - sc_sku_activity (SKU-活动关联)
  9. 更新 goods_import_raw.process_status = 'SUCCESS'

输出: docs/dev-ops/mysql/sql/2026-07-24-goods-spu-sku-seed.sql
"""

import json, re, os, sys
from datetime import datetime

RAW_JSON_PATH = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'goods_raw.json')
OUTPUT_PATH = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    'mysql', 'sql', '2026-07-24-goods-spu-sku-seed.sql'
)

TASK_ID = 'crawl-20260724-001'
SPU_START = 10001
SKU_START = 100001

# ──────────────────────────────────────────────
# 1. 解析 raw SQL
# ──────────────────────────────────────────────
def load_raw_json(path):
    """从 JSON 中间文件加载原始商品数据"""
    with open(path, 'r', encoding='utf-8') as f:
        return json.load(f)

# ──────────────────────────────────────────────
# 2. 清洗
# ──────────────────────────────────────────────
def clean(products):
    """清洗：过滤无效数据"""
    cleaned = []
    errors = []
    for p in products:
        title = (p.get('title') or '').strip()
        if not title or len(title) < 2:
            errors.append(f"空标题: {p.get('source_platform')}:{p.get('external_id')}")
            continue
        price = float(p.get('price', 0))
        if price <= 0 or price > 999999:
            errors.append(f"非法价格 {price}: {title[:20]}")
            continue
        group_price = float(p.get('group_price', 0))
        if group_price <= 0:
            group_price = round(price * 0.75, 2)
            p['group_price'] = group_price
        # 限制标题长度
        if len(title) > 250:
            title = title[:250]
            p['title'] = title
        cleaned.append(p)
    
    print(f"  清洗: {len(products)} → {len(cleaned)} (过滤 {len(products) - len(cleaned)} 条)")
    if errors:
        print(f"  错误示例(前5):")
        for e in errors[:5]:
            print(f"    - {e}")
    return cleaned

# ──────────────────────────────────────────────
# 3. 去重
# ──────────────────────────────────────────────
def dedup(products):
    seen = set()
    result = []
    for p in products:
        key = (p.get('source_platform'), p.get('external_id'))
        if key in seen:
            continue
        seen.add(key)
        result.append(p)
    print(f"  去重: {len(products)} → {len(result)}")
    return result

# ──────────────────────────────────────────────
# 4-8. 生成 SPU/SKU/图片/映射/桥接
# ──────────────────────────────────────────────
def select_discount_id(price):
    """根据价格选择折扣级别"""
    if price > 1000:
        return '26001001'  # 高价 9折
    elif price >= 100:
        return '26001002'  # 中价 8.5折
    else:
        return '26001003'  # 低价 8折

def select_activity_id(price):
    """根据价格选择活动ID"""
    if price > 1000:
        return 1001001
    elif price >= 100:
        return 1001002
    else:
        return 1001003

def escape_sql(s):
    if s is None:
        return ''
    return str(s).replace("\\", "\\\\").replace("'", "\\'").replace("\n", "\\n")

def generate_sql(products):
    """生成完整的 SPU/SKU/图片/映射/桥接 SQL"""
    lines = []
    now = datetime.now().strftime('%Y-%m-%d %H:%M:%S')
    
    lines.append("-- ======================================================================")
    lines.append("-- 商品中心种子数据：SPU / SKU / 图片 / 来源映射 / legacy 拼团桥接")
    lines.append(f"-- 生成时间：{now}")
    lines.append(f"-- 数据来源：goods_import_raw (task_id={TASK_ID})")
    lines.append(f"-- 商品总数：{len(products)}")
    lines.append("-- ID 方案：")
    lines.append(f"--   SPU ID: {SPU_START} ~ {SPU_START + len(products) - 1}")
    lines.append(f"--   SKU ID: {SKU_START} ~ {SKU_START + len(products) - 1}")
    lines.append(f"--   SKU Code = SPU ID (legacy sku.goods_id 桥接)")
    lines.append("-- ======================================================================")
    lines.append("USE `group_buy_market`;")
    lines.append("SET NAMES utf8mb4;")
    lines.append("")
    
    # ── 4a. 共享折扣 (3级) ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append("-- 4a. 拼团折扣 (3级: 高价9折/中价8.5折/低价8折)")
    lines.append("-- ────────────────────────────────────────────")
    lines.append("INSERT INTO `group_buy_discount` (`discount_id`,`discount_name`,`discount_desc`,`discount_type`,`market_plan`,`market_expr`) VALUES")
    lines.append("('26001001','高价商品9折拼团','商品原价>1000元 9折拼团优惠',0,'ZK','0.90'),")
    lines.append("('26001002','中价商品8.5折拼团','商品原价100-1000元 8.5折拼团优惠',0,'ZK','0.85'),")
    lines.append("('26001003','低价商品8折拼团','商品原价<100元 8折拼团优惠',0,'ZK','0.80')")
    lines.append("ON DUPLICATE KEY UPDATE `discount_name`=VALUES(`discount_name`);")
    lines.append("")
    
    # ── 4b. 共享活动 (3级) ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append("-- 4b. 拼团活动 (3级，对应3级折扣)")
    lines.append("-- ────────────────────────────────────────────")
    lines.append("INSERT INTO `group_buy_activity` (`activity_id`,`activity_name`,`discount_id`,`group_type`,`take_limit_count`,`target`,`valid_time`,`status`,`start_time`,`end_time`) VALUES")
    lines.append(f"(1001001,'高价商品拼团','26001001',1,1,3,1440,1,'{now}','2027-12-31 23:59:59'),")
    lines.append(f"(1001002,'中价商品拼团','26001002',1,1,5,1440,1,'{now}','2027-12-31 23:59:59'),")
    lines.append(f"(1001003,'低价商品拼团','26001003',1,1,10,2880,1,'{now}','2027-12-31 23:59:59')")
    lines.append("ON DUPLICATE KEY UPDATE `activity_name`=VALUES(`activity_name`);")
    lines.append("")
    
    # ── 5. SPU 批量插入 (每批50) ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append(f"-- 5. goods_spu ({len(products)} 条)")
    lines.append("-- ────────────────────────────────────────────")
    spu_values = []
    for i, p in enumerate(products):
        spu_id = SPU_START + i
        m_id = p.get('merchant_id', 8)
        s_id = p.get('shop_id', 2008)
        cat_id = p.get('platform_category_id', 9901)
        brand = escape_sql(p.get('brand', ''))
        title = escape_sql(p.get('title', ''))
        sub_title = escape_sql(p.get('description', '')[:200] if p.get('description') else '')
        main_image = escape_sql(p.get('thumbnail', ''))
        desc = escape_sql(p.get('description', ''))
        source_type = 'CRAWL' if p.get('source_platform') != 'CURATED' else 'FILE'
        
        spu_values.append(
            f"({spu_id},{m_id},{s_id},{cat_id},"
            f"'{brand}','{title}','{sub_title}','{main_image}','{desc}',"
            f"'{source_type}','ON_SALE','APPROVED',0,0)"
        )
    
    batch_size = 50
    for batch_start in range(0, len(spu_values), batch_size):
        batch = spu_values[batch_start:batch_start + batch_size]
        lines.append("INSERT INTO `goods_spu` (`spu_id`,`merchant_id`,`shop_id`,`category_id`,`brand_name`,`goods_name`,`sub_title`,`main_image`,`description`,`source_type`,`status`,`audit_status`,`recommend_weight`,`version`) VALUES")
        for j, v in enumerate(batch):
            sep = ";" if j == len(batch) - 1 else ","
            lines.append(f"  {v}{sep}")
        lines.append("")
    
    # ── 6. SKU 批量插入 ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append(f"-- 6. goods_sku ({len(products)} 条, 每SPU一个默认SKU)")
    lines.append("-- ────────────────────────────────────────────")
    sku_values = []
    for i, p in enumerate(products):
        spu_id = SPU_START + i
        sku_id = SKU_START + i
        sku_code = str(spu_id)  # 桥接: = legacy sku.goods_id
        sku_name = escape_sql(p.get('title', '')[:255])
        orig_price = float(p.get('price', 0))
        sale_price = float(p.get('sale_price', orig_price))
        group_price = float(p.get('group_price', orig_price * 0.75))
        stock = int(p.get('stock', 100))
        sales = int(p.get('rating', 4.0) * 100)  # 用rating模拟销量
        
        sku_values.append(
            f"({sku_id},{spu_id},'{sku_code}','{sku_name}','{{}}',"
            f"{orig_price:.2f},{sale_price:.2f},{group_price:.2f},"
            f"{stock},0,{sales},1,1)"
        )
    
    for batch_start in range(0, len(sku_values), batch_size):
        batch = sku_values[batch_start:batch_start + batch_size]
        lines.append("INSERT INTO `goods_sku` (`sku_id`,`spu_id`,`sku_code`,`sku_name`,`spec_json`,`original_price`,`sale_price`,`group_price`,`stock`,`locked_stock`,`sales_count`,`is_default`,`status`) VALUES")
        for j, v in enumerate(batch):
            sep = ";" if j == len(batch) - 1 else ","
            lines.append(f"  {v}{sep}")
        lines.append("")
    
    # ── 7. 图片 (主图 + 详情图) ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append(f"-- 7. goods_image (主图+详情图)")
    lines.append("-- ────────────────────────────────────────────")
    img_values = []
    for i, p in enumerate(products):
        spu_id = SPU_START + i
        sku_id = SKU_START + i
        thumbnail = p.get('thumbnail', '')
        images = p.get('images', [])
        
        if thumbnail:
            img_values.append(f"({spu_id},NULL,'{escape_sql(thumbnail)}','MAIN',0,1)")
        
        for idx, img_url in enumerate(images[:5]):  # 最多5张详情图
            if img_url and img_url != thumbnail:
                img_values.append(f"({spu_id},{sku_id},'{escape_sql(img_url)}','DETAIL',{idx+1},1)")
    
    for batch_start in range(0, len(img_values), batch_size):
        batch = img_values[batch_start:batch_start + batch_size]
        lines.append("INSERT INTO `goods_image` (`spu_id`,`sku_id`,`image_url`,`image_type`,`sort_order`,`status`) VALUES")
        for j, v in enumerate(batch):
            sep = ";" if j == len(batch) - 1 else ","
            lines.append(f"  {v}{sep}")
        lines.append("")
    
    # ── 8. 来源映射 ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append(f"-- 8. goods_source_mapping ({len(products)} 条)")
    lines.append("-- ────────────────────────────────────────────")
    mapping_values = []
    for i, p in enumerate(products):
        spu_id = SPU_START + i
        sku_id = SKU_START + i
        platform = p.get('source_platform', 'UNKNOWN')
        ext_id = escape_sql(p.get('external_id', ''))
        source_url = escape_sql(p.get('source_url', ''))
        
        raw_summary = json.dumps({
            'title': p.get('title', ''),
            'brand': p.get('brand', ''),
            'price': p.get('price', 0),
            'category': p.get('category', ''),
        }, ensure_ascii=False)
        raw_escaped = escape_sql(raw_summary)
        
        mapping_values.append(
            f"('{platform}','{ext_id}','',{spu_id},{sku_id},'{source_url}','{raw_escaped}','SYNCED','{now}')"
        )
    
    for batch_start in range(0, len(mapping_values), batch_size):
        batch = mapping_values[batch_start:batch_start + batch_size]
        lines.append("INSERT INTO `goods_source_mapping` (`source_platform`,`external_spu_id`,`external_sku_id`,`spu_id`,`sku_id`,`external_url`,`raw_data`,`sync_status`,`last_sync_time`) VALUES")
        for j, v in enumerate(batch):
            sep = ";" if j == len(batch) - 1 else ","
            lines.append(f"  {v}{sep}")
        lines.append("")
    
    # ── 9a. Legacy sku 表桥接 ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append(f"-- 9a. legacy sku 表桥接 (goods_id = sku_code = spu_id)")
    lines.append("-- ────────────────────────────────────────────")
    legacy_sku_values = []
    for i, p in enumerate(products):
        spu_id = SPU_START + i
        sku_code = str(spu_id)
        title = escape_sql(p.get('title', '')[:128])
        group_price = float(p.get('group_price', p.get('price', 0)))
        
        legacy_sku_values.append(
            f"('s01','c01','{sku_code}','{title}',{group_price:.2f})"
        )
    
    for batch_start in range(0, len(legacy_sku_values), batch_size):
        batch = legacy_sku_values[batch_start:batch_start + batch_size]
        lines.append("INSERT INTO `sku` (`source`,`channel`,`goods_id`,`goods_name`,`original_price`) VALUES")
        for j, v in enumerate(batch):
            sep = ";" if j == len(batch) - 1 else ","
            lines.append(f"  {v}{sep}")
        lines.append("ON DUPLICATE KEY UPDATE `goods_name`=VALUES(`goods_name`),`original_price`=VALUES(`original_price`);")
        lines.append("")
    
    # ── 9b. sc_sku_activity 桥接 (SKU→活动关联) ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append(f"-- 9b. sc_sku_activity (SKU→拼团活动关联)")
    lines.append("-- ────────────────────────────────────────────")
    sc_values = []
    for i, p in enumerate(products):
        spu_id = SPU_START + i
        sku_code = str(spu_id)
        price = float(p.get('price', 0))
        activity_id = select_activity_id(price)
        
        sc_values.append(f"('s01','c01',{activity_id},'{sku_code}')")
    
    for batch_start in range(0, len(sc_values), batch_size):
        batch = sc_values[batch_start:batch_start + batch_size]
        lines.append("INSERT INTO `sc_sku_activity` (`source`,`channel`,`activity_id`,`goods_id`) VALUES")
        for j, v in enumerate(batch):
            sep = ";" if j == len(batch) - 1 else ","
            lines.append(f"  {v}{sep}")
        lines.append("ON DUPLICATE KEY UPDATE `activity_id`=VALUES(`activity_id`);")
        lines.append("")
    
    # ── 10. 更新 raw 处理状态 ──
    lines.append("-- ────────────────────────────────────────────")
    lines.append("-- 10. 更新 goods_import_raw 处理状态为 SUCCESS")
    lines.append("-- ────────────────────────────────────────────")
    lines.append(f"UPDATE `goods_import_raw` SET `process_status`='SUCCESS', `process_msg`='导入成功: SPU+SKU+图片+映射+桥接' WHERE `task_id`='{TASK_ID}' AND `process_status`='PENDING';")
    lines.append("")
    
    # ── 统计 ──
    cat_stats = {}
    for p in products:
        cat_id = p.get('platform_category_id', 9901)
        cat_stats[cat_id] = cat_stats.get(cat_id, 0) + 1
    
    lines.append("-- ────────────────────────────────────────────")
    lines.append("-- 统计")
    lines.append("-- ────────────────────────────────────────────")
    lines.append(f"-- SPU: {len(products)} 条 (ID {SPU_START}~{SPU_START + len(products) - 1})")
    lines.append(f"-- SKU: {len(products)} 条 (ID {SKU_START}~{SKU_START + len(products) - 1})")
    lines.append(f"-- 图片: {len(img_values)} 条")
    lines.append(f"-- 来源映射: {len(mapping_values)} 条")
    lines.append(f"-- Legacy sku 桥接: {len(legacy_sku_values)} 条")
    lines.append(f"-- sc_sku_activity: {len(sc_values)} 条")
    lines.append(f"-- 分类分布:")
    for cat_id, count in sorted(cat_stats.items()):
        lines.append(f"--   category_id={cat_id}: {count} 条")
    
    with open(OUTPUT_PATH, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines))
    
    return {
        'spu': len(products),
        'sku': len(products),
        'image': len(img_values),
        'mapping': len(mapping_values),
        'legacy_sku': len(legacy_sku_values),
        'sc_activity': len(sc_values),
    }

# ──────────────────────────────────────────────
# 主函数
# ──────────────────────────────────────────────
def main():
    print("=" * 60)
    print("商品导入器: raw → SPU/SKU/图片/映射/桥接")
    print("=" * 60)
    
    # 1. 解析 raw SQL
    print(f"\n[1/5] 加载 raw JSON: {RAW_JSON_PATH}")
    if not os.path.exists(RAW_JSON_PATH):
        print(f"  ✗ 文件不存在！请先运行 crawl_goods.py")
        sys.exit(1)
    products = load_raw_json(RAW_JSON_PATH)
    print(f"  ✓ 加载 {len(products)} 条 raw 数据")
    
    # 2. 清洗
    print(f"\n[2/5] 清洗数据...")
    products = clean(products)
    
    # 3. 去重
    print(f"\n[3/5] 去重...")
    products = dedup(products)
    
    # 4-9. 生成 SQL
    print(f"\n[4/5] 生成 SPU/SKU/图片/映射/桥接 SQL...")
    stats = generate_sql(products)
    
    print(f"\n[5/5] 完成！")
    print(f"\n{'=' * 60}")
    print(f"  SPU:           {stats['spu']:4d} 条")
    print(f"  SKU:           {stats['sku']:4d} 条")
    print(f"  图片:          {stats['image']:4d} 条")
    print(f"  来源映射:      {stats['mapping']:4d} 条")
    print(f"  Legacy sku:    {stats['legacy_sku']:4d} 条")
    print(f"  sc_sku_act:    {stats['sc_activity']:4d} 条")
    print(f"  输出: {OUTPUT_PATH}")
    print(f"{'=' * 60}")

if __name__ == '__main__':
    main()
