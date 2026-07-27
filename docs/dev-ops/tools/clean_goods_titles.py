#!/usr/bin/env python3
"""
P1-1+P1-2: Clean goods titles (strip leading model numbers) and de-template subtitles.
Usage: python3 clean_goods_titles.py | mysql -h127.0.0.1 -uroot -p12345678 group_buy_market
"""
import re

def esc(s):
    if s is None: return ''
    return str(s).replace("\\", "\\\\").replace("'", "\\'")

def clean_title(name):
    """Strip leading model-number segments, return (clean_name, model_str)."""
    model_parts = []
    remaining = name
    # Repeatedly strip leading model-number patterns
    while True:
        # 放宽匹配：大写字母2位以上 + 可选数字/连字符（如 WP, AEZ, VIROCHEMISTRY）
        m = re.match(r'^([A-Z]{2,}[\-]?\w*)\s*[，,\s、]\s*', remaining)
        if not m:
            # 纯数字型号 6位以上
            m2 = re.match(r'^(\d{6,})\s*[，,\s、]\s*', remaining)
            if not m2:
                break
            model_parts.append(m2.group(1))
            remaining = remaining[m2.end():]
        else:
            model_str_part = m.group(1)
            # 保留：必须含数字 或 长度>=4（如 WP67003405, AEZ73293801, UPTTHOW）
            # 跳过：纯品牌词如 Lurrose, Garnier, Balmain, Dokotoo（这些是品牌名不是型号）
            has_digit = bool(re.search(r'\d', model_str_part))
            is_long_upper = len(model_str_part) >= 5 and model_str_part.isupper()
            if has_digit or is_long_upper:
                model_parts.append(model_str_part)
                remaining = remaining[m.end():]
            else:
                break
    
    model_str = '、'.join(model_parts) if model_parts else ''
    
    # Check if remaining has Chinese
    has_chinese = bool(re.search(r'[\u4e00-\u9fff]', remaining))
    if not has_chinese or len(remaining.strip()) < 6:
        return None, model_str  # Signal to use fallback
    
    return remaining.strip(), model_str

def gen_subtitle(desc, brand, cat_name):
    """Generate subtitle from description first sentence."""
    if desc:
        # Find first sentence ending with 。or ，
        sentences = re.split(r'[。，；]', desc)
        for s in sentences:
            s = s.strip()
            if len(s) >= 15 and len(s) <= 35:
                return s
            if len(s) > 35:
                return s[:30] + '…'
        # Fallback: first 20 chars
        first = desc.strip()[:25]
        if first:
            return first + ('…' if len(desc) > 25 else '')
    # Ultimate fallback
    return f'{brand} {cat_name} 拼团特惠'

# Category names lookup (will be filled from DB)
CAT_NAMES = {}

# Read from stdin: SELECT spu_id, goods_name, brand_name, category_id, sub_title, description FROM goods_spu
# We'll generate UPDATE SQL
print("-- P1: Clean goods titles and subtitles")
print("SET NAMES utf8mb4;")
print("")

# We need category names - generate a subquery approach
# For simplicity, we'll use a JOIN in the UPDATE

# Print UPDATEs using a stored procedure approach for safety
print("-- Step 1: Clean model-number titles")
print("")

# We'll use a Python approach: read from mysql, process, output SQL
import subprocess, json, sys

# Query goods data
result = subprocess.run(
    ['mysql', '-h127.0.0.1', '-uroot', '-p12345678', 'group_buy_market', '-N', '-B', '-e',
     "SELECT s.spu_id, s.goods_name, s.brand_name, gc.category_name, s.sub_title, s.description FROM goods_spu s LEFT JOIN goods_category gc ON s.category_id = gc.category_id"],
    stdout=subprocess.PIPE, text=True
)

lines = result.stdout.strip().split('\n')
cleaned = 0
sub_titled = 0
skipped = 0

for line in lines:
    if not line.strip():
        continue
    parts = line.split('\t')
    if len(parts) < 6:
        skipped += 1
        continue
    spu_id = parts[0]
    goods_name = parts[1]
    brand_name = parts[2] or '其他品牌'
    cat_name = parts[3] or '商品'
    old_sub = parts[4] or ''
    desc = parts[5] or ''
    
    # P1-1: Clean title
    new_name, model_str = clean_title(goods_name)
    if new_name is None:
        # Fallback: brand + cat + first 12 chars of desc
        desc_short = re.sub(r'[^\u4e00-\u9fff\w]', '', desc)[:12]
        new_name = f'{brand_name} {cat_name} {desc_short}' if desc_short else f'{brand_name} {cat_name}'
        new_name = new_name[:80]
    
    if new_name != goods_name:
        cleaned += 1
        print(f"UPDATE goods_spu SET goods_name='{esc(new_name)}'", end='')
        if model_str:
            # Prepend model info to description
            new_desc = f'适配型号：{model_str}。' + desc if desc else f'适配型号：{model_str}。'
            print(f", description='{esc(new_desc[:500])}'", end='')
        print(f" WHERE spu_id={spu_id};")
        # Sync to goods_sku
        print(f"UPDATE goods_sku SET sku_name='{esc(new_name)}' WHERE spu_id={spu_id};")
        # Sync to legacy sku
        print(f"UPDATE sku SET goods_name='{esc(new_name)}' WHERE goods_id='{spu_id}';")
    
    # P1-2: De-template subtitle
    if '精选好物' in old_sub or not old_sub.strip():
        new_sub = gen_subtitle(desc, brand_name, cat_name)
        if new_sub != old_sub:
            sub_titled += 1
            print(f"UPDATE goods_spu SET sub_title='{esc(new_sub)}' WHERE spu_id={spu_id};")

print("")
print(f"-- Cleaned {cleaned} titles, de-templated {sub_titled} subtitles, skipped {skipped}")
print("SELECT 'P1 cleanup done!' AS result;")
