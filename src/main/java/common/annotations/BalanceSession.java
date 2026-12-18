package common.annotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface BalanceSession {
    /**
     * Номер пользователя с единицы. Ноль выбирает всех пользователей.
     */
    int user() default 0;

    /**
     * Номер счёта с единицы. Ноль выбирает все счета выбранного пользователя.
     */
    int account() default 0;
}
