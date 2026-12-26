import jdk.incubator.code.CodeTransformer;
import jdk.incubator.code.Op;
import jdk.incubator.code.Reflect;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

/*
 * @test
 * @modules jdk.incubator.code
 * @library lib
 * @compile TestLocalClass.java
 * @run junit TestLocalClass
 */
public class TestLocalClass {

    @Reflect
    void lc1(int param) {
        class LC1 {
            int m() {
                return param;
            }
        }
    }

    private int field;

    @Reflect
    void lc2() {
        class LC2 {
            int m() {
                return field;
            }
        }
    }

    @Test
    void printModels() {
        Arrays.stream(this.getClass().getDeclaredMethods()).filter(m -> m.isAnnotationPresent(Reflect.class))
                .map(m -> Op.ofMethod(m).get())
                .map(op -> op.transform(CodeTransformer.DROP_LOCATION_TRANSFORMER))
                .forEach(op -> System.out.println(op.toText()));
    }
}
