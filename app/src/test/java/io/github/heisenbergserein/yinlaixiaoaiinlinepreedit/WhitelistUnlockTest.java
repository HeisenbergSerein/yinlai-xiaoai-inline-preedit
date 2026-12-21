// 验证候选字段类型契约与目标集判断边界。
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
    public void targetSetRequiresSingletonElement() throws Exception {
        Method isTargetSet = WhitelistUnlock.class.getDeclaredMethod("isTargetSet", Object.class);
        isTargetSet.setAccessible(true);

        assertTrue((Boolean) isTargetSet.invoke(
                null, Collections.singleton("com.android.quicksearchbox")
        ));
        assertFalse((Boolean) isTargetSet.invoke(
                null, Collections.singleton(new Object())
        ));
    }

    @Test
    public void targetSetSizeFailurePropagates() throws Exception {
        Method isTargetSet = WhitelistUnlock.class.getDeclaredMethod("isTargetSet", Object.class);
        isTargetSet.setAccessible(true);
        Set<String> unreadableSet = new AbstractSet<String>() {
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
            isTargetSet.invoke(null, unreadableSet);
            fail("不可判定候选不能被当作非目标集吞掉。");
        } catch (InvocationTargetException expected) {
            assertTrue(expected.getCause() instanceof IllegalStateException);
        }
    }
}
