package cn.byp.infrastructure.elasticsearch;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.Setting;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(indexName = "goods_spu_v2")
@Setting(shards = 1, replicas = 0)
public class GoodsSearchDocument {

    @Id
    private String spuId;

    @Field(type = FieldType.Text)
    private String goodsName;

    @Field(type = FieldType.Text)
    private String subTitle;

    @Field(type = FieldType.Keyword)
    private String brandName;

    /**
     * search_as_you_type 自动生成 _2gram/_3gram 子字段，用于前缀和输入联想召回。
     */
    @Field(type = FieldType.Search_As_You_Type, maxShingleSize = 3)
    private String searchAsYouType;

    /**
     * 去除空白、标点、大小写和全半角差异后的紧凑文本，覆盖型号类检索。
     */
    @Field(type = FieldType.Wildcard)
    private String normalizedText;

    @Field(type = FieldType.Long)
    private Long categoryId;

    @Field(type = FieldType.Double)
    private BigDecimal salePrice;

    @Field(type = FieldType.Double)
    private BigDecimal groupPrice;

    @Field(type = FieldType.Keyword)
    private String status;

    @Field(type = FieldType.Keyword, index = false)
    private String mainImage;

    @Field(type = FieldType.Integer)
    private Integer recommendWeight;
}
