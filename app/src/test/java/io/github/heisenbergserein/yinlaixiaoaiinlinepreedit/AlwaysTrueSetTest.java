// 验证恒真集合的集合语义与无害修改行为。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit;

import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook.AlwaysTrueSet;

import org.junit.Test;

import java.util.Collections;
import java.util.Iterator;
import java.util.Set;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;

public final class AlwaysTrueSetTest {
    private final Set<String> set = AlwaysTrueSet.INSTANCE;

    @Test
    public void containsAlwaysReturnsTrue() {
        assertTrue(set.contains("anything"));
        assertTrue(set.contains(""));
        assertTrue(set.contains(null));
    }

    @Test
    public void keepsSingleElementShape() {
        assertEquals(1, set.size());
        assertFalse(set.isEmpty());

        Iterator<String> iterator = set.iterator();
        assertTrue(iterator.hasNext());
        assertEquals("com.android.quicksearchbox", iterator.next());
        assertFalse(iterator.hasNext());
    }

    @Test
    public void containsAllAlwaysReturnsTrue() {
        assertTrue(set.containsAll(Collections.emptySet()));
        assertTrue(set.containsAll(Collections.singleton("other")));
    }

    @Test
    public void modificationMethodsAreHarmless() {
        assertFalse(set.add("other"));
        assertFalse(set.addAll(Collections.singleton("other")));
        assertFalse(set.remove("com.android.quicksearchbox"));
        assertFalse(set.removeAll(Collections.singleton("other")));
        assertFalse(set.retainAll(Collections.singleton("other")));

        Iterator<String> iterator = set.iterator();
        iterator.next();
        iterator.remove();

        set.clear();

        assertEquals(1, set.size());
        assertTrue(set.contains("still-true"));
    }

    @Test
    public void followsSingleElementSetEquality() {
        Set<String> expected = Collections.singleton("com.android.quicksearchbox");

        assertEquals(expected, set);
        assertEquals(set, expected);
        assertEquals(expected.hashCode(), set.hashCode());
        assertNotEquals(Collections.singleton("other"), set);
    }
}
