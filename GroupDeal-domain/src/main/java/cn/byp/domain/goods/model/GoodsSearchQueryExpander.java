package cn.byp.domain.goods.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 商品检索词簇。用于把用户常用说法扩展为商品标题中可能出现的别名，
 * ES 主检索与 MySQL 容灾检索必须共用这一份规则。
 */
public final class GoodsSearchQueryExpander {

    private static final List<List<String>> TERM_CLUSTERS = List.of(
            List.of("苹果手机", "iPhone", "Apple iPhone", "Apple手机"),
            List.of("手机", "智能手机", "smartphone", "安卓手机", "Android手机"),
            List.of("手机壳", "保护壳", "手机套", "保护套", "phone case"),
            List.of("保护膜", "钢化膜", "屏幕膜", "屏幕保护膜", "screen protector"),
            List.of("耳机", "耳麦", "蓝牙耳机", "headphone", "headset", "earbuds"),
            List.of("电脑", "笔记本电脑", "笔记本", "laptop", "notebook", "PC"),
            List.of("充电器", "充电头", "电源适配器", "charger", "adapter"),
            List.of("女装", "女士服装", "连衣裙", "女式上衣"),
            List.of("冰箱", "冷藏柜", "冷冻柜", "refrigerator")
    );

    private GoodsSearchQueryExpander() {
    }

    public static List<String> expand(String keyword) {
        Set<String> terms = new LinkedHashSet<>();
        if (keyword == null || GoodsSearchText.normalize(keyword).isEmpty()) {
            return new ArrayList<>();
        }
        terms.add(keyword.trim());

        String normalizedKeyword = GoodsSearchText.normalize(keyword);
        List<List<String>> exactClusters = TERM_CLUSTERS.stream()
                .filter(cluster -> cluster.stream()
                        .map(GoodsSearchText::normalize)
                        .anyMatch(normalizedKeyword::equals))
                .toList();

        List<List<String>> matchedClusters = exactClusters.isEmpty()
                ? TERM_CLUSTERS.stream()
                    .filter(cluster -> cluster.stream()
                            .map(GoodsSearchText::normalize)
                            .filter(alias -> alias.length() >= 2)
                            .anyMatch(normalizedKeyword::contains))
                    .toList()
                : exactClusters;

        matchedClusters.forEach(terms::addAll);
        return new ArrayList<>(terms);
    }
}
