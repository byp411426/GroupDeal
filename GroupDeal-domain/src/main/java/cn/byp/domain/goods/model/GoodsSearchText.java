package cn.byp.domain.goods.model;

import java.text.Normalizer;
import java.util.Locale;

/**
 * 商品搜索统一归一化规则。
 * 保留各语言的字母和数字，消除大小写、全半角、空白和常见分隔符差异。
 */
public final class GoodsSearchText {

    private GoodsSearchText() {
    }

    public static String normalize(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFKC)
                .toLowerCase(Locale.ROOT)
                .replaceAll("[\\p{Z}\\p{P}\\p{S}]+", "");
    }

    public static String combine(String... values) {
        StringBuilder combined = new StringBuilder();
        if (values != null) {
            for (String value : values) {
                combined.append(normalize(value));
            }
        }
        return combined.toString();
    }
}
