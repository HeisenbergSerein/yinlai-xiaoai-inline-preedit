// 仅为已知宿主的两处 contains 门控提供恒真集合，不作为通用 Set 实现使用。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Set;

public final class AlwaysTrueSet implements Set<String> {
    static final String ELEMENT = "com.android.quicksearchbox";

    public static final AlwaysTrueSet INSTANCE = new AlwaysTrueSet();

    private AlwaysTrueSet() {
    }

    /**
     * 逐键路径不读取状态、不创建对象、不记录日志、不反射、不装箱。
     */
    @Override
    public boolean contains(Object ignored) {
        return true;
    }

    /**
     * 保留单元素外形不等于满足完整 Set 契约；宿主增加其他用法时必须重新回归。
     */
    @Override
    public int size() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    @Override
    public Iterator<String> iterator() {
        return new Iterator<String>() {
            private boolean available = true;

            @Override
            public boolean hasNext() {
                return available;
            }

            @Override
            public String next() {
                if (!available) {
                    throw new NoSuchElementException();
                }
                available = false;
                return ELEMENT;
            }

            @Override
            public void remove() {
            }
        };
    }

    @Override
    public Object[] toArray() {
        return new Object[]{ELEMENT};
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T[] toArray(T[] array) {
        T[] result = array;
        if (array.length == 0) {
            result = (T[]) Array.newInstance(array.getClass().getComponentType(), 1);
        }
        result[0] = (T) ELEMENT;
        if (result.length > 1) {
            result[1] = null;
        }
        return result;
    }

    @Override
    public boolean add(String value) {
        return false;
    }

    @Override
    public boolean remove(Object value) {
        return false;
    }

    @Override
    public boolean containsAll(Collection<?> collection) {
        return true;
    }

    @Override
    public boolean addAll(Collection<? extends String> collection) {
        return false;
    }

    @Override
    public boolean retainAll(Collection<?> collection) {
        return false;
    }

    @Override
    public boolean removeAll(Collection<?> collection) {
        return false;
    }

    @Override
    public void clear() {
    }

    @Override
    public boolean equals(Object object) {
        if (object == this) {
            return true;
        }
        if (!(object instanceof Set<?>)) {
            return false;
        }
        try {
            Set<?> other = (Set<?>) object;
            return other.size() == 1 && other.contains(ELEMENT);
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public int hashCode() {
        return ELEMENT.hashCode();
    }

    @Override
    public String toString() {
        return "[" + ELEMENT + "]";
    }
}
