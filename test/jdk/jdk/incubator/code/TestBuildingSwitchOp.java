import jdk.incubator.code.*;
import jdk.incubator.code.dialect.core.CoreOp;
import jdk.incubator.code.dialect.core.CoreType;
import jdk.incubator.code.dialect.java.MethodRef;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.List;

import static jdk.incubator.code.dialect.core.CoreOp.*;
import static jdk.incubator.code.dialect.java.JavaOp.*;
import static jdk.incubator.code.dialect.java.JavaType.*;

/*
 * @test
 * @modules jdk.incubator.code
 * @library lib
 * @run junit TestBuildingSwitchOp
 * @run main Unreflect TestBuildingSwitchOp
 * @run junit TestBuildingSwitchOp
 */
public class TestBuildingSwitchOp {

    @Reflect
    static String f(Integer i) {
        return switch (i) {
            case 1 -> "one";
            case null -> "null";
            default -> "other";
        };
    }

    @Test
    void test() throws NoSuchMethodException {
        FuncOp expected = Op.ofMethod(this.getClass().getDeclaredMethod("f", Integer.class)).get();

        var actual = func(expected.funcName(), CoreType.functionType(J_L_STRING, J_L_INTEGER)).body(b -> {
            var i = b.add(var("i", b.parameters().getFirst()));
            SwitchExpressionOp swop = switchExpression(b.parentBody(), b.add(varLoad(i)), J_L_STRING)
                    .predicate(l -> {
                        var target = l.parameters().getFirst();
                        var v = l.add(eq(
                                l.add(invoke(MethodRef.method(J_L_INTEGER, "intValue", CoreType.functionType(INT)), target)),
                                l.add(constant(INT, 1))));
                        l.add(core_yield(v));
                    }).action(a -> {
                        var c = a.add(constant(J_L_STRING, "one"));
                        a.add(core_yield(c));
                    }).nullAction(a -> {
                        var c = a.add(constant(J_L_STRING, "null"));
                        a.add(core_yield(c));
                    }).defaultAction(a -> {
                        var c = a.add(constant(J_L_STRING, "other"));
                        a.add(core_yield(c));
                    }).build();

            b.add(return_(b.add(swop)));
        });

        Assertions.assertEquals(removeAttributes(expected).toText(), actual.toText());
    }

    @Reflect
    static String f2(Integer i) {
        return switch (i) {
            case null, default -> "null or other";
        };
    }

    @Test
    void test2() throws NoSuchMethodException {
        FuncOp expected = Op.ofMethod(this.getClass().getDeclaredMethod("f2", Integer.class)).get();

        var actual = func(expected.funcName(), CoreType.functionType(J_L_STRING, J_L_INTEGER)).body(b -> {
            var i = b.add(var("i", b.parameters().getFirst()));
            SwitchExpressionOp swop = switchExpression(b.parentBody(), b.add(varLoad(i)), J_L_STRING)
                    .nullDefault(a -> {
                        var c = a.add(constant(J_L_STRING, "null or other"));
                        a.add(core_yield(c));
                    }).build();

            b.add(return_(b.add(swop)));
        });

        Assertions.assertEquals(removeAttributes(expected).toText(), actual.toText());
    }

    @Reflect
    static String f3(Integer i) {
        String r;
        switch (i) {
            case Integer j when j > 0 -> r = ">0";
            default -> r = "other";
        }
        return r;
    }

    @Test
    void test3() throws NoSuchMethodException {
        FuncOp expected = Op.ofMethod(this.getClass().getDeclaredMethod("f3", Integer.class)).get();

        var actual = func(expected.funcName(), CoreType.functionType(J_L_STRING, J_L_INTEGER)).body(b -> {
            var i = b.add(var("i", b.parameters().getFirst()));
            var r = b.add(var("r", J_L_STRING));
            var target = b.add(varLoad(i));
            var patternVariable = b.add(var("j", J_L_INTEGER)); // pattern variable
            SwitchStatementOp swop = switchStatement(b.parentBody(), target)
                    .predicate(l -> {
                        var localTarget = l.parameters().getFirst();

                        var lhs = Body.Builder.of(l.parentBody(), CoreType.functionType(BOOLEAN));
                        var patternBody = Body.Builder.of(lhs, CoreType.functionType(Pattern.bindingType(J_L_INTEGER)));
                        var patternBlock = patternBody.entryBlock();
                        var typePattern = patternBlock.add(typePattern(J_L_INTEGER, "j"));
                        patternBlock.add(core_yield(typePattern));

                        var matchBody = Body.Builder.of(lhs, CoreType.functionType(VOID, J_L_INTEGER));
                        var matchBlock = matchBody.entryBlock();
                        matchBlock.add(varStore(patternVariable, matchBlock.parameters().getFirst()));
                        matchBlock.add(core_yield());

                        var matchOp = match(localTarget, patternBody, matchBody);

                        var guardBody = Body.Builder.of(l.parentBody(), CoreType.functionType(BOOLEAN));
                        var guardBlock = guardBody.entryBlock();
                        guardBlock.add(core_yield(guardBlock.add(gt(
                                        guardBlock.add(invoke(MethodRef.method(J_L_INTEGER, "intValue", INT), guardBlock.add(varLoad(patternVariable)))),
                                        guardBlock.add(constant(INT, 0))
                                ))
                        ));

                        lhs.entryBlock().add(core_yield(lhs.entryBlock().add(matchOp)));
                        var cand = conditionalAnd(List.of(lhs, guardBody));
                        l.add(core_yield(l.add(cand)));
                    }).action(a -> {
                        a.add(varStore(r, a.add(constant(J_L_STRING, ">0"))));
                        a.add(core_yield());
                    }).defaultAction(a -> {
                        a.add(varStore(r, a.add(constant(J_L_STRING, "other"))));
                        a.add(core_yield());
                    }).build();
            b.add(swop);
            b.add(return_(b.add(varLoad(r))));
        });

        Assertions.assertEquals(removeAttributes(expected).toText(), actual.toText());
    }

    static CoreOp.FuncOp removeAttributes(CoreOp.FuncOp fop) {
        return func(fop.funcName(), fop.invokableSignature()).body(b -> {
            b.transformBody(fop.body(), b.parameters(), CodeTransformer.DROP_LOCATION_TRANSFORMER);
        });
    }
}
