package cn.byp.types.annotations;

import java.lang.annotation.*;
//运行时有效
@Retention(RetentionPolicy.RUNTIME)
//作用在字段上
@Target({ElementType.FIELD})

@Documented
public @interface DCCValue {
    String value() default "";
}
