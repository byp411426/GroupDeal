#!/usr/bin/env python3
"""
Fix product images (match category with real photos) and prices (reasonable RMB).
Usage: python3 fix_images_prices.py > /tmp/fix_img.sql && mysql -h127.0.0.1 -uroot -p12345678 group_buy_market < /tmp/fix_img.sql
"""
import random
random.seed(99)

def esc(s):
    return str(s).replace("\\", "\\\\").replace("'", "\\'")

# Unsplash real photo IDs by category keyword
UNSPLASH = {
    'phone': ['1511707171634-5f897ff02aa9','1598327105666-5b89351aff97','1580910051074-3eb694886505','1512941937669-90a1b58e7e9c','1567581935884-3349723552ca'],
    'tablet': ['1544244015-0df4b3ffc6b0','1561154464-82e9adf32764','1585790050230-5dd28404ccb9','1546054454-aa26e2b734c7','1589739900243-4b52cd9bd8df'],
    'watch': ['1523275335684-37898b6baf30','1508685096489-7aacd43bd3b1','1434056886845-dac89ffe9b56','1579586337278-3befd40fd17a','1546868871-7041f2a55e12'],
    'earphone': ['1590658268037-6bf12165a8df','1608156639585-b3a032ef9689','1572569511254-d8f925fe2cbb','1484704849700-f032a568e944','1545127398-14699f92334b'],
    'laptop': ['1496181133206-80ce9b88a853','1525547719571-a2d4ac8945e2','1531297484001-80022131f5a1','1541807084-5c52b6b3adef','1603302576837-37561b2e2302'],
    'keyboard': ['1587829741301-dc798b83add3','1618384887929-16ec33fab9ef','1595044426077-d36d9236d54a','1615663245857-ac93bb7c39e7','1589578228447-e1a4e481c6c8'],
    'router': ['1606904825846-647eb07f5be2','1544197150-b99a580bb7a8','1558494949-ef010cbdcc31','1601784551446-20c9e07cdbdb','1544724569-5f546fd6f2b5'],
    'tv': ['1593359677879-a4bb92f829d1','1567690187548-f07b1d7bf5a9','1550009158-9ebf69173e03','1577979749830-f1d742b96791','1467293622093-9f15c96be70f'],
    'fridge': ['1571175443880-49e1d25b2bc5','1584568694244-14fbdf83bd30','1585659722983-3a675dabf23d','1558618666-fcd25c85f82e','1556911220-bff31c812dba'],
    'washer': ['1626806787461-102c1bfaaea1','1610557892470-55d9e80c0bce','1604335399105-a0c585fd81a1','1626806819282-2c1dc01a5e0c','1582735689369-4fe89db7114c'],
    'kitchen': ['1556911220-bff31c812dba','1565452344518-47faca79dc69','1584990347449-a2d4c2c044d2','1585515320310-259814833e62','1590794056226-79ef3a8147e1'],
    'fashion-m': ['1441986300917-64674bd600d8','1445205170230-053b83016050','1523381210434-271e8be1f52b','1489987707025-afc232f7bdaf','1434389677669-e08b4cac3105'],
    'fashion-w': ['1490481651871-ab68de25d43d','1487222477894-8943e31ef7b2','1483985988355-763728e1935b','1469334031218-e382a71b716b','1515886657613-9f3515b0c78f'],
    'shoes': ['1542291026-7eec264c27ff','1560343090-f0409e92791a','1600185365483-26d7a4cc7519','1595950653106-6c9ebd614d3a','1549298916-b41d501d3772'],
    'bag': ['1553062407-98eeb64c6a62','1590874103328-eac38a683ce7','1584917865442-de89df76afd3','1548036328-c9fa89d128fa','1591561954557-26941169b49e'],
    'makeup': ['1596462502278-27bfdc403348','1522335789203-aabd1fc54bc9','1631730359585-38a4935cbec4','1512496015851-a90fb38ba796','1571781926291-c477ebfd024b'],
    'skincare': ['1556228578-8c89e6adf883','1570172619644-dfd03ed5d881','1620916566398-39f1143ab7be','1556228720-195a672e8a03','1585652757141-8837d676fac8'],
    'snack': ['1566478989037-eec170784d0b','1582058091505-f87a2e55a40f','1599490659213-e2b9527bd087','1621939514649-280e2ee25f60','1571115177098-24ec42ed204d'],
    'fruit': ['1568702846914-96b305d2aaeb','1550258987-190a2d41a8ba','1571771894821-ce9b6c11b08e','1560806887-1e4cd0b6cbd6','1610832958506-aa56368176cf'],
    'meat': ['1607623814075-e51df1bdc82f','1603048297172-c92544798d5a','1602470520998-f4a52199a3d6','1558030006-450675393462','1607623814075-e51df1bdc82f'],
    'seafood': ['1615141982883-c7ad0e69fd62','1535140728325-a4d37a0b2800','1559742811-822873691df8','1611599537845-1c7aca0091c0','1611599537907-f2f4b3ac3e17'],
    'baby': ['1519689680058-324335c77eba','1522771930-78848d9293e8','1555252333-9f8e92e65df9','1544367567-0f2fcb009e0b','1566008885218-90abf9200ddb'],
    'home': ['1586023492125-27b2c045efd7','1567016432779-094069958ea5','1555041469-a586c61ea9bc','1584622650111-993a426fbf0a','1503602642458-232111445657'],
    'sport': ['1571019613454-1cb2f99b2d8b','1517836357463-d25dfeac3438','1541534741688-6078c6bfb5c5','1517649763962-0c623066013b','1574680096145-d05b474e2155'],
    'book': ['1481627834876-b7833e8f5570','1544716278-ca5e3f4abd8c','1507003211169-0a1dd7228f2d','1512820790803-83ca734da794','1524578271613-d550eacf6090'],
    'car': ['1492144534655-ae79c964c9d7','1503376780353-7e6692767b70','1552519507-da3b142c6e3d','1609630875171-b1321377ee65','1558618666-fcd25c85f82e'],
    'clean': ['1583947215259-38e31be8751f','1563453392212-326f5e854473','1622560480605-d83c853bc5c3','1585421514738-01798e348b17','1556909212-d5b604d0c90d'],
    'pet': ['1583511655857-d19b40a7a54e','1592194996308-7b43878e84a6','1548199973-03cce0bbc87b','1601758228041-f3b2795255f1','1583337130417-3346a1be7dee'],
    'toy': ['1558060370-d644479cb6f7','1566576912321-d58ddd7a6088','1596461404969-9ae70f2830c1','1610890716171-6b1bb98ffd09','1587654780291-39c9404d746b'],
}

# Map level-2 cat_id to (unsplash_keyword, min_price, max_price)
CAT_MAP = {
    1001: ('phone', 999, 6999),      # 智能手机
    1002: ('tablet', 799, 3999),     # 平板电脑
    1003: ('watch', 99, 1999),       # 智能穿戴
    1004: ('earphone', 9.9, 299),    # 数码配件
    1101: ('laptop', 2999, 12999),   # 笔记本电脑
    1102: ('keyboard', 49, 899),     # 外设配件
    1103: ('router', 89, 2999),      # 网络存储
    1201: ('fridge', 999, 8999),     # 大家电
    1202: ('kitchen', 99, 2999),     # 厨房电器
    1203: ('washer', 199, 4999),     # 生活电器
    1301: ('fashion-m', 49, 599),    # 男装
    1302: ('fashion-w', 59, 699),    # 女装
    1303: ('fashion-m', 19, 199),    # 内衣家居服
    1401: ('shoes', 99, 899),        # 运动鞋
    1402: ('shoes', 79, 599),        # 女鞋
    1403: ('bag', 69, 1999),         # 箱包
    1501: ('skincare', 39, 899),     # 护肤
    1502: ('makeup', 19, 399),       # 彩妆
    1503: ('skincare', 49, 1299),    # 个人护理
    1601: ('snack', 9.9, 99),        # 休闲零食
    1602: ('snack', 9.9, 199),       # 冲调饮品
    1603: ('snack', 19, 199),        # 粮油速食
    1701: ('fruit', 19, 199),        # 时令水果
    1702: ('meat', 29, 299),         # 肉禽蛋品
    1703: ('seafood', 49, 599),      # 海鲜水产
    1801: ('baby', 29, 199),         # 尿裤湿巾
    1802: ('baby', 99, 499),         # 奶粉辅食
    1803: ('baby', 39, 299),         # 童装童鞋
    1901: ('home', 49, 999),         # 床上用品
    1902: ('home', 19, 199),         # 居家收纳
    1903: ('home', 29, 599),         # 家装软饰
    2001: ('kitchen', 49, 599),      # 锅具
    2002: ('kitchen', 29, 399),      # 餐具水具
    2003: ('kitchen', 19, 299),      # 厨房小工具
    2101: ('sport', 99, 3999),       # 健身器材
    2102: ('sport', 99, 1999),       # 户外装备
    2103: ('sport', 49, 599),        # 运动服饰
    2201: ('book', 9.9, 99),         # 图书
    2202: ('book', 9.9, 99),         # 学生文具
    2203: ('book', 9.9, 99),         # 办公用品
    2301: ('car', 49, 999),          # 车内饰品
    2302: ('car', 19, 299),          # 养护清洗
    2303: ('car', 99, 1999),         # 车载电子
    2401: ('clean', 9.9, 99),        # 衣物清洁
    2402: ('clean', 9.9, 99),        # 纸品湿巾
    2403: ('clean', 9.9, 199),       # 口腔清洁
    2501: ('pet', 19, 299),          # 狗狗用品
    2502: ('pet', 19, 299),          # 猫咪用品
    2503: ('pet', 19, 199),          # 宠物清洁
    9901: ('home', 9.9, 199),        # 其他商品
}

def img_url(keyword, seed):
    ids = UNSPLASH.get(keyword, UNSPLASH['home'])
    pid = ids[seed % len(ids)]
    return f"https://images.unsplash.com/photo-{pid}?w=400&h=400&fit=crop&auto=format"

def nice_price(v):
    """Round to nice price endings"""
    for suffix in [9.9, 19.9, 29.9, 39.9, 49.9, 59.9, 69, 79, 89, 99,
                   129, 159, 199, 259, 299, 399, 499, 599, 699, 899,
                   999, 1299, 1599, 1999, 2599, 2999, 3999, 4999, 5999, 6999, 8999, 9999, 12999]:
        if v <= suffix:
            return suffix
    return round(v, -2)

# ── Generate SQL ────────────────────────────────────────────────────
print("SET NAMES utf8mb4;")
print("SET FOREIGN_KEY_CHECKS=0;")
print("")

for cat_id in sorted(CAT_MAP.keys()):
    keyword, pmin, pmax = CAT_MAP[cat_id]
    print(f"-- Category {cat_id} ({keyword})")
    
    # Update goods_spu: main_image, description
    # Use spu_id as seed for consistent image per product
    print(f"""UPDATE goods_spu SET
  main_image = CASE""")
    
    ids = UNSPLASH.get(keyword, UNSPLASH['home'])
    n = len(ids)
    for i in range(n):
        url = f"https://images.unsplash.com/photo-{ids[i]}?w=400&h=400&fit=crop&auto=format"
        print(f"    WHEN MOD(spu_id, {n}) = {i} THEN '{url}'")
    
    print(f"""  END
WHERE category_id = {cat_id};""")
    print("")
    
    # Update goods_image for this category
    print(f"""UPDATE goods_image g JOIN goods_spu s ON g.spu_id = s.spu_id
SET g.image_url = s.main_image
WHERE s.category_id = {cat_id};""")
    print("")
    
    # Update prices: original_price in range, sale = 85%, group = 75%
    print(f"""UPDATE goods_sku k JOIN goods_spu s ON k.spu_id = s.spu_id
SET
  k.original_price = {pmin} + MOD(k.sku_id, {max(int(pmax - pmin), 1)}),
  k.sale_price = ROUND(({pmin} + MOD(k.sku_id, {max(int(pmax - pmin), 1)})) * 0.85, 0),
  k.group_price = ROUND(({pmin} + MOD(k.sku_id, {max(int(pmax - pmin), 1)})) * 0.75, 0)
WHERE s.category_id = {cat_id};""")
    print("")

# Also update legacy sku goods_name (sync from goods_spu)
print("-- Sync legacy sku names")
print("UPDATE sku sk JOIN goods_spu s ON sk.goods_id = s.spu_id SET sk.goods_name = s.goods_name WHERE sk.goods_id BETWEEN 10001 AND 10567;")
print("")

print("SET FOREIGN_KEY_CHECKS=1;")
print("SELECT 'Images and prices fixed!' AS result;")
