package common.annotations;

import common.extensions.APIVersionCondition;
import org.junit.jupiter.api.extension.ExtendWith;

import java.lang.annotation.*;

@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
@Inherited
@ExtendWith(APIVersionCondition.class)
public @interface APIVersion {
    String[] value();
}
