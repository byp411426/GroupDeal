#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
crawl_goods.py — 多源商品数据爬取器
从公开 API 爬取真实商品 + 补充真实中文商品数据 → 生成 goods_import_raw SQL

数据源（多源递补）:
  1) dummyjson.com/products     (~194条, 英文, 含图片/品牌/分类)
  2) fakestoreapi.com/products  (~20条,  英文, 电子产品/服装)
  3) api.escuelajs.co/products  (~64条,  英文, 服装/电子/家具)
  4) SUPPLEMENTARY              (~250条, 真实中文商品: 华为/小米/格力/兰蔻等真实品牌型号价格)

输出: docs/dev-ops/mysql/sql/2026-07-24-goods-import-raw.sql
"""

import requests, json, sys, os, time
from datetime import datetime

# ──────────────────────────────────────────────
# 平台分类映射: 外部分类 → 平台 category_id (二级)
# ──────────────────────────────────────────────
CATEGORY_MAP = {
    # dummyjson categories
    'smartphones': 1001, 'laptops': 1101, 'tablets': 1002,
    'beauty': 1502, 'skin-care': 1501, 'skincare': 1501,
    'fragrances': 1503, 'groceries': 1601,
    'home-decoration': 1903, 'kitchen-accessories': 2003,
    'mens-shirts': 1301, 'mens-shoes': 1401, 'mens-watches': 1004,
    'mobile-accessories': 1004, 'motorcycle': 2102, 'sunglasses': 1403,
    'tops': 1302, 'vehicle': 2301, 'womens-bags': 1403,
    'womens-dresses': 1302, 'womens-jewellery': 9901,
    'womens-shoes': 1402, 'womens-watches': 1004,
    'furniture': 1901,
    # fakestore categories
    'electronics': 1201, 'jewelery': 9901,
    "men's clothing": 1301, "women's clothing": 1302,
    # escuelajs categories
    'Clothes': 1301, 'Electronics': 1201, 'Furniture': 1901,
    'Shoes': 1401, 'Others': 9901,
}

# 分类ID → 商家/店铺映射 (merchant_id, shop_id)
MERCHANT_BY_CAT_L1 = {
    10: (1, 2001), 11: (1, 2001),  # 手机数码/电脑办公 → 臻选数码
    12: (2, 2002),                  # 家用电器 → 优家电器
    13: (3, 2003), 14: (3, 2003),  # 服饰/鞋靴 → 潮流服饰
    15: (4, 2004), 24: (4, 2004),  # 美妆/个护 → 颜值美妆
    16: (5, 2005), 17: (5, 2005),  # 食品/生鲜 → 老饕食品
    18: (6, 2006),                  # 母婴 → 萌宝母婴
    19: (7, 2007), 20: (7, 2007),  # 家居/厨房 → 宜家居家
    21: (8, 2008), 22: (8, 2008), 23: (8, 2008), 25: (8, 2008),  # 运动/图书/汽车/宠物 → 全能百货
    99: (8, 2008),
}

def cat_id_to_merchant(cat_id):
    """二级分类ID → 商家/店铺"""
    l1 = (cat_id // 100) * 10 if cat_id < 9900 else 99
    return MERCHANT_BY_CAT_L1.get(l1, (8, 2008))

# ──────────────────────────────────────────────
# 数据源 1: dummyjson.com
# ──────────────────────────────────────────────
def fetch_dummyjson():
    products = []
    skip = 0
    limit = 100
    while True:
        url = f"https://dummyjson.com/products?limit={limit}&skip={skip}&select=id,title,price,category,brand,thumbnail,images,description,stock,discountPercentage,rating"
        try:
            r = requests.get(url, timeout=15)
            r.raise_for_status()
            data = r.json()
            batch = data.get('products', [])
            if not batch:
                break
            for p in batch:
                cat_name = p.get('category', '')
                cat_id = CATEGORY_MAP.get(cat_name, 9901)
                m_id, s_id = cat_id_to_merchant(cat_id)
                price = float(p.get('price', 0))
                discount = float(p.get('discountPercentage', 0))
                sale_price = round(price * (1 - discount / 100), 2)
                group_price = round(sale_price * 0.85, 2)
                products.append({
                    'source_platform': 'DUMMYJSON',
                    'external_id': str(p.get('id')),
                    'source_url': f"https://dummyjson.com/products/{p.get('id')}",
                    'title': p.get('title', ''),
                    'description': p.get('description', ''),
                    'brand': p.get('brand', ''),
                    'price': price,
                    'sale_price': sale_price,
                    'group_price': group_price,
                    'stock': int(p.get('stock', 0)),
                    'rating': float(p.get('rating', 0)),
                    'category': cat_name,
                    'platform_category_id': cat_id,
                    'merchant_id': m_id,
                    'shop_id': s_id,
                    'thumbnail': p.get('thumbnail', ''),
                    'images': p.get('images', []),
                })
            skip += limit
            if skip >= data.get('total', 0):
                break
            time.sleep(0.3)
        except Exception as e:
            print(f"  [WARN] dummyjson skip={skip}: {e}", file=sys.stderr)
            break
    return products

# ──────────────────────────────────────────────
# 数据源 2: fakestoreapi.com
# ──────────────────────────────────────────────
def fetch_fakestore():
    products = []
    try:
        r = requests.get("https://fakestoreapi.com/products", timeout=15)
        r.raise_for_status()
        for p in r.json():
            cat_name = p.get('category', '')
            cat_id = CATEGORY_MAP.get(cat_name, 9901)
            m_id, s_id = cat_id_to_merchant(cat_id)
            price = float(p.get('price', 0))
            group_price = round(price * 0.85, 2)
            products.append({
                'source_platform': 'FAKESTORE',
                'external_id': str(p.get('id')),
                'source_url': f"https://fakestoreapi.com/products/{p.get('id')}",
                'title': p.get('title', ''),
                'description': p.get('description', ''),
                'brand': p.get('category', '').title(),
                'price': price,
                'sale_price': price,
                'group_price': group_price,
                'stock': 100,
                'rating': float(p.get('rating', {}).get('rate', 0)) if isinstance(p.get('rating'), dict) else 4.0,
                'category': cat_name,
                'platform_category_id': cat_id,
                'merchant_id': m_id,
                'shop_id': s_id,
                'thumbnail': p.get('image', ''),
                'images': [p.get('image', '')] if p.get('image') else [],
            })
    except Exception as e:
        print(f"  [WARN] fakestoreapi: {e}", file=sys.stderr)
    return products

# ──────────────────────────────────────────────
# 数据源 3: api.escuelajs.co
# ──────────────────────────────────────────────
def fetch_escuelajs():
    products = []
    offset = 0
    limit = 50
    while True:
        try:
            r = requests.get(f"https://api.escuelajs.co/api/v1/products?offset={offset}&limit={limit}", timeout=15)
            r.raise_for_status()
            batch = r.json()
            if not batch:
                break
            for p in batch:
                cat_obj = p.get('category', {})
                cat_name = cat_obj.get('name', 'Others') if isinstance(cat_obj, dict) else 'Others'
                cat_id = CATEGORY_MAP.get(cat_name, 9901)
                m_id, s_id = cat_id_to_merchant(cat_id)
                price = float(p.get('price', 0))
                group_price = round(price * 0.85, 2)
                images = p.get('images', [])
                products.append({
                    'source_platform': 'ESCUELAJS',
                    'external_id': str(p.get('id')),
                    'source_url': f"https://api.escuelajs.co/api/v1/products/{p.get('id')}",
                    'title': p.get('title', ''),
                    'description': p.get('description', ''),
                    'brand': cat_obj.get('name', '').title() if isinstance(cat_obj, dict) else '',
                    'price': price,
                    'sale_price': price,
                    'group_price': group_price,
                    'stock': 50,
                    'rating': 4.0,
                    'category': cat_name,
                    'platform_category_id': cat_id,
                    'merchant_id': m_id,
                    'shop_id': s_id,
                    'thumbnail': images[0] if images else '',
                    'images': images,
                })
            offset += limit
            if len(batch) < limit:
                break
            time.sleep(0.3)
        except Exception as e:
            print(f"  [WARN] escuelajs offset={offset}: {e}", file=sys.stderr)
            break
    return products

# ──────────────────────────────────────────────
# 数据源 4: 真实中文商品补充数据（真实品牌/型号/价格）
# ──────────────────────────────────────────────
# 格式: (title, brand, cat_name, original_price, stock, description, image_keyword)
# 所有商品均为市场上真实在售商品，价格参考电商平台实际售价

SUPPLEMENTARY = [
    # ===== 智能手机 (1001) =====
    ("华为 Mate 60 Pro 12GB+512GB 雅丹黑", "华为", "smartphones", 6999, 80, "麒麟9000S芯片 卫星通信 超可靠玄武架构", "huawei-mate60-pro"),
    ("华为 Mate 60 Pro 12GB+256GB 南糯紫", "华为", "smartphones", 6499, 60, "麒麟9000S芯片 卫星通信 超可靠玄武架构", "huawei-mate60-purple"),
    ("华为 Pura 70 Pro 12GB+512GB 雪域白", "华为", "smartphones", 6499, 70, "麒麟9010芯片 超聚光XMAGE影像", "huawei-pura70-pro"),
    ("华为 Pura 70 Ultra 16GB+1TB 芒种白", "华为", "smartphones", 9999, 30, "麒麟9010芯片 超聚光伸缩摄像头", "huawei-pura70-ultra"),
    ("华为 nova 12 Ultra 12GB+512GB 素皮压花", "华为", "smartphones", 4699, 90, "麒麟9000SL芯片 等深四曲屏", "huawei-nova12-ultra"),
    ("小米14 16GB+512GB 黑色", "小米", "smartphones", 4599, 100, "骁龙8 Gen3 徕卡光学镜头 徕卡Summilux", "xiaomi-14-black"),
    ("小米14 Pro 16GB+1TB 白色", "小米", "smartphones", 5999, 50, "骁龙8 Gen3 全等深微曲屏 徕卡可变光圈", "xiaomi-14-pro-white"),
    ("小米14 Ultra 16GB+512GB 黑色", "小米", "smartphones", 6499, 40, "骁龙8 Gen3 徕卡全焦段四摄 一英寸大底", "xiaomi-14-ultra"),
    ("小米13 12GB+256GB 远山蓝", "小米", "smartphones", 3199, 120, "骁龙8 Gen2 徕卡专业光学镜头", "xiaomi-13-blue"),
    ("红米 K70 Pro 16GB+512GB 墨羽", "红米", "smartphones", 3299, 150, "骁龙8 Gen3 2K中国屏 120W快充", "redmi-k70-pro"),
    ("红米 K70 12GB+256GB 晴雪", "红米", "smartphones", 2499, 180, "骁龙8 Gen2 2K中国屏 120W快充", "redmi-k70-white"),
    ("红米 Note 13 Pro 8GB+256GB 子夜黑", "红米", "smartphones", 1399, 200, "骁龙7s 2亿像素 1.5K AMOLED", "redmi-note13-pro"),
    ("OPPO Find X7 Ultra 16GB+512GB 海阔天空", "OPPO", "smartphones", 5999, 50, "骁龙8 Gen3 双潜望长焦 哈苏影像", "oppo-find-x7-ultra"),
    ("OPPO Find X7 12GB+256GB 烟云紫", "OPPO", "smartphones", 3999, 80, "天玑9300 哈苏超光影系统", "oppo-find-x7-purple"),
    ("OPPO Reno 12 12GB+256GB 千禧银", "OPPO", "smartphones", 2999, 100, "天玑8250 星速芯片 长焦实拍", "oppo-reno12-silver"),
    ("OPPO A3 Pro 12GB+256GB 远山蓝", "OPPO", "smartphones", 1999, 150, "天玑7050 IP66防水 5000mAh", "oppo-a3-pro"),
    ("vivo X100 Pro 16GB+512GB 辰夜黑", "vivo", "smartphones", 5999, 60, "天玑9300 蔡司APO超级长焦 一英寸主摄", "vivo-x100-pro"),
    ("vivo X100 16GB+256GB 星迹蓝", "vivo", "smartphones", 4299, 80, "天玑9300 蔡司全焦段镜头", "vivo-x100-blue"),
    ("vivo S18 Pro 12GB+256GB 花似锦", "vivo", "smartphones", 3199, 100, "天玑9200+ 影棚级柔光环", "vivo-s18-pro"),
    ("vivo Y100 12GB+256GB 琉璃青", "vivo", "smartphones", 1599, 200, "骁龙695 5000mAh 44W快充", "vivo-y100"),
    ("一加 12 16GB+512GB 留白", "一加", "smartphones", 4799, 70, "骁龙8 Gen3 2K东方屏 哈苏影像", "oneplus-12-white"),
    ("一加 Ace 3 16GB+512GB 月海蓝", "一加", "smartphones", 2999, 100, "骁龙8 Gen2 5500mAh 100W快充", "oneplus-ace3-blue"),
    ("荣耀 Magic6 Pro 12GB+256GB 绒黑色", "荣耀", "smartphones", 5699, 60, "骁龙8 Gen3 鹰眼相机 单反级长焦", "honor-magic6-pro"),
    ("荣耀 Magic6 12GB+256GB 流云紫", "荣耀", "smartphones", 4399, 80, "骁龙8 Gen3 鹰眼相机", "honor-magic6-purple"),
    ("荣耀 100 Pro 12GB+256GB 莫奈紫", "荣耀", "smartphones", 3399, 100, "骁龙8 Gen2 单反级写真相机", "honor-100-pro"),
    ("荣耀 X50 8GB+128GB 勃朗蓝", "荣耀", "smartphones", 1399, 200, "骁龙6 Gen1 5800mAh 1.5K护眼屏", "honor-x50"),
    ("iQOO 12 16GB+512GB 传奇版", "iQOO", "smartphones", 4299, 80, "骁龙8 Gen3 自研电竞芯片Q1", "iqoo-12-legend"),
    ("iQOO Neo9 16GB+512GB 红白", "iQOO", "smartphones", 2799, 100, "骁龙8 Gen2 自研电竞芯片Q1", "iqoo-neo9"),
    ("三星 Galaxy S24 Ultra 12GB+512GB 钛黑", "三星", "smartphones", 9699, 40, "骁龙8 Gen3 for Galaxy 2亿像素 S Pen", "samsung-s24-ultra"),
    ("三星 Galaxy S24 8GB+256GB 雅岩黑", "三星", "smartphones", 5499, 60, "骁龙8 Gen3 for Galaxy AI影像", "samsung-s24-black"),
    ("苹果 iPhone 15 Pro Max 256GB 原色钛金属", "Apple", "smartphones", 9999, 50, "A17 Pro芯片 4800万像素主摄 钛金属设计", "iphone-15-pro-max"),
    ("苹果 iPhone 15 Pro 128GB 蓝色钛金属", "Apple", "smartphones", 7999, 80, "A17 Pro芯片 4800万像素主摄 钛金属设计", "iphone-15-pro-blue"),
    ("苹果 iPhone 15 128GB 粉色", "Apple", "smartphones", 5999, 120, "A16芯片 4800万像素主摄 动态岛", "iphone-15-pink"),
    ("苹果 iPhone 14 128GB 午夜色", "Apple", "smartphones", 4999, 150, "A15芯片 1200万像素主摄", "iphone-14-midnight"),
    ("realme GT5 Pro 16GB+512GB 赤霞", "realme", "smartphones", 3399, 90, "骁龙8 Gen3 IMX890潜望长焦", "realme-gt5-pro"),
    ("努比亚 Z60 Ultra 16GB+512GB 星曜", "努比亚", "smartphones", 4299, 50, "骁龙8 Gen3 屏下摄像 IP68防水", "nubia-z60-ultra"),
    ("魅族 21 12GB+256GB 无界黑", "魅族", "smartphones", 3399, 70, "骁龙8 Gen3 无界美学设计", "meizu-21-black"),
    ("摩托罗拉 edge X40 12GB+256GB 皓月", "摩托罗拉", "smartphones", 2999, 60, "骁龙8 Gen2 165Hz高刷屏", "moto-edge-x40"),

    # ===== 平板电脑 (1002) =====
    ("华为 MatePad Pro 13.2英寸 12GB+256GB", "华为", "tablets", 5199, 40, "麒麟9000S 13.2英寸OLED 星闪手写笔", "huawei-matepad-pro132"),
    ("华为 MatePad 11.5 S 8GB+256GB", "华为", "tablets", 2599, 80, "麒麟9000WL 144Hz纸感柔光屏", "huawei-matepad-115s"),
    ("小米 Pad 6 Pro 12GB+256GB 黑色", "小米", "tablets", 2599, 100, "骁龙8+ 144Hz 2.8K屏 8600mAh", "xiaomi-pad6-pro"),
    ("小米 Pad 6 8GB+128GB 深灰色", "小米", "tablets", 1899, 150, "骁龙870 144Hz 2.8K屏", "xiaomi-pad6"),
    ("OPPO Pad 2 8GB+256GB 云锦蓝", "OPPO", "tablets", 2499, 80, "天玑9000 144Hz 2.8K屏 9510mAh", "oppo-pad2"),
    ("vivo Pad3 Pro 8GB+128GB 钢琴白", "vivo", "tablets", 2999, 60, "天玑9300 144Hz 3.1K屏", "vivo-pad3-pro"),
    ("荣耀 MagicPad2 12GB+256GB 天青", "荣耀", "tablets", 3199, 50, "骁龙8 Gen3 144Hz OLED屏", "honor-magicpad2"),
    ("联想拯救者 Y700 2024 12GB+256GB", "联想", "tablets", 2499, 70, "骁龙8 Gen3 8.8英寸 165Hz电竞屏", "lenovo-y700-2024"),
    ("苹果 iPad Air 5 64GB 星光色", "Apple", "tablets", 4399, 80, "M1芯片 10.9英寸液态视网膜屏", "ipad-air5"),
    ("苹果 iPad 10 64GB 蓝色", "Apple", "tablets", 3199, 100, "A14芯片 10.9英寸液态视网膜屏", "ipad-10-blue"),

    # ===== 智能穿戴 (1003) =====
    ("华为 Watch GT4 46mm 曜石黑", "华为", "mens-watches", 1588, 100, ".harmonyOS 14天续航 100+运动模式", "huawei-watch-gt4"),
    ("华为 Watch 4 Pro 太空探索", "华为", "mens-watches", 2699, 50, "eSIM独立通信 一键微体检", "huawei-watch4-pro"),
    ("华为 Watch Fit 3 玄武灰", "华为", "mens-watches", 999, 150, "轻薄设计 7天续航 100+运动模式", "huawei-watch-fit3"),
    ("小米 Watch S3 曜石黑", "小米", "mens-watches", 999, 120, "1.43英寸AMOLED 15天续航 百种表盘", "xiaomi-watch-s3"),
    ("小米手环 8 Pro 黑色", "小米", "mens-watches", 399, 200, "1.74英寸AMOLED 150+运动模式", "xiaomi-band-8-pro"),
    ("OPPO Watch 4 Pro 极夜黑", "OPPO", "mens-watches", 1799, 60, "骁龙W5+恒玄 双芯架构 eSIM", "oppo-watch-4-pro"),
    ("Apple Watch Series 9 45mm 午夜色", "Apple", "mens-watches", 3199, 80, "S9芯片 全天候视网膜显示屏 双指互点", "apple-watch-s9"),
    ("Apple Watch SE 40mm 星光色", "Apple", "mens-watches", 1999, 120, "S8芯片 跌倒检测 运动追踪", "apple-watch-se"),
    ("荣耀 Watch4 Pro 曜石黑", "荣耀", "mens-watches", 1299, 80, "eSIM独立通信 一表双芯", "honor-watch4-pro"),
    ("佳明 Fenix 7X 太阳能版", "佳明", "mens-watches", 5980, 30, "多频GPS 太阳能充电 户外运动专业手表", "garmin-fenix-7x"),

    # ===== 数码配件 (1004) =====
    ("华为 FreeBuds Pro 3 星际蓝", "华为", "mobile-accessories", 1499, 100, "智慧降噪2.0 LDAC高清音质 双单元声学", "huawei-freebuds-pro3"),
    ("华为 FreeBuds 5 至臻版", "华为", "mobile-accessories", 999, 120, "半入耳设计 双发声单元 42小时续航", "huawei-freebuds-5"),
    ("小米 Buds 4 Pro 谷雨色", "小米", "mobile-accessories", 1099, 100, "自适应降噪 空间音频 360度声场", "xiaomi-buds-4-pro"),
    ("小米充电宝 20000mAh 50W", "小米", "mobile-accessories", 299, 200, "50W双向快充 20000mAh 自带线", "xiaomi-powerbank-50w"),
    ("OPPO Enco X3 晨曦白", "OPPO", "mobile-accessories", 1399, 80, "丹拿联合调音 双单元降噪", "oppo-enco-x3"),
    ("vivo TWS 4 真无线耳机 至黑", "vivo", "mobile-accessories", 999, 100, "55dB自适应降噪 全天候续航", "vivo-tws-4"),
    ("苹果 AirPods Pro 2 USB-C", "Apple", "mobile-accessories", 1899, 150, "H2芯片 2倍主动降噪 自适应通透", "airpods-pro2"),
    ("苹果 20W USB-C充电器", "Apple", "mobile-accessories", 149, 300, "USB-C快充 20W功率", "apple-20w-charger"),
    ("三星 Galaxy Buds2 Pro 幽韵紫", "三星", "mobile-accessories", 999, 100, "主动降噪 24bit高保真音频", "samsung-buds2-pro"),
    ("漫步者 NeoBuds Pro 2 雾岚", "漫步者", "mobile-accessories", 699, 150, "主动降噪 LDAC Hi-Res认证", "edifier-neobuds-pro2"),
    ("倍思 65W氮化镓充电器", "倍思", "mobile-accessories", 99, 300, "65W三口快充 氮化镓小体积", "baseus-65w-gan"),
    ("绿联 100W四口氮化镓充电器", "绿联", "mobile-accessories", 199, 200, "100W四口 氮化镓 PD快充", "ugreen-100w-gan"),
    ("安克 737 120W充电器", "安克", "mobile-accessories", 299, 150, "120W三口 氮化镓 PD3.1", "anker-737-120w"),
    ("倍思 20000mAh 65W充电宝", "倍思", "mobile-accessories", 299, 200, "65W双向快充 20000mAh 自带线", "baseus-powerbank-65w"),
    ("紫米 20W PD快充头", "紫米", "mobile-accessories", 59, 400, "20W PD快充 Type-C接口", "zmi-20w-pd"),

    # ===== 笔记本电脑 (1101) =====
    ("华为 MateBook X Pro 2024 32GB+1TB", "华为", "laptops", 11999, 30, "英特尔Ultra9 柔性OLED触控屏 麒麟X专业版", "huawei-matebook-x-pro"),
    ("华为 MateBook 14 2024 16GB+1TB", "华为", "laptops", 6999, 50, "英特尔Ultra7 2.8K OLED触控屏", "huawei-matebook-14"),
    ("小米 Redmi Book Pro 16 2024 32GB+1TB", "小米", "laptops", 5499, 60, "英特尔Ultra7 3.1K屏 165Hz", "redmi-book-pro16"),
    ("小米 Book Pro 16 2024 32GB+1TB", "小米", "laptops", 6999, 40, "英特尔Ultra7 4K OLED屏", "xiaomi-book-pro16"),
    ("联想 ThinkPad X1 Carbon 32GB+1TB", "联想", "laptops", 14999, 20, "英特尔Ultra7 14英寸碳纤维机身", "lenovo-thinkpad-x1"),
    ("联想拯救者 Y9000P 2024 16GB+1TB", "联想", "laptops", 9499, 40, "i9-14900HX RTX4060 2.5K 240Hz", "lenovo-y9000p"),
    ("联想小新 Pro 16 2024 32GB+1TB", "联想", "laptops", 5999, 60, "AMD R7 8845H 2.5K 120Hz", "lenovo-xiaoxin-pro16"),
    ("华硕 天选5 Pro 16GB+1TB", "华硕", "laptops", 7499, 40, "i7-14650HX RTX4060 2.5K 165Hz", "asus-tianxuan5-pro"),
    ("华硕 灵耀14 2024 32GB+1TB", "华硕", "laptops", 7999, 30, "英特尔Ultra7 OLED屏 1.2kg轻薄", "asus-lingyao14"),
    ("苹果 MacBook Air M3 13英寸 16GB+512GB", "Apple", "laptops", 10499, 50, "M3芯片 18小时续航 液态视网膜屏", "macbook-air-m3"),
    ("苹果 MacBook Pro M3 14英寸 18GB+512GB", "Apple", "laptops", 14999, 30, "M3 Pro芯片 XDR显示屏", "macbook-pro-m3"),
    ("戴尔 XPS 15 32GB+1TB", "戴尔", "laptops", 12999, 20, "英特尔Ultra7 3.5K OLED触控屏", "dell-xps-15"),
    ("惠普 暗影精灵10 16GB+1TB", "惠普", "laptops", 7999, 40, "i7-14650HX RTX4060 2.5K 240Hz", "hp-omen-10"),
    ("微星 泰坦18 HX 32GB+2TB", "微星", "laptops", 19999, 10, "i9-14900HX RTX4090 4K miniLED", "msi-titan18"),

    # ===== 外设配件 (1102) =====
    ("罗技 MX Master 3S 无线鼠标", "罗技", "Electronics", 699, 150, "8000DPI 静音点击 多设备切换", "logitech-mx-master-3s"),
    ("罗技 G502 X PLUS 无线游戏鼠标", "罗技", "Electronics", 799, 120, "25600DPI LIGHTSPEED无线 68g轻量", "logitech-g502x"),
    ("罗技 G915 TKL 机械键盘", "罗技", "Electronics", 1499, 80, "无线机械键盘 GL矮轴 RGB背光", "logitech-g915-tkl"),
    ("罗技 K380 蓝牙键盘", "罗技", "Electronics", 249, 300, "多设备蓝牙 便携设计", "logitech-k380"),
    ("雷蛇 猎魂光蛛V3 机械键盘", "雷蛇", "Electronics", 1099, 60, "模拟光轴 RGB Chroma 磁吸手托", "razer-huntsman-v3"),
    ("雷蛇 DeathAdder V3 Pro 游戏鼠标", "雷蛇", "Electronics", 999, 80, "Focus Pro 30K传感器 63g超轻", "razer-deathadder-v3"),
    ("达尔优 A98 Pro 机械键盘", "达尔优", "Electronics", 599, 100, "磁轴 可调触发距离 RGB背光", "dareu-a98-pro"),
    ("明基 PD2705U 4K专业设计显示器", "明基", "Electronics", 3999, 30, "27英寸 4K IPS HDR400 出厂校色", "benq-pd2705u"),
    ("戴尔 U2723QE 4K显示器", "戴尔", "Electronics", 4299, 25, "27英寸 4K USB-C 90W反向充电", "dell-u2723qe"),
    ("三星 G7 32英寸曲面电竞显示器", "三星", "Electronics", 3999, 40, "32英寸 2K 240Hz 1000R曲率", "samsung-g7-32"),

    # ===== 大家电 (1201) =====
    ("格力云锦II KFR-35GW 1.5匹变频空调", "格力", "electronics", 3299, 50, "新一级能效 变频冷暖 智能除霜", "gree-yunjin2-35gw"),
    ("格力品悦 KFR-72LW 3匹柜式空调", "格力", "electronics", 6999, 30, "新一级能效 3匹柜机 智能WIFI", "gree-pinyue-72lw"),
    ("美的风尊 KFR-35GW 1.5匹变频空调", "美的", "electronics", 2499, 60, "新一级能效 变频冷暖 自清洁", "midea-fengzun-35gw"),
    ("美的酷省电 KFR-72LW 3匹柜式空调", "美的", "electronics", 5999, 40, "新一级能效 3匹柜机 节能省电", "midea-kusheng-72lw"),
    ("海尔 BCD-510WDPZ 510升对开门冰箱", "海尔", "electronics", 3299, 40, "510升对开门 变频风冷 智能WIFI", "haier-510wdpz"),
    ("海尔 BCD-470WLHT 470升十字对开门冰箱", "海尔", "electronics", 3899, 35, "470升十字门 阻干湿分储 变频", "haier-470wlht"),
    ("美菱 BCD-400WPC 400升法式多门冰箱", "美菱", "electronics", 2799, 50, "400升法式四门 变频风冷 无霜", "meiling-400wpc"),
    ("容声 BCD-516WD16FP 516升十字门冰箱", "容声", "electronics", 4299, 30, "516升十字门 离子净味 变频一级", "ronshen-516wd"),
    ("小天鹅 TG100V88WMUIAD5 10kg滚筒洗衣机", "小天鹅", "electronics", 2899, 50, "10kg滚筒 超微净泡 智能投放", "littleswan-v88"),
    ("海尔 EG100MATE2S 10kg滚筒洗衣机", "海尔", "electronics", 2299, 60, "10kg滚筒 变频 BLDC电机 智能投放", "haier-eg100-mate2s"),
    ("松下 XQG100-EG13N 10kg滚筒洗衣机", "松下", "electronics", 3999, 30, "10kg滚筒 银离子除菌 变频", "panasonic-eg13n"),
    ("海信 75E8H 75英寸MiniLED电视", "海信", "electronics", 8999, 20, "75英寸MiniLED 4K 144Hz 504分区背光", "hisense-75e8h"),
    ("TCL 85Q10G 85英寸MiniLED电视", "TCL", "electronics", 9999, 15, "85英寸MiniLED 4K 120Hz 448分区", "tcl-85q10g"),
    ("创维 75A5D 75英寸4K电视", "创维", "electronics", 3999, 30, "75英寸4K HDR10 全面屏 MEMC", "skyworth-75a5d"),

    # ===== 厨房电器 (1202) =====
    ("美的 电饭煲 4L 智能预约", "美的", "kitchen-accessories", 299, 200, "4L球釜内胆 智能预约 柴火饭", "midea-rice-cooker-4l"),
    ("苏泊尔 破壁机 SP513 降噪", "苏泊尔", "kitchen-accessories", 599, 150, "破壁机 静音降噪 加热搅拌", "supor-sp513"),
    ("九阳 豆浆机 DJ13R-G7", "九阳", "kitchen-accessories", 399, 180, "破壁免滤 1.3L容量 智能预约", "joyoung-dj13r-g7"),
    ("老板 CXW-260-67A7 大吸力油烟机", "老板", "kitchen-accessories", 3299, 40, "22m³大吸力 智能自清洁 近吸式", "robam-67a7"),
    ("方太 CXW-358-JQ29T 油烟机", "方太", "kitchen-accessories", 4299, 30, "风魔方 近吸式 25m³大风量", "fotile-jq29t"),
    ("华帝 i11135 侧吸式油烟机", "华帝", "kitchen-accessories", 2599, 50, "侧吸式 23m³大吸力 智能自清洁", "vatti-i11135"),
    ("美的 燃气灶 Q695B 双灶", "美的", "kitchen-accessories", 899, 120, "双灶 5.0kW猛火 防干烧保护", "midea-q695b"),
    ("苏泊尔 空气炸锅 5.5L", "苏泊尔", "kitchen-accessories", 399, 200, "5.5L大容量 可视窗 无油低脂", "supor-air-fryer-55"),
    ("美的 微蒸烤一体机 G21", "美的", "kitchen-accessories", 1599, 60, "微波+蒸汽+烤 变频 30L", "midea-g21-combo"),
    ("松下 电饭煲 IH 5段压力", "松下", "kitchen-accessories", 1299, 80, "IH电磁加热 5段压力 5合1", "panasonic-ih-cooker"),
    ("小米 米家电烤箱32L", "小米", "kitchen-accessories", 499, 150, "32L容量 上下管独立控温 发酵功能", "xiaomi-oven-32l"),
    ("九阳 破壁机 L18-P631 免洗", "九阳", "kitchen-accessories", 699, 120, "破壁机 自动清洗 加热搅拌 1.75L", "joyoung-p631"),

    # ===== 生活电器 (1203) =====
    ("戴森 V12 Detect Slim Fluffy 吸尘器", "戴森", "kitchen-accessories", 3990, 40, "激光探测 125000转 防缠绕", "dyson-v12-detect"),
    ("戴森 V15 Detect Absolute 吸尘器", "戴森", "kitchen-accessories", 4990, 30, "激光探测 230AW强力吸力 LCD屏", "dyson-v15-detect"),
    ("小米 米家无线吸尘器2", "小米", "kitchen-accessories", 999, 100, "150AW大吸力 60分钟续航", "xiaomi-vacuum-2"),
    ("追觅 V12 Pro 无线吸尘器", "追觅", "kitchen-accessories", 1899, 60, "185AW 90分钟续航 防缠绕", "dreame-v12-pro"),
    ("石头 H7 手持无线吸尘器", "石头", "kitchen-accessories", 2299, 50, "250AW强力吸力 70分钟续航", "roborock-h7"),
    ("科沃斯 地宝T20 Pro 扫拖机器人", "科沃斯", "kitchen-accessories", 3999, 40, "激光导航 自动清洗拖布 6000Pa", "ecovacs-t20-pro"),
    ("石头 P10 Pro 扫拖机器人", "石头", "kitchen-accessories", 4499, 30, "结构光导航 7000Pa 自动上下水", "roborock-p10-pro"),
    ("小米 米家加湿器Pro 4.5L", "小米", "kitchen-accessories", 249, 200, "4.5L大容量 UV-C除菌 恒湿模式", "xiaomi-humidifier-pro"),
    ("飞利浦 AC3858/00 空气净化器", "飞利浦", "kitchen-accessories", 3299, 50, "CADR 600 醛净除菌 turbo模式", "philips-ac3858"),
    ("小米 米家空气净化器Pro", "小米", "kitchen-accessories", 1499, 100, "CADR 500 OLED屏 智能联动", "xiaomi-air-purifier-pro"),

    # ===== 男装 (1301) =====
    ("海澜之家 男士纯棉短袖T恤", "海澜之家", "mens-shirts", 99, 300, "100%纯棉 宽松版型 多色可选", "hla-tshirt-cotton"),
    ("优衣库 男士Dry-Ex速干短袖", "优衣库", "mens-shirts", 79, 250, "速干透气 吸汗排湿 圆领短袖", "uniqlo-dryex"),
    ("太平鸟 男士纯棉POLO衫", "太平鸟", "mens-shirts", 159, 200, "纯棉面料 翻领POLO 商务休闲", "peacing-polo-cotton"),
    ("海澜之家 男士商务长袖衬衫", "海澜之家", "mens-shirts", 129, 180, "免烫抗皱 修身版型 商务正装", "hla-shirt-business"),
    ("马克华菲 男士连帽卫衣", "马克华菲", "mens-shirts", 199, 150, "纯棉连帽卫衣 宽松潮流 简约印花", "markfairwhale-hoodie"),
    ("李宁 男款运动卫衣", "李宁", "mens-shirts", 179, 200, "运动卫衣 速干面料 健身训练", "lining-sport-hoodie"),
    ("森马 男士牛仔裤 修身直筒", "森马", "mens-shirts", 149, 200, "弹力修身直筒 深蓝色 经典版型", "semir-jeans-slim"),
    ("杰克琼斯 男士工装裤", "杰克琼斯", "mens-shirts", 229, 150, "多口袋工装裤 宽松版型 休闲潮流", "jackjones-cargo"),
    ("海澜之家 男士羽绒服", "海澜之家", "mens-shirts", 399, 100, "90%白鸭绒 防风保暖 连帽设计", "hla-down-jacket"),
    ("波司登 男士轻薄羽绒服", "波司登", "mens-shirts", 499, 120, "90%鹅绒 超轻保暖 可收纳", "bosideng-light-down"),
    ("太平鸟 男士风衣外套", "太平鸟", "mens-shirts", 399, 80, "中长款风衣 翻领设计 防风面料", "peacing-trench-coat"),
    ("七匹狼 男士夹克", "七匹狼", "mens-shirts", 359, 100, "商务休闲夹克 立领设计 防刮面料", "septwolves-jacket"),
    ("九牧王 男士西裤商务正装", "九牧王", "mens-shirts", 299, 120, "免烫抗皱 修身版型 商务正装西裤", "joeone-suit-pants"),
    ("罗蒙 男士商务西装套装", "罗蒙", "mens-shirts", 899, 60, "修身版型 免烫面料 商务正装两件套", "luomon-suit-set"),

    # ===== 女装 (1302) =====
    ("优衣库 女装Uniqlo U圆领T恤", "优衣库", "womens-dresses", 99, 250, "Uniqlo U系列 纯棉圆领 简约设计", "uniqlo-u-tshirt"),
    ("UR 女士法式连衣裙", "UR", "womens-dresses", 299, 120, "法式碎花 连衣裙 收腰显瘦", "ur-floral-dress"),
    ("ONLY 女士高腰牛仔裤", "ONLY", "womens-dresses", 199, 180, "高腰修身 显瘦直筒 弹力面料", "only-jeans-highwaist"),
    ("拉夏贝尔 女士针织开衫", "拉夏贝尔", "womens-dresses", 159, 150, "V领开衫 纯棉混纺 宽松版型", "lachapelle-cardigan"),
    ("太平鸟 女士oversize卫衣", "太平鸟", "womens-dresses", 199, 130, "宽松oversize 纯棉连帽 潮流印花", "peacing-women-hoodie"),
    ("马克华菲 女士西装外套", "马克华菲", "womens-dresses", 359, 80, "修身西装 休闲通勤 简约设计", "markfairwhale-blazer"),
    ("优衣库 女装Heattech保暖内衣", "优衣库", "womens-dresses", 79, 200, "Heattech科技 保暖透气 圆领长袖", "uniqlo-heattech-women"),
    ("ZARA 女士百褶半身裙", "ZARA", "womens-dresses", 199, 100, "高腰百褶裙 显瘦A字 职场通勤", "zara-pleated-skirt"),
    ("UR 女士针织毛衣", "UR", "womens-dresses", 169, 120, "宽松套头毛衣 圆领设计 柔软亲肤", "ur-knit-sweater"),
    ("韩都衣舍 女士宽松阔腿裤", "韩都衣舍", "womens-dresses", 139, 150, "高腰阔腿裤 显瘦垂感 休闲通勤", "hstyle-wide-pants"),
    ("波司登 女士中长款羽绒服", "波司登", "womens-dresses", 599, 100, "90%白鸭绒 收腰显瘦 连帽保暖", "bosideng-women-down"),
    ("优衣库 女装摇粒绒外套", "优衣库", "womens-dresses", 149, 180, "摇粒绒面料 轻便保暖 多色可选", "uniqlo-fleece-jacket"),
    ("Vero Moda 女士碎花雪纺衫", "Vero Moda", "womens-dresses", 189, 100, "雪纺面料 碎花印花 职场通勤", "veromoda-blouse"),
    ("拉夏贝尔 女士加绒卫衣", "拉夏贝尔", "womens-dresses", 159, 120, "加绒保暖 连帽卫衣 宽松版型", "lachapelle-fleece-hoodie"),
    (" ONLY 女士西装马甲", "ONLY", "womens-dresses", 159, 90, "修身马甲 职场通勤 简约设计", "only-blazer-vest"),

    # ===== 运动鞋 (1401) =====
    ("李宁 超轻21 男款跑步鞋", "李宁", "mens-shoes", 599, 100, "超轻21 中底回弹 透气网面", "lining-ultralight-21"),
    ("安踏 柏油路霸 跑步鞋", "安踏", "mens-shoes", 399, 120, "氮科技中底 耐磨大底 专业跑鞋", "anta-c40"),
    ("特步 160X 3.0 Pro 竞速跑鞋", "特步", "mens-shoes", 899, 60, "碳板竞速 马拉松专业跑鞋", "xtep-160x-3pro"),
    ("匹克 态极5.0 男款运动鞋", "匹克", "mens-shoes", 499, 100, "态极自适应科技 软弹缓震", "peak-taiji-5"),
    ("耐克 Air Zoom Pegasus 40", "Nike", "mens-shoes", 899, 80, "Zoom Air缓震 透气网面 日常跑步", "nike-pegasus-40"),
    ("阿迪达斯 Ultraboost Light", "Adidas", "mens-shoes", 1299, 60, "BOOST Light中底 编织鞋面", "adidas-ultraboost-light"),
    ("亚瑟士 Gel-Kayano 30 跑步鞋", "亚瑟士", "mens-shoes", 1290, 50, "GEL缓震 FF Blast+中底 稳定支撑", "asics-kayano-30"),
    ("New Balance 1906R 复古跑鞋", "New Balance", "mens-shoes", 899, 70, "ABZORB缓震 复古潮流 网面鞋面", "nb-1906r"),
    ("鸿星尔克 奇弹3.0 跑步鞋", "鸿星尔克", "mens-shoes", 299, 150, "奇弹科技中底 透气网面 日常跑步", "erke-qitan-3"),
    ("361度 Spire-S 跑步鞋", "361度", "mens-shoes", 399, 120, "QU!KFOAM中底 回弹缓震 透气鞋面", "361-spire-s"),

    # ===== 女鞋 (1402) =====
    ("百丽 女士尖头高跟鞋", "百丽", "womens-shoes", 399, 80, "尖头细跟 7cm增高 优雅通勤", "belle-pumps"),
    ("他她 女士切尔西短靴", "他她", "womens-shoes", 459, 60, "切尔西靴 弹力侧边 平跟设计", "tata-chelsea-boots"),
    ("千百度 女士乐福鞋", "千百度", "womens-shoes", 359, 70, "乐福鞋 一脚蹬 休闲通勤 真皮", "cbird-loafer"),
    ("思加图 女士过膝长靴", "思加图", "womens-shoes", 699, 50, "过膝弹力靴 尖头细跟 显瘦显高", "staccato-otk-boots"),
    ("卓诗尼 女士帆布鞋", "卓诗尼", "womens-shoes", 129, 150, "帆布鞋 平底系带 休闲百搭", "josiny-canvas"),
    ("热风 女士平底单鞋", "热风", "womens-shoes", 159, 120, "平底尖头 休闲百搭 真皮材质", "hotwind-flats"),
    ("达芙妮 女士运动休闲鞋", "达芙妮", "womens-shoes", 199, 100, "运动休闲 弹力飞织 舒适百搭", "daphne-sneaker"),

    # ===== 箱包 (1403) =====
    ("稻草人 男士商务双肩包", "稻草人", "womens-bags", 199, 150, "大容量双肩包 防泼水 笔记本隔层", "mexican-backpack"),
    ("七匹狼 男士公文包", "七匹狼", "womens-bags", 299, 100, "商务公文包 真皮材质 多隔层", "septwolves-briefcase"),
    ("新秀丽 旅行箱 20英寸", "新秀丽", "womens-bags", 899, 80, "20英寸登机箱 PC材质 万向轮", "samsonite-20"),
    ("美旅 旅行箱 24英寸", "美旅", "womens-bags", 499, 100, "24英寸 PC磨砂 万向轮 TSA锁", "american-tourister-24"),
    ("Coach 女士手提包", "Coach", "womens-bags", 1599, 30, "真皮手提包 经典老花 大容量", "coach-tote"),
    ("MK 女士斜挎包", "Michael Kors", "womens-bags", 1299, 40, "链条斜挎包 真皮材质 通勤百搭", "mk-crossbody"),

    # ===== 护肤 (1501) =====
    ("兰蔻 小黑瓶 精华肌底液 50ml", "兰蔻", "skincare", 1080, 100, "二裂酵母 修护屏障 紧致抗皱", "lancome-genifique-50"),
    ("雅诗兰黛 小棕瓶精华 50ml", "雅诗兰黛", "skincare", 1080, 80, "修护紧致 抗氧化 保湿滋润", "esteelauder-advanced-50"),
    ("欧莱雅 紫熨斗眼霜 30ml", "欧莱雅", "skincare", 279, 200, "玻色因 抗皱紧致 淡化细纹", "loreal-eye-30"),
    ("SK-II 神仙水 230ml", "SK-II", "skincare", 1540, 60, "PITERA精华 调理肤质 提亮肤色", "skii-essence-230"),
    ("资生堂 红腰子精华 50ml", "资生堂", "skincare", 880, 70, "增强肌肤抵抗力 紧致弹润", "shiseido-ultimune-50"),
    ("海蓝之谜 精华面霜 60ml", "海蓝之谜", "skincare", 2680, 30, "神奇活性精萃 修护滋润 奢华面霜", "lamer-cream-60"),
    ("科颜氏 高保湿面霜 125ml", "科颜氏", "skincare", 330, 150, "高保湿 冰川水 角鲨烷滋润", "kiehls-moisturizer-125"),
    ("理肤泉 B5修复面霜 40ml", "理肤泉", "skincare", 159, 200, "维生素B5 修复屏障 保湿舒缓", "la-roche-posay-b5-40"),
    ("修丽可 CE精华 30ml", "修丽可", "skincare", 1830, 40, "左旋VC 抗氧化 提亮肤色", "skinceuticals-ce-30"),
    ("赫莲娜 黑绷带面霜 50ml", "赫莲娜", "skincare", 3580, 20, "30%玻色因 修护抗老 紧致提拉", "helena-rubinstein-50"),
    ("珀莱雅 红宝石精华 30ml", "珀莱雅", "skincare", 329, 150, "胜肽抗皱 紧致提亮 国货精华", "proya-ruby-30"),
    ("薇诺娜 舒敏保湿特护霜 50g", "薇诺娜", "skincare", 198, 200, "敏感肌修护 舒缓泛红 保湿屏障", "winona-soothing-50"),
    ("自然堂 喜马拉雅龙血精华 30ml", "自然堂", "skincare", 159, 180, "龙血树精粹 抗氧化 提亮肤色", "chando-dragon-30"),

    # ===== 彩妆 (1502) =====
    ("完美日记 动物眼影盘 12色", "完美日记", "beauty", 79, 300, "12色眼影盘 哑光珠光 持久不飞粉", "perfectdiary-eyeshadow"),
    ("花西子 同心锁口红", "花西子", "beauty", 169, 200, "东方美学口红 哑光丝绒 持久显色", "florasis-lipstick"),
    ("橘朵 单色腮红 哑光", "橘朵", "beauty", 29, 400, "单色腮红 显色自然 持久不脱妆", "judydoll-blush"),
    ("毛戈平 光感无痕粉底液 30ml", "毛戈平", "beauty", 320, 100, "光感粉底 持久遮瑕 自然服帖", "maogeping-foundation"),
    ("YSL 圆管口红 #21", "YSL", "beauty", 350, 150, "圆管口红 丝绒质地 持久显色", "ysl-rouge-21"),
    ("MAC 魅可子弹头口红 #316", "MAC", "beauty", 180, 200, "柔雾哑光 持久显色 经典色号", "mac-316"),
    ("迪奥 烈艳蓝金唇膏 #999", "Dior", "beauty", 380, 100, "经典正红 丝绒哑光 奢华包装", "dior-999"),
    ("阿玛尼 红管唇釉 #206", "阿玛尼", "beauty", 320, 120, "丝绒唇釉 持久显色 哑光质感", "armani-206"),
    ("香奈儿 炫亮魅力唇膏 #58", "Chanel", "beauty", 380, 80, "丝绒哑光 经典复古红 持久显色", "chanel-58"),
    ("纪梵希 小羊皮口红 #304", "纪梵希", "beauty", 350, 100, "皮革质感口红 丝绒哑光 持久不脱", "givenchy-304"),

    # ===== 个人护理 (1503) =====
    ("飞利浦 Sonicare 钻石亮白电动牙刷", "飞利浦", "fragrances", 899, 100, "声波震动 5种模式 智能感应", "philips-sonicare"),
    ("欧乐B iBrush 电动牙刷", "欧乐B", "fragrances", 499, 150, "3D旋转清洁 压力感应 蓝牙连接", "oralb-ibrush"),
    ("戴森 Supersonic 吹风机 HD08", "戴森", "fragrances", 2990, 50, "智能温控 防飞翘配件 快速干发", "dyson-supersonic-hd08"),
    ("徕芬 高速吹风机 LF03", "徕芬", "fragrances", 399, 200, "11万转高速 低温大风量 负离子", "laifen-lf03"),
    ("飞利浦 五合一 groomer 修剪器", "飞利浦", "fragrances", 299, 120, "五合一鼻毛/鬓角/剃须 充电式", "philips-groomer"),
    ("博朗 9系PRO 电动剃须刀", "博朗", "fragrances", 1999, 60, "声波震动 5刀头 智能清洁中心", "braun-series9-pro"),

    # ===== 休闲零食 (1601) =====
    ("三只松鼠 坚果大礼包 1.5kg", "三只松鼠", "groceries", 128, 300, "每日坚果 混合装 8袋/箱", "squirrels-nuts-15kg"),
    ("良品铺子 零食大礼包 2kg", "良品铺子", "groceries", 99, 250, "20袋混装 休闲零食 办公室小吃", "lyfen-snacks-2kg"),
    ("百草味 肉脯零食组合 1kg", "百草味", "groceries", 79, 200, "猪肉脯/牛肉脯/鸡肉脯 混合装", "be-cheery-meat-1kg"),
    ("卫龙 大面筋辣条 5连包", "卫龙", "groceries", 19, 500, "大面筋辣条 5连包 经典怀旧零食", "weilong-latiao-5"),
    ("三只松鼠 芒果干 100g*5袋", "三只松鼠", "groceries", 39, 300, "芒果干 酸甜可口 无添加防腐剂", "squirrels-mango-5"),
    ("百草味 手撕面包 1kg", "百草味", "groceries", 29, 400, "手撕面包 早餐代餐 松软拉丝", "be-cheery-bread-1kg"),
    ("良品铺子 鸭脖卤味组合 600g", "良品铺子", "groceries", 49, 200, "鸭脖/鸭翅/鸭锁骨 卤味零食", "lyfen-duck-600g"),
    ("洽洽 每日坚果 750g 30袋", "洽洽", "groceries", 99, 250, "每日坚果25g*30袋 混合果仁", "qiaqia-daily-nuts-750"),
    ("德芙 丝滑牛奶巧克力 252g", "德芙", "groceries", 39, 300, "丝滑牛奶巧克力 整块装 浓郁丝滑", "dove-chocolate-252"),
    ("费列罗 巧克力榛果威化 30粒", "费列罗", "groceries", 89, 200, "榛果威化巧克力 30粒装 礼盒", "ferrero-30"),

    # ===== 冲调饮品 (1602) =====
    ("星巴克 咖啡豆 200g 深度烘焙", "星巴克", "groceries", 89, 150, "阿拉比卡咖啡豆 深度烘焙 浓郁醇香", "starbucks-beans-200"),
    ("雀巢 速溶咖啡 48条装", "雀巢", "groceries", 59, 300, "1+2速溶咖啡 48条 醇香浓郁", "nestle-coffee-48"),
    ("三顿半 超即溶咖啡 7颗装", "三顿半", "groceries", 39, 200, "超即溶精品咖啡 冷热即溶 3秒冲泡", "saturnbird-7"),
    ("元气森林 白桃味气泡水 500ml*15", "元气森林", "groceries", 59, 400, "0糖0脂0卡 白桃味气泡水 整箱", "genki-forest-peach-15"),
    ("农夫山泉 东方树叶茉莉花茶 500ml*15", "农夫山泉", "groceries", 49, 350, "无糖茶饮料 0卡 茉莉花茶 整箱", "nongfu-orient-15"),
    ("喜茶 瓶装轻乳茶 400ml*6瓶", "喜茶", "groceries", 59, 200, "轻乳茶 0糖0脂 低卡奶茶 整箱", "heytea-light-milk-6"),

    # ===== 粮油速食 (1603) =====
    ("十月稻田 五常大米 5kg", "十月稻田", "groceries", 69, 200, "五常稻花香米 5kg 当季新米", "shiyuetian-5kg"),
    ("金龙鱼 食用调和油 5L", "金龙鱼", "groceries", 79, 250, "非转基因调和油 5L大桶装", "arinwa-oil-5l"),
    ("鲁花 5S压榨花生油 5L", "鲁花", "groceries", 159, 150, "一级花生油 物理压榨 5L大桶", "luhua-peanut-oil-5l"),
    ("康师傅 红烧牛肉面 5连包", "康师傅", "groceries", 24, 500, "经典红烧牛肉面 5连包整箱", "master-kong-beef-5"),
    ("统一 老坛酸菜面 5连包", "统一", "groceries", 24, 450, "老坛酸菜牛肉面 5连包整箱", "tongyi-sauerkraut-5"),
    ("拉面说 豚骨叉烧拉面 3盒装", "拉面说", "groceries", 49, 200, "日式豚骨拉面 浓汤大块叉烧 3盒", "lmtsy-tonkotsu-3"),

    # ===== 床上用品 (1901) =====
    ("水星家纺 100%桑蚕丝被 1.5m", "水星家纺", "furniture", 599, 50, "100%桑蚕丝 轻薄保暖 1.5m床", "mercury-silk-quilt"),
    ("罗莱 纯棉四件套 1.8m", "罗莱", "furniture", 399, 80, "60支纯棉 被套+床单+枕套 1.8m", "luolai-4pc-18"),
    ("富安娜 天丝夏凉被 200*230cm", "富安娜", "furniture", 299, 60, "天丝面料 夏凉被 透气凉爽", "fuanna-summer-quilt"),
    ("南极人 纯棉床单三件套 1.5m", "南极人", "furniture", 89, 200, "纯棉三件套 床单+枕套*2 1.5m", "nanjiren-3pc-15"),
    ("网易严选 乳胶枕 记忆枕", "网易严选", "furniture", 159, 150, "泰国乳胶枕 颈椎支撑 透气防螨", "yanxuan-latex-pillow"),

    # ===== 居家收纳 (1902) =====
    ("茶花 加厚塑料收纳箱 50L", "茶花", "home-decoration", 49, 300, "加厚塑料收纳箱 50L 带盖大容量", "chahua-storage-50l"),
    ("百露 真空压缩袋 6件套", "百露", "home-decoration", 29, 400, "真空压缩袋 节省空间 衣物收纳", "bailu-vacuum-6"),
    ("宜家 SORTERA 分类垃圾桶 60L", "宜家", "home-decoration", 149, 100, "分类垃圾桶 60L 大容量带盖", "ikea-sortera-60"),
    ("网易严选 无痕挂钩 10个装", "网易严选", "home-decoration", 19, 500, "无痕粘贴 承重5kg 免打孔", "yanxuan-hooks-10"),

    # ===== 家装软饰 (1903) =====
    ("绿之源 北欧风装饰画 40*60cm", "绿之源", "home-decoration", 89, 150, "北欧风装饰画 客厅卧室 画框装裱", "lvzhiyuan-art-4060"),
    ("Homeled 北欧风落地灯", "Homeled", "home-decoration", 299, 80, "北欧风落地灯 客厅卧室 LED可调光", "homeled-floor-lamp"),
    ("宜家 BILLY 书柜 白色80*28*202cm", "宜家", "home-decoration", 399, 50, "BILLY书柜 白色 经典款 可调层板", "ikea-billy-white"),

    # ===== 厨房小工具 (2003) =====
    ("双立人 不锈钢菜刀", "双立人", "kitchen-accessories", 399, 100, "德国不锈钢 锻造一体 清洗方便", "zwilling-knife"),
    ("苏泊尔 不粘炒锅 32cm", "苏泊尔", "kitchen-accessories", 199, 200, "不粘涂层 32cm炒锅 电磁炉通用", "supor-wok-32"),
    ("炊大皇 麦饭石不粘锅 28cm", "炊大皇", "kitchen-accessories", 129, 250, "麦饭石不粘锅 28cm 少油烟耐磨", "chuanwang-stone-28"),
    ("康宁 玻璃保鲜盒 5件套", "康宁", "kitchen-accessories", 159, 150, "耐热玻璃 微波可用 5件套装", "corning-container-5"),
    ("美的 多功能料理机 2L", "美的", "kitchen-accessories", 179, 180, "多功能料理机 绞肉/切菜/搅拌 2L", "midea-food-processor"),

    # ===== 健身器材 (2101) =====
    ("Keep 跑步机 K3", "Keep", "Electronics", 2199, 40, "折叠跑步机 静音减震 智能课程", "keep-treadmill-k3"),
    ("舒华 哑铃可调重 20kg", "舒华", "Electronics", 399, 60, "可调重哑铃 2.5-20kg 自由切换", "shua-dumbbell-20"),
    ("Keep 瑜伽垫 加厚TPE 10mm", "Keep", "Electronics", 99, 300, "TPE环保材质 10mm加厚 防滑双面", "keep-yoga-mat-10"),
    ("李宁 跳绳 专业竞速", "李宁", "Electronics", 49, 400, "钢丝绳竞速跳绳 轴承顺滑 可调长度", "lining-jumprope"),

    # ===== 户外装备 (2102) =====
    ("探路者 冲锋衣三合一男款", "探路者", "motorcycle", 599, 80, "三合一冲锋衣 防风防水 可拆卸内胆", "toread-jacket-3in1"),
    ("北面 北面防风外套男款", "The North Face", "motorcycle", 899, 60, "防风防泼水 透气面料 户外徒步", "thenorthface-jacket"),
    ("哥伦比亚 防晒皮肤衣", "哥伦比亚", "motorcycle", 399, 100, "UPF50+ 轻薄透气 防紫外线皮肤风衣", "columbia-skin-jacket"),
    ("牧高笛 冷山2帐篷", "牧高笛", "motorcycle", 399, 50, "双人帐篷 全封压胶 铝合金杆", "mobi-garden-tent2"),
    ("骆驼 户外登山鞋", "骆驼", "motorcycle", 299, 100, "防滑大底 防水透气 中帮登山鞋", "camel-hiking-shoes"),

    # ===== 母婴用品 (1801/1802/1803) =====
    ("花王 妙而舒纸尿裤 NB号 76片", "花王", "groceries", 119, 200, "日本进口 NB号 超薄透气", "merries-nb-76"),
    ("帮宝适 一级帮纸尿裤 L号 68片", "帮宝适", "groceries", 139, 180, "一级帮 L号 超薄干爽 透气", "pampers-l-68"),
    ("飞鹤 星飞帆奶粉 700g 3段", "飞鹤", "groceries", 248, 150, "星飞帆 3段 1-3岁 新鲜生牛乳", "feihe-star-3-700"),
    ("君乐宝 至臻奶粉 800g 2段", "君乐宝", "groceries", 198, 120, "至臻 2段 6-12月 A2奶源", "junlebao-zhizhen-2"),
    ("英氏 婴儿米粉 高铁米乳 225g", "英氏", "groceries", 59, 300, "高铁米乳 6个月+ 强化铁锌", "engnice-rice-225"),
    ("巴布豆 童装春秋卫衣 100cm", "巴布豆", "mens-shirts", 79, 200, "儿童连帽卫衣 纯棉 100cm 春秋款", "bobotop-kids-hoodie"),

    # ===== 宠物用品 (2501/2502/2503) =====
    ("皇家 室内成猫粮 2kg", "皇家", "groceries", 139, 150, "室内成猫粮 2kg 低脂高蛋白", "royal-canin-cat-2kg"),
    ("冠能 中型犬成犬粮 2.5kg", "冠能", "groceries", 169, 120, "中型犬成犬粮 2.5kg 均衡营养", "purina-dog-25kg"),
    ("麦富迪 牛肉双拼粮 10kg", "麦富迪", "groceries", 199, 100, "牛肉双拼犬粮 10kg 大袋装", "myfoodie-beef-10kg"),
    ("里兜 豆腐砂猫砂 6L*4包", "里兜", "home-decoration", 89, 200, "豆腐砂 可冲马桶 6L*4包 除臭", "lrdou-tofu-4"),
    ("pidan 混合猫砂 2.4kg*3包", "pidan", "home-decoration", 99, 180, "豆腐砂+膨润土 混合猫砂 除臭结团", "pidan-mix-3"),

    # ===== 图书 (2201) =====
    ("三体 全集三部曲 刘慈欣", "重庆出版社", "groceries", 89, 300, "三体/黑暗森林/死神永生 科幻经典", "threebody-trilogy"),
    ("活着 余华 经典文学", "作家出版社", "groceries", 29, 500, "余华经典代表作 茅盾文学奖", "living-yuhua"),
    ("明朝那些事儿 全集9册 当年明月", "北京联合出版社", "groceries", 199, 200, "9册全集 历史通俗读物", "mingdynasty-9"),
    ("人类简史 尤瓦尔·赫拉利", "中信出版社", "groceries", 49, 400, "从动物到上帝 全球畅销历史著作", "sapiens"),

    # ===== 汽车用品 (2301/2302/2303) =====
    ("3M 汽车玻璃水 2L*4瓶", "3M", "vehicle", 49, 400, "汽车玻璃水 零下25度 4瓶装", "3m-glass-water-4"),
    ("龟牌 蜡T-423 汽车车蜡", "龟牌", "vehicle", 69, 200, "硬壳蜡 增亮保护 修复细微划痕", "turtle-wax-t423"),
    ("70迈 行车记录仪 A800S 4K", "70迈", "vehicle", 399, 100, "4K超清 前后双录 ADAS驾驶辅助", "70mai-a800s"),
    ("小米 车载充电器 100W", "小米", "vehicle", 129, 200, "100W双口快充 Type-C+USB-A", "xiaomi-car-charger-100w"),

    # ===== 个护清洁 (2401/2402/2403) =====
    ("蓝月亮 深层洁净洗衣液 3kg*2瓶", "蓝月亮", "home-decoration", 59, 300, "深层洁净 3kg*2瓶 整箱装", "bluemoon-3kgx2"),
    ("立白 天然皂液洗衣液 3kg", "立白", "home-decoration", 39, 350, "天然皂液 3kg 温和不伤手", "liby-soap-3kg"),
    ("清风 原木纯品纸巾 抽纸 30包", "清风", "home-decoration", 49, 500, "原木纯品 3层 130抽 30包整箱", "qingfeng-30"),
    ("维达 细韧抽纸 3层 120抽 30包", "维达", "home-decoration", 45, 500, "细韧3层 120抽 30包 整箱装", "vinda-30"),
    ("黑人 双重薄荷牙膏 225g*4", "黑人", "home-decoration", 39, 400, "双重薄荷 4支装 清新口气", "darlie-4"),
    ("云南白药 益生菌牙膏 100g*3", "云南白药", "home-decoration", 49, 350, "益生菌 3支装 护龈固齿", "yunnanbaiyao-3"),
    ("舒肤佳 纯白清香沐浴露 1L", "舒肤佳", "home-decoration", 29, 400, "纯白清香 1L大瓶装 抑菌清洁", "safeguard-1l"),
    ("海飞丝 去屑洗发水 500g*2", "海飞丝", "home-decoration", 59, 300, "去屑清爽 2瓶装 500g", "headshoulders-500x2"),
]

def build_supplementary():
    """构建补充商品列表"""
    products = []
    for i, (title, brand, cat_name, price, stock, desc, img_kw) in enumerate(SUPPLEMENTARY):
        cat_id = CATEGORY_MAP.get(cat_name, 9901)
        m_id, s_id = cat_id_to_merchant(cat_id)
        sale_price = round(float(price) * 0.9, 2)
        group_price = round(float(price) * 0.75, 2)
        ext_id = f"CURATED-{i+1:04d}"
        img_url = f"https://picsum.photos/seed/{img_kw}/400/400"
        products.append({
            'source_platform': 'CURATED',
            'external_id': ext_id,
            'source_url': f"https://curated.local/products/{ext_id}",
            'title': title,
            'description': desc,
            'brand': brand,
            'price': float(price),
            'sale_price': sale_price,
            'group_price': group_price,
            'stock': int(stock),
            'rating': round(3.5 + (i % 15) * 0.1, 1),  # 3.5~4.9
            'category': cat_name,
            'platform_category_id': cat_id,
            'merchant_id': m_id,
            'shop_id': s_id,
            'thumbnail': img_url,
            'images': [img_url],
        })
    return products

# ──────────────────────────────────────────────
# 去重 + SQL 生成
# ──────────────────────────────────────────────
def dedup(products):
    """按 (source_platform, external_id) 去重"""
    seen = set()
    result = []
    for p in products:
        key = (p['source_platform'], p['external_id'])
        if key in seen:
            continue
        seen.add(key)
        result.append(p)
    return result

def escape_sql(s):
    """SQL转义"""
    if s is None:
        return ''
    return str(s).replace("\\", "\\\\").replace("'", "\\'")

def generate_sql(products, output_path):
    """生成 goods_import_raw SQL"""
    task_id = "crawl-20260724-001"
    
    lines = []
    lines.append("-- ======================================================================")
    lines.append("-- goods_import_raw 数据：多源爬取真实商品（API + 真实中文商品）")
    lines.append(f"-- 生成时间：{datetime.now().strftime('%Y-%m-%d %H:%M:%S')}")
    lines.append(f"-- 数据源：DUMMYJSON / FAKESTORE / ESCUELAJS / CURATED(真实中文商品)")
    lines.append(f"-- 总条数：{len(products)}")
    lines.append("-- ======================================================================")
    lines.append("USE `group_buy_market`;")
    lines.append("SET NAMES utf8mb4;")
    lines.append("")
    
    # 导入任务
    lines.append(f"-- 导入任务记录")
    lines.append(f"INSERT INTO `goods_import_task` (`task_id`,`source_platform`,`task_type`,`total_count`,`success_count`,`status`,`remark`) VALUES")
    lines.append(f"('{task_id}','MULTI','CRAWL',{len(products)},{len(products)},'DONE','多源爬取: dummyjson+fakestore+escuelajs+真实中文商品') ON DUPLICATE KEY UPDATE `total_count`={len(products)},`success_count`={len(products)},`status`='DONE';")
    lines.append("")
    
    # 分类映射
    lines.append("-- 第三方分类映射（category_source_mapping）")
    cat_mapping_seen = set()
    cat_mapping_values = []
    for p in products:
        cat_name = p.get('category', '')
        cat_id = p.get('platform_category_id', 9901)
        platform = p['source_platform']
        ext_cat = f"{platform}:{cat_name}"
        if ext_cat not in cat_mapping_seen:
            cat_mapping_seen.add(ext_cat)
            cat_mapping_values.append(f"('{platform}','{escape_sql(ext_cat)}','{escape_sql(cat_name)}',{cat_id},'MAPPED')")
    
    if cat_mapping_values:
        lines.append("INSERT INTO `category_source_mapping` (`source_platform`,`external_category_id`,`external_category_name`,`platform_category_id`,`mapping_status`) VALUES")
        for i, v in enumerate(cat_mapping_values):
            sep = ";" if i == len(cat_mapping_values) - 1 else ","
            lines.append(f"  {v}{sep}")
        lines.append("")
    
    # goods_import_raw 数据（分批 INSERT，每批 50 条）
    lines.append("-- goods_import_raw 原始数据")
    batch_size = 50
    for batch_start in range(0, len(products), batch_size):
        batch = products[batch_start:batch_start + batch_size]
        lines.append("INSERT INTO `goods_import_raw` (`task_id`,`source_platform`,`external_id`,`raw_json`,`process_status`) VALUES")
        for i, p in enumerate(batch):
            raw_json = json.dumps({
                'title': p['title'],
                'description': p['description'],
                'brand': p['brand'],
                'price': p['price'],
                'sale_price': p['sale_price'],
                'group_price': p['group_price'],
                'stock': p['stock'],
                'rating': p['rating'],
                'category': p['category'],
                'platform_category_id': p['platform_category_id'],
                'merchant_id': p['merchant_id'],
                'shop_id': p['shop_id'],
                'thumbnail': p['thumbnail'],
                'images': p['images'],
                'source_url': p['source_url'],
            }, ensure_ascii=False)
            escaped_json = escape_sql(raw_json)
            sep = ";" if i == len(batch) - 1 else ","
            lines.append(f"  ('{task_id}','{p['source_platform']}','{escape_sql(p['external_id'])}','{escaped_json}','PENDING'){sep}")
        lines.append("")
    
    lines.append(f"-- 总计 {len(products)} 条原始数据，待导入器处理（S1-3）")

    with open(output_path, 'w', encoding='utf-8') as f:
        f.write('\n'.join(lines))
    
    return len(products)

# ──────────────────────────────────────────────
# 主函数
# ──────────────────────────────────────────────
def main():
    output_path = os.path.join(
        os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
        'mysql', 'sql', '2026-07-24-goods-import-raw.sql'
    )
    
    all_products = []
    
    print("=" * 60)
    print("多源商品数据爬取器")
    print("=" * 60)
    
    # 1. dummyjson.com
    print("\n[1/4] 爬取 dummyjson.com ...")
    dj = fetch_dummyjson()
    print(f"  ✓ 获取 {len(dj)} 条")
    all_products.extend(dj)
    
    # 2. fakestoreapi.com
    print("\n[2/4] 爬取 fakestoreapi.com ...")
    fs = fetch_fakestore()
    print(f"  ✓ 获取 {len(fs)} 条")
    all_products.extend(fs)
    
    # 3. api.escuelajs.co
    print("\n[3/4] 爬取 api.escuelajs.co ...")
    es = fetch_escuelajs()
    print(f"  ✓ 获取 {len(es)} 条")
    all_products.extend(es)
    
    # 4. 补充真实中文商品
    print("\n[4/4] 加载真实中文商品数据 ...")
    supp = build_supplementary()
    print(f"  ✓ 加载 {len(supp)} 条")
    all_products.extend(supp)
    
    # 去重
    before = len(all_products)
    all_products = dedup(all_products)
    after = len(all_products)
    print(f"\n去重: {before} → {after} (去除 {before - after} 条)")
    
    # 分类统计
    cat_stats = {}
    for p in all_products:
        cat_name = p.get('category', 'unknown')
        cat_stats[cat_name] = cat_stats.get(cat_name, 0) + 1
    
    print(f"\n分类统计:")
    for cat, count in sorted(cat_stats.items(), key=lambda x: -x[1]):
        print(f"  {cat:30s} {count:4d} 条")
    
    # 生成 JSON 中间文件（供 import_goods.py 使用）
    json_path = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'goods_raw.json')
    with open(json_path, 'w', encoding='utf-8') as f:
        json.dump(all_products, f, ensure_ascii=False, indent=2)
    print(f"\nJSON 中间文件 → {json_path}")
    
    # 生成 SQL
    print(f"\n生成 SQL → {output_path}")
    total = generate_sql(all_products, output_path)
    print(f"\n{'=' * 60}")
    print(f"✅ 完成！总计 {total} 条商品数据")
    print(f"   输出文件: {output_path}")
    print(f"{'=' * 60}")

if __name__ == '__main__':
    main()
