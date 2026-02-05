package cn.byp.domain.activity.model.valobj;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@AllArgsConstructor
@NoArgsConstructor
//枚举值不能修改，不能有set方法
public enum DiscountTypeEum {
    //两种枚举值
    BASE(0,"基础优惠"),
    TAG(1,"人群标签");

    private Integer code;
    private String Info;

    public static DiscountTypeEum getByCode(Integer code) {
        switch (code){
            case 0:
                return BASE;
            case 1:
                return TAG;
            default:
                throw new RuntimeException("err code!");
        }

    }


}
