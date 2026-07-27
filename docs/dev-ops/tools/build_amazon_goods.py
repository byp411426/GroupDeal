#!/usr/bin/env python3
"""
build_amazon_goods.py
Download Amazon Reviews 2023 metadata, filter 500 products, translate to Chinese,
download images, and generate SQL for GroupDeal mall.

Usage: python3 build_amazon_goods.py [--sample 20]
"""
import os, sys, json, csv, random, time, requests, hashlib, io, re
from pathlib import Path

try:
    from deep_translator import GoogleTranslator
    # Quick test if Google is reachable
    import requests as _req
    _resp = _req.get('https://translate.google.com', timeout=3)
    HAS_TRANSLATOR = True
except:
    HAS_TRANSLATOR = False
    print("WARNING: Google Translate not available, using keyword mapping")

# English→Chinese keyword mapping for product names
EN_CN_MAP = {
    # Electronics
    'iphone': '苹果手机', 'samsung': '三星', 'phone': '手机', 'smartphone': '智能手机',
    'tablet': '平板电脑', 'ipad': '苹果平板', 'laptop': '笔记本电脑', 'notebook': '笔记本',
    'computer': '电脑', 'keyboard': '键盘', 'mouse': '鼠标', 'monitor': '显示器',
    'headphones': '耳机', 'earbuds': '蓝牙耳机', 'speaker': '音箱', 'charger': '充电器',
    'cable': '数据线', 'case': '保护壳', 'screen protector': '屏幕保护膜',
    'power bank': '充电宝', 'usb': 'USB', 'bluetooth': '蓝牙', 'wireless': '无线',
    'router': '路由器', 'camera': '摄像头', 'webcam': '网络摄像头',
    # Appliances
    'refrigerator': '冰箱', 'fridge': '冰箱', 'freezer': '冷柜',
    'washer': '洗衣机', 'washing machine': '洗衣机', 'dryer': '烘干机',
    'microwave': '微波炉', 'oven': '烤箱', 'toaster': '面包机',
    'blender': '搅拌机', 'mixer': '搅拌器', 'coffee maker': '咖啡机',
    'air conditioner': '空调', 'fan': '风扇', 'heater': '取暖器',
    'vacuum': '吸尘器', 'humidifier': '加湿器', 'purifier': '净化器',
    'iron': '熨斗', 'rice cooker': '电饭煲', 'slow cooker': '慢炖锅',
    # Beauty
    'moisturizer': '保湿霜', 'cream': '面霜', 'lotion': '乳液', 'serum': '精华液',
    'cleanser': '洁面乳', 'shampoo': '洗发水', 'conditioner': '护发素',
    'soap': '香皂', 'body wash': '沐浴露', 'sunscreen': '防晒霜',
    'lipstick': '口红', 'foundation': '粉底液', 'mascara': '睫毛膏',
    'eyeshadow': '眼影', 'nail polish': '指甲油', 'perfume': '香水',
    'toner': '爽肤水', 'mask': '面膜', 'scrub': '磨砂膏',
    # Clothing
    'shirt': '衬衫', 't-shirt': 'T恤', 'pants': '裤子', 'jeans': '牛仔裤',
    'dress': '连衣裙', 'skirt': '半身裙', 'jacket': '夹克', 'coat': '外套',
    'sweater': '毛衣', 'hoodie': '卫衣', 'socks': '袜子', 'underwear': '内衣',
    'bra': '文胸', 'shoes': '鞋子', 'sneakers': '运动鞋', 'boots': '靴子',
    'sandals': '凉鞋', 'hat': '帽子', 'gloves': '手套', 'scarf': '围巾',
    'belt': '腰带', 'wallet': '钱包', 'backpack': '双肩包', 'handbag': '手提包',
    # Food
    'coffee': '咖啡', 'tea': '茶', 'snack': '零食', 'chocolate': '巧克力',
    'cookie': '饼干', 'candy': '糖果', 'nuts': '坚果', 'protein bar': '蛋白棒',
    'cereal': '麦片', 'honey': '蜂蜜', 'sauce': '酱料', 'spice': '香料',
    'rice': '大米', 'pasta': '意面', 'soup': '汤料',
    # Home & Kitchen
    'knife': '刀具', 'cutting board': '砧板', 'pan': '平底锅', 'pot': '锅',
    'bowl': '碗', 'plate': '盘子', 'cup': '杯子', 'mug': '马克杯',
    'bottle': '水壶', 'thermos': '保温杯', 'storage': '收纳', 'container': '收纳盒',
    'pillow': '枕头', 'blanket': '毯子', 'towel': '毛巾', 'curtain': '窗帘',
    'lamp': '台灯', 'clock': '时钟', 'picture frame': '相框',
    # Sports
    'dumbbell': '哑铃', 'yoga mat': '瑜伽垫', 'resistance band': '弹力带',
    'jump rope': '跳绳', 'treadmill': '跑步机', 'bicycle': '自行车',
    'helmet': '头盔', 'water bottle': '运动水壶', 'goggles': '护目镜',
    'ball': '球', 'racket': '球拍', 'gloves': '手套',
    # Toys
    'toy': '玩具', 'puzzle': '拼图', 'blocks': '积木', 'doll': '玩偶',
    'robot': '机器人', 'car': '玩具车', 'game': '游戏', 'board game': '桌游',
    # Office
    'pen': '笔', 'pencil': '铅笔', 'notebook': '笔记本', 'paper': '纸张',
    'stapler': '订书机', 'tape': '胶带', 'scissors': '剪刀', 'ruler': '尺子',
    'folder': '文件夹', 'binder': '活页夹', 'calculator': '计算器',
    # Common adjectives
    'wireless': '无线', 'portable': '便携', 'rechargeable': '可充电',
    'waterproof': '防水', 'stainless steel': '不锈钢', 'silicone': '硅胶',
    'premium': '优质', 'professional': '专业', 'mini': '迷你', 'large': '大号',
    'set': '套装', 'pack': '装', 'pair': '双', 'piece': '件',
    'for men': '男士', 'for women': '女士', 'for kids': '儿童',
    'black': '黑色', 'white': '白色', 'red': '红色', 'blue': '蓝色',
    'green': '绿色', 'pink': '粉色', 'gray': '灰色', 'silver': '银色',
    'gold': '金色', 'purple': '紫色', 'orange': '橙色',
    # Units
    'oz': '盎司', 'ml': 'ml', 'g': 'g', 'inch': '英寸', 'pack': '组',
}

try:
    from PIL import Image
    HAS_PIL = True
except:
    HAS_PIL = False

random.seed(20260725)

# ── Config ───────────────────────────────────────────────────────────
BASE_URL = "https://huggingface.co/datasets/McAuley-Lab/Amazon-Reviews-2023/resolve/main/raw/meta_categories"
OUTPUT_DIR = Path("generated-data")
IMAGE_DIR = Path("docs/nginx/GroupDeal-frontend/public/images/goods")
SQL_FILE = OUTPUT_DIR / "goods_seed.sql"
CSV_FILE = OUTPUT_DIR / "goods.csv"
JSON_FILE = OUTPUT_DIR / "goods.json"
REJECTED_FILE = OUTPUT_DIR / "rejected_goods.csv"
REPORT_FILE = OUTPUT_DIR / "data_quality_report.md"

# Amazon category → (our cat_id, level1, level2, price_min, price_max)
CAT_MAP = {
    "All_Beauty":                      (1501, "美妆护肤", "护肤",      29, 499),
    "Appliances":                      (1201, "家用电器", "大家电",    499, 8999),
    "Cell_Phones_and_Accessories":     (1001, "手机数码", "智能手机",  199, 6999),
    "Clothing_Shoes_and_Jewelry":      (1302, "服饰内衣", "女装",      49, 699),
    "Electronics":                     (1101, "电脑办公", "笔记本电脑", 299, 9999),
    "Grocery_and_Gourmet_Food":        (1601, "食品饮料", "休闲零食",   9.9, 199),
    "Home_and_Kitchen":                (2001, "厨房用品", "锅具",      29, 999),
    "Sports_and_Outdoors":             (2101, "运动户外", "健身器材",   49, 2999),
    "Toys_and_Games":                  (9901, "其他", "其他商品",      19, 399),
    "Office_Products":                 (2203, "图书文具", "办公用品",   9.9, 299),
}

TARGET_PER_CAT = 50
SAMPLE_MODE = False

def esc_sql(s):
    if s is None:
        return ''
    return str(s).replace("\\", "\\\\").replace("'", "\\'")

def extract_img_urls(images):
    """Extract image URLs from Amazon metadata format."""
    urls = []
    if not isinstance(images, list):
        return urls
    for img in images:
        if isinstance(img, dict):
            url = img.get('large') or img.get('hi_res') or img.get('thumb') or ''
            if url:
                urls.append(url)
        elif isinstance(img, str) and img.startswith('http'):
            urls.append(img)
    return urls

def extract_text(desc_or_features):
    """Extract text from description/features (list or string)."""
    if isinstance(desc_or_features, list):
        return ' '.join(str(x) for x in desc_or_features if x)
    return str(desc_or_features or '')

def translate_text(text, max_len=500):
    """Translate English text to Chinese."""
    if not text or not text.strip():
        return ''
    if HAS_TRANSLATOR:
        try:
            text = text[:4500]
            result = GoogleTranslator(source='en', target='zh-CN').translate(text)
            return (result or text)[:max_len]
        except:
            pass
    # Fallback: keyword mapping
    result = text.lower()
    for en, cn in sorted(EN_CN_MAP.items(), key=lambda x: -len(x[0])):
        result = result.replace(en, cn)
    # If still mostly English, return as-is (brand names etc)
    return result[:max_len]

def translate_title(title):
    """Translate product title to Chinese."""
    if not title:
        return ''
    if HAS_TRANSLATOR:
        try:
            result = GoogleTranslator(source='en', target='zh-CN').translate(title[:4500])
            if result:
                return result[:100]
        except:
            pass
    # Fallback: keyword replacement
    result = title
    lower = title.lower()
    # Replace known phrases (longest first)
    replaced = lower
    for en, cn in sorted(EN_CN_MAP.items(), key=lambda x: -len(x[0])):
        if en in replaced:
            # Find position in original case
            idx = lower.find(en)
            if idx >= 0:
                result = result[:idx] + cn + result[idx+len(en):]
                lower = result.lower()
    # Clean up: remove excessive spaces
    result = ' '.join(result.split())
    return result[:100]

def download_image(url, save_path, min_size=2000):
    """Download image, validate it's a real image. Returns True on success."""
    try:
        r = requests.get(url, timeout=15, headers={'User-Agent': 'Mozilla/5.0'})
        if r.status_code != 200 or len(r.content) < min_size:
            return False
        if HAS_PIL:
            img = Image.open(io.BytesIO(r.content))
            w, h = img.size
            if w < 100 or h < 100:
                return False
        save_path.parent.mkdir(parents=True, exist_ok=True)
        with open(save_path, 'wb') as f:
            f.write(r.content)
        return True
    except Exception as e:
        return False

def gen_prices(cat_id, original_usd, price_min, price_max):
    """Generate RMB prices based on category and original USD price."""
    # Base price from category range
    if original_usd and original_usd > 0:
        # Convert USD to rough RMB, then clamp to category range
        rmb = original_usd * 7.0
        base = max(price_min, min(price_max, rmb))
    else:
        base = random.uniform(price_min, price_max)
    # Round to nice number
    for nice in [9.9, 19.9, 29.9, 39.9, 49.9, 59.9, 69, 79, 89, 99,
                 129, 159, 199, 259, 299, 399, 499, 599, 699, 899,
                 999, 1299, 1599, 1999, 2599, 2999, 3999, 4999, 5999, 6999, 8999]:
        if base <= nice:
            original = nice
            break
    else:
        original = round(base, -2)
    sale = round(original * 0.88, 2)
    group = round(original * 0.78, 2)
    return original, sale, group

def gen_stock_sales():
    """Generate stock and sales with long-tail distribution."""
    r = random.random()
    if r < 0.05:
        return 0, random.randint(20, 200)
    elif r < 0.60:
        return random.randint(20, 500), random.randint(10, 1000)
    elif r < 0.85:
        return random.randint(50, 1000), random.randint(1001, 5000)
    elif r < 0.95:
        return random.randint(100, 1500), random.randint(5001, 20000)
    else:
        return random.randint(200, 2000), random.randint(20001, 100000)

def gen_recommend_weight():
    r = random.random()
    if r < 0.10:
        return random.randint(1, 30)
    return 0

def gen_status():
    return 'ON_SALE' if random.random() < 0.95 else 'OFF_SHELF'

def filter_product(item):
    """Check if product passes all filters. Returns (bool, reason)."""
    title = item.get('title', '')
    if not title or len(str(title).strip()) < 5:
        return False, 'title_empty'
    
    price = item.get('price')
    if price is None or not isinstance(price, (int, float)) or price <= 0:
        return False, 'no_price'
    
    images = item.get('images', [])
    img_urls = extract_img_urls(images)
    if not img_urls:
        return False, 'no_images'
    
    desc = extract_text(item.get('description'))
    feats = extract_text(item.get('features'))
    if not desc and not feats:
        return False, 'no_description'
    
    # Filter out virtual products
    title_lower = str(title).lower()
    skip_words = ['gift card', 'ebook', 'software', 'mp3', 'music download', 
                  'virtual', 'digital code', 'subscription']
    for w in skip_words:
        if w in title_lower:
            return False, f'virtual_product:{w}'
    
    return True, 'ok'

def process_category(cat_name, cat_config, target_count, seen_asins):
    """Stream and filter products from one Amazon category."""
    cat_id, level1, level2, pmin, pmax = cat_config
    url = f"{BASE_URL}/meta_{cat_name}.jsonl"
    
    print(f"\n{'='*60}")
    print(f"Loading: {cat_name} → {level1}/{level2} (target: {target_count})")
    print(f"URL: {url}")
    
    collected = []
    rejected = []
    scanned = 0
    
    try:
        r = requests.get(url, stream=True, timeout=30)
        if r.status_code != 200:
            print(f"  ERROR: HTTP {r.status_code}")
            return collected, rejected
        
        for line in r.iter_lines():
            if not line:
                continue
            scanned += 1
            if scanned % 500 == 0:
                print(f"  Scanned {scanned}... collected {len(collected)}")
            if len(collected) >= target_count:
                break
            
            try:
                item = json.loads(line)
            except:
                continue
            
            asin = item.get('parent_asin', '')
            if asin in seen_asins:
                rejected.append({'asin': asin, 'title': item.get('title',''), 'reason': 'duplicate_asin'})
                continue
            
            ok, reason = filter_product(item)
            if not ok:
                rejected.append({'asin': asin, 'title': item.get('title',''), 'reason': reason})
                continue
            
            # Extract fields
            title = str(item.get('title', '')).strip()
            price_usd = float(item.get('price', 0))
            img_urls = extract_img_urls(item.get('images', []))
            store = str(item.get('store', '') or '其他品牌').strip()
            desc_en = extract_text(item.get('description'))
            feats_en = extract_text(item.get('features'))
            categories = item.get('categories', [])
            
            # Combine description
            full_desc_en = (desc_en + ' ' + feats_en).strip()[:2000]
            
            collected.append({
                'parent_asin': asin,
                'title_en': title,
                'price_usd': price_usd,
                'img_urls': img_urls[:5],
                'store': store,
                'desc_en': full_desc_en,
                'categories': categories,
                'cat_name': cat_name,
                'cat_id': cat_id,
                'level1': level1,
                'level2': level2,
                'pmin': pmin,
                'pmax': pmax,
            })
            seen_asins.add(asin)
        
    except Exception as e:
        print(f"  ERROR: {e}")
    
    print(f"  Done: scanned={scanned}, collected={len(collected)}, rejected={len(rejected)}")
    return collected, rejected

def build_goods(products, start_id=10001):
    """Build final goods records with translation, prices, images."""
    goods = []
    goods_id = start_id
    img_ok = 0
    img_fail = 0
    translate_ok = 0
    translate_fail = 0
    
    for i, p in enumerate(products):
        if i % 50 == 0:
            print(f"\nProcessing {i+1}/{len(products)}...")
        
        # Translate title
        title_cn = translate_title(p['title_en'])
        if title_cn and any('\u4e00' <= c <= '\u9fff' for c in title_cn):
            translate_ok += 1
        else:
            title_cn = p['title_en'][:100]
            translate_fail += 1
        
        # Generate subtitle (卖点)
        subtitle = f"{p['store']} {p['level1']} 精选好物"
        
        # Translate description
        try:
            desc_cn = translate_text(p['desc_en'], max_len=300) if p['desc_en'] else ''
            if not desc_cn:
                desc_cn = f"{title_cn}，{p['store']}品牌优质产品。精选材料，品质保障。"
        except:
            desc_cn = f"{title_cn}，{p['store']}品牌优质产品。"
        
        # Generate prices
        original_price, sale_price, group_price = gen_prices(
            p['cat_id'], p['price_usd'], p['pmin'], p['pmax'])
        
        # Generate stock/sales
        stock, sales_count = gen_stock_sales()
        recommend_weight = gen_recommend_weight()
        status = gen_status()
        
        # Download main image
        img_path_local = ''
        img_downloaded = False
        for img_url in p['img_urls'][:3]:  # Try up to 3 images
            try:
                save_path = IMAGE_DIR / str(goods_id) / "main.jpg"
                if download_image(img_url, save_path):
                    img_path_local = f"/images/goods/{goods_id}/main.jpg"
                    img_ok += 1
                    img_downloaded = True
                    break
            except:
                continue
        
        if not img_downloaded:
            img_fail += 1
            # Use Amazon URL as fallback
            img_path_local = p['img_urls'][0] if p['img_urls'] else ''
        
        # Build image list
        img_list = [img_path_local]
        for extra_url in p['img_urls'][1:3]:
            img_list.append(extra_url)
        
        goods.append({
            'goods_id': goods_id,
            'source_platform': 'AMAZON_REVIEWS_2023',
            'external_spu_id': p['parent_asin'],
            'original_title': p['title_en'],
            'goods_name': title_cn,
            'original_category': p['cat_name'],
            'category_level_1': p['level1'],
            'category_level_2': p['level2'],
            'category_id': p['cat_id'],
            'brand_name': p['store'],
            'main_image': img_path_local,
            'image_list': img_list,
            'original_description': p['desc_en'][:500],
            'sub_title': subtitle,
            'description': desc_cn,
            'original_price': original_price,
            'sale_price': sale_price,
            'group_price': group_price,
            'stock': stock,
            'sales_count': sales_count,
            'recommend_weight': recommend_weight,
            'status': status,
            'source_url': f"https://www.amazon.com/dp/{p['parent_asin']}",
        })
        goods_id += 1
    
    print(f"\nImage: OK={img_ok}, FAIL={img_fail}")
    print(f"Translate: OK={translate_ok}, FAIL={translate_fail}")
    return goods

def generate_sql(goods):
    """Generate SQL INSERT statements."""
    lines = []
    lines.append("-- Amazon Reviews 2023 商品数据导入")
    lines.append("-- 生成时间: " + time.strftime('%Y-%m-%d %H:%M:%S'))
    lines.append("SET NAMES utf8mb4;")
    lines.append("SET FOREIGN_KEY_CHECKS=0;")
    lines.append("")
    
    # Clear old data
    lines.append("-- 清除旧数据")
    lines.append("DELETE FROM goods_spu WHERE spu_id BETWEEN 10001 AND 10500;")
    lines.append("DELETE FROM goods_sku WHERE sku_id BETWEEN 100001 AND 100500;")
    lines.append("DELETE FROM goods_image WHERE spu_id BETWEEN 10001 AND 10500;")
    lines.append("DELETE FROM sku WHERE goods_id BETWEEN 10001 AND 10500;")
    lines.append("DELETE FROM sc_sku_activity WHERE goods_id BETWEEN 10001 AND 10500;")
    lines.append("")
    
    for g in goods:
        spu_id = g['goods_id']
        sku_id = spu_id + 90000  # 100001+
        sku_code = str(spu_id)  # Bridge to legacy
        
        # goods_spu
        lines.append(f"INSERT INTO goods_spu (spu_id, merchant_id, shop_id, category_id, brand_name, goods_name, sub_title, main_image, description, source_type, status, audit_status, recommend_weight, create_time, update_time) VALUES ({spu_id}, 1, 2001, {g['category_id']}, '{esc_sql(g['brand_name'])}', '{esc_sql(g['goods_name'])}', '{esc_sql(g['sub_title'])}', '{esc_sql(g['main_image'])}', '{esc_sql(g['description'])}', 'CRAWL', '{g['status']}', 'APPROVED', {g['recommend_weight']}, NOW(), NOW());")
        
        # goods_sku
        lines.append(f"INSERT INTO goods_sku (sku_id, spu_id, sku_code, sku_name, original_price, sale_price, group_price, stock, locked_stock, sales_count, is_default, status, create_time, update_time) VALUES ({sku_id}, {spu_id}, '{sku_code}', '{esc_sql(g['goods_name'])}', {g['original_price']}, {g['sale_price']}, {g['group_price']}, {g['stock']}, 0, {g['sales_count']}, 1, 'ON_SALE', NOW(), NOW());")
        
        # goods_image
        for idx, img_url in enumerate(g['image_list'][:3]):
            lines.append(f"INSERT INTO goods_image (spu_id, image_url, sort_order, create_time) VALUES ({spu_id}, '{esc_sql(img_url)}', {idx}, NOW());")
        
        # Legacy sku table (bridge)
        lines.append(f"INSERT IGNORE INTO sku (goods_id, goods_name, create_time) VALUES ({sku_code}, '{esc_sql(g['goods_name'])}', NOW());")
        
        # sc_sku_activity (bridge)
        lines.append(f"INSERT IGNORE INTO sc_sku_activity (goods_id, activity_id, create_time) VALUES ({sku_code}, 1001001, NOW());")
    
    lines.append("")
    lines.append("SET FOREIGN_KEY_CHECKS=1;")
    lines.append(f"-- Total: {len(goods)} goods inserted")
    return '\n'.join(lines)

def generate_report(goods, rejected, img_stats):
    """Generate data quality report."""
    from collections import Counter
    
    cat_counts = Counter(g['category_level_1'] + '/' + g['category_level_2'] for g in goods)
    price_ranges = {'0-50': 0, '50-100': 0, '100-500': 0, '500-1000': 0, '1000-5000': 0, '5000+': 0}
    sales_ranges = {'0-100': 0, '100-1000': 0, '1000-5000': 0, '5000-20000': 0, '20000+': 0}
    
    for g in goods:
        p = g['original_price']
        if p < 50: price_ranges['0-50'] += 1
        elif p < 100: price_ranges['50-100'] += 1
        elif p < 500: price_ranges['100-500'] += 1
        elif p < 1000: price_ranges['500-1000'] += 1
        elif p < 5000: price_ranges['1000-5000'] += 1
        else: price_ranges['5000+'] += 1
        
        s = g['sales_count']
        if s < 100: sales_ranges['0-100'] += 1
        elif s < 1000: sales_ranges['100-1000'] += 1
        elif s < 5000: sales_ranges['1000-5000'] += 1
        elif s < 20000: sales_ranges['5000-20000'] += 1
        else: sales_ranges['20000+'] += 1
    
    lines = [
        "# 数据质量报告",
        f"\n生成时间: {time.strftime('%Y-%m-%d %H:%M:%S')}",
        f"\n## 1. 总览",
        f"- 商品总数: {len(goods)}",
        f"- 被拒绝商品数: {len(rejected)}",
        f"- 图片下载成功: {img_stats['ok']}",
        f"- 图片下载失败: {img_stats['fail']}",
        f"- 图片成功率: {img_stats['ok']/(img_stats['ok']+img_stats['fail'])*100:.1f}%" if (img_stats['ok']+img_stats['fail'])>0 else "- 图片成功率: N/A",
        f"\n## 2. 分类分布",
    ]
    for cat, cnt in sorted(cat_counts.items()):
        lines.append(f"- {cat}: {cnt}条")
    lines.append("\n## 3. 价格分布")
    for r, cnt in price_ranges.items():
        lines.append(f"- ¥{r}: {cnt}条")
    lines.append("\n## 4. 销量分布")
    for r, cnt in sales_ranges.items():
        lines.append(f"- {r}: {cnt}条")
    lines.append("\n## 5. 拒绝原因统计")
    reject_reasons = Counter(r['reason'] for r in rejected)
    for reason, cnt in reject_reasons.most_common(10):
        lines.append(f"- {reason}: {cnt}条")
    
    return '\n'.join(lines)

# ── Main ─────────────────────────────────────────────────────────────
def main():
    global SAMPLE_MODE
    
    if '--sample' in sys.argv:
        idx = sys.argv.index('--sample')
        sample_count = int(sys.argv[idx+1]) if idx+1 < len(sys.argv) else 20
        SAMPLE_MODE = True
        per_cat = max(2, sample_count // 10)
        print(f"SAMPLE MODE: {per_cat} per category, {per_cat*10} total")
    else:
        per_cat = TARGET_PER_CAT
    
    OUTPUT_DIR.mkdir(exist_ok=True)
    IMAGE_DIR.mkdir(parents=True, exist_ok=True)
    
    all_products = []
    all_rejected = []
    seen_asins = set()
    
    for cat_name, cat_config in CAT_MAP.items():
        products, rejected = process_category(cat_name, cat_config, per_cat, seen_asins)
        all_products.extend(products)
        all_rejected.extend(rejected)
    
    print(f"\n{'='*60}")
    print(f"Total products collected: {len(all_products)}")
    print(f"Total rejected: {len(all_rejected)}")
    
    if not all_products:
        print("ERROR: No products collected!")
        return
    
    # Build goods with translation and images
    goods = build_goods(all_products)
    
    # Count image stats
    img_ok = sum(1 for g in goods if g['main_image'].startswith('/images/'))
    img_fail = len(goods) - img_ok
    img_stats = {'ok': img_ok, 'fail': img_fail}
    
    # Write CSV
    with open(CSV_FILE, 'w', newline='', encoding='utf-8') as f:
        if goods:
            writer = csv.DictWriter(f, fieldnames=goods[0].keys())
            writer.writeheader()
            writer.writerows(goods)
    print(f"\nCSV written: {CSV_FILE}")
    
    # Write JSON
    with open(JSON_FILE, 'w', encoding='utf-8') as f:
        json.dump(goods, f, ensure_ascii=False, indent=2)
    print(f"JSON written: {JSON_FILE}")
    
    # Write SQL
    sql = generate_sql(goods)
    with open(SQL_FILE, 'w', encoding='utf-8') as f:
        f.write(sql)
    print(f"SQL written: {SQL_FILE}")
    
    # Write rejected
    with open(REJECTED_FILE, 'w', newline='', encoding='utf-8') as f:
        if all_rejected:
            writer = csv.DictWriter(f, fieldnames=all_rejected[0].keys())
            writer.writeheader()
            writer.writerows(all_rejected)
    print(f"Rejected written: {REJECTED_FILE}")
    
    # Write report
    report = generate_report(goods, all_rejected, img_stats)
    with open(REPORT_FILE, 'w', encoding='utf-8') as f:
        f.write(report)
    print(f"Report written: {REPORT_FILE}")
    
    print(f"\n{'='*60}")
    print(f"DONE! {len(goods)} goods generated.")
    print(f"Import SQL: mysql -h127.0.0.1 -uroot -p12345678 group_buy_market < {SQL_FILE}")

if __name__ == '__main__':
    main()
