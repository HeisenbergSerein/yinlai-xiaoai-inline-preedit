// 验证候选字段类型契约、替换回读身份和候选判断异常的 fail-safe 行为。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit;

import org.junit.Test;

import java.util.Collection;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.AbstractSet;
import java.util.Collections;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook.AlwaysTrueSet;
import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook.WhitelistUnlock;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

public final class WhitelistUnlockTest {
    private static Set<String> target;
    private static HashSet<String> concreteSet;
    private static Object objectSet;
    private static Collection<String> collectionSet;
    private Set<String> instanceSet;

    @Test
    public void compatibleFieldRequiresStaticSetAssignableToAlwaysTrueSet() throws Exception {
        Method compatible = WhitelistUnlock.class.getDeclaredMethod(
                "isCompatibleStaticField",
                Field.class
        );
        compatible.setAccessible(true);

        assertTrue((Boolean) compatible.invoke(
                null,
                WhitelistUnlockTest.class.getDeclaredField("target")
        ));
        assertFalse((Boolean) compatible.invoke(
                null,
                WhitelistUnlockTest.class.getDeclaredField("concreteSet")
        ));
        assertFalse((Boolean) compatible.invoke(
                null,
                WhitelistUnlockTest.class.getDeclaredField("objectSet")
        ));
        assertFalse((Boolean) compatible.invoke(
                null,
                WhitelistUnlockTest.class.getDeclaredField("collectionSet")
        ));
        assertFalse((Boolean) compatible.invoke(
                null,
                WhitelistUnlockTest.class.getDeclaredField("instanceSet")
        ));
    }

    @Test
    public void verificationRequiresSingletonIdentity() throws Exception {
        Method verify = WhitelistUnlock.class.getDeclaredMethod("verifyReplacement", Field.class);
        verify.setAccessible(true);
        Field field = WhitelistUnlockTest.class.getDeclaredField("target");

        try {
            target = new AbstractSet<String>() {
                @Override
                public boolean contains(Object ignored) {
                    return true;
                }

                @Override
                public Iterator<String> iterator() {
                    return Collections.singleton(
                            "com.android.quicksearchbox"
                    ).iterator();
                }

                @Override
                public int size() {
                    return 1;
                }
            };
            assertFalse((Boolean) verify.invoke(null, field));

            target = AlwaysTrueSet.INSTANCE;
            assertTrue((Boolean) verify.invoke(null, field));
        } finally {
            target = null;
        }
    }

    @Test
    public void candidateFailurePropagatesAsUncertainty() throws Exception {
        Method read = WhitelistUnlock.class.getDeclaredMethod(
                "readMatchingCandidate",
                Field.class
        );
        read.setAccessible(true);
        Field field = WhitelistUnlockTest.class.getDeclaredField("target");

        try {
            target = new AbstractSet<String>() {
                @Override
                public Iterator<String> iterator() {
                    return Collections.emptyIterator();
                }

                @Override
                public int size() {
                    throw new IllegalStateException("unreadable-candidate");
                }
            };

            try {
                read.invoke(null, field);
                fail("不可判定候选不能返回 null 并让扫描继续替换。");
            } catch (InvocationTargetException expected) {
                assertTrue(expected.getCause() instanceof IllegalStateException);
            }
        } finally {
            target = null;
        }
    }
}
