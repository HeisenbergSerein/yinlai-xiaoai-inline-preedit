package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

public final class WhitelistUnlock {
    private static final String KNOWN_CLASS_NAME = "cb2";
    private static final String KNOWN_FIELD_NAME = "o";
    private static volatile UnsafeAccess cachedUnsafeAccess;

    private WhitelistUnlock() {
    }

    public enum Code {
        SUCCESS,
        RETRYABLE,
        FATAL
    }

    public static final class Result {
        public final Code code;
        public final String detail;

        private Result(Code code, String detail) {
            this.code = code;
            this.detail = detail;
        }

        public boolean isSuccess() {
            return code == Code.SUCCESS;
        }

        private static Result of(Code code, String detail) {
            return new Result(code, detail);
        }
    }

    /** 被动尝试：不触发宿主类 clinit，宿主字段只经 Unsafe 访问。 */
    public static Result installIfReady(ClassLoader classLoader) {
        if (classLoader == null) {
            return Result.of(Code.FATAL, "null-class-loader");
        }

        final Field field;
        try {
            Class<?> owner = Class.forName(KNOWN_CLASS_NAME, false, classLoader);
            field = owner.getDeclaredField(KNOWN_FIELD_NAME);
        } catch (ClassNotFoundException | NoSuchFieldException missing) {
            return Result.of(Code.FATAL, "known-structure-missing");
        } catch (Throwable throwable) {
            return Result.of(Code.FATAL, "known-init-" + reasonClass(throwable));
        }
        if (!isCompatibleStaticField(field)) {
            return Result.of(Code.FATAL, "incompatible-field-type");
        }

        List<String> failures = new ArrayList<>();
        UnsafeAccess access = getUnsafeAccess(failures);
        if (access == null) {
            return Result.of(Code.FATAL, "unsafe-unavailable-" + String.join(";", failures));
        }

        final UnsafeAccess.Location location;
        try {
            location = access.location(field);
        } catch (Throwable throwable) {
            return Result.of(
                    Code.FATAL, "replace-" + access.source + "-offset=" + reasonClass(throwable));
        }

        final Object current;
        try {
            current = access.read(location);
            if (current == AlwaysTrueSet.INSTANCE) {
                return Result.of(Code.SUCCESS, "known:" + access.source);
            }
            if (current == null) {
                return Result.of(Code.RETRYABLE, "known-not-ready:" + access.source);
            }
            if (!isTargetSet(current)) {
                return Result.of(Code.FATAL, "target-changed");
            }
        } catch (Throwable throwable) {
            return Result.of(
                    Code.FATAL, "replace-" + access.source + "-read=" + reasonClass(throwable));
        }

        final boolean swapped;
        try {
            swapped = access.compareAndSwap(location, current, AlwaysTrueSet.INSTANCE);
        } catch (Throwable throwable) {
            return Result.of(
                    Code.FATAL, "replace-" + access.source + "-write=" + reasonClass(throwable));
        }

        final Object verified;
        try {
            verified = access.read(location);
        } catch (Throwable throwable) {
            return Result.of(
                    Code.FATAL, "replace-" + access.source + "-verify=" + reasonClass(throwable));
        }
        if (verified == AlwaysTrueSet.INSTANCE) {
            return Result.of(Code.SUCCESS, "known:" + access.source);
        }
        return swapped
                ? Result.of(Code.FATAL, "write-state-unknown:" + access.source)
                : Result.of(Code.FATAL, "cas-mismatch:" + access.source);
    }

    private static UnsafeAccess getUnsafeAccess(List<String> failures) {
        UnsafeAccess access = cachedUnsafeAccess;
        if (access != null) {
            return access;
        }
        synchronized (WhitelistUnlock.class) {
            access = cachedUnsafeAccess;
            if (access != null) {
                return access;
            }
            access = UnsafeAccess.acquire(failures);
            if (access != null) {
                cachedUnsafeAccess = access;
            }
            return access;
        }
    }

    private static boolean isCompatibleStaticField(Field field) {
        Class<?> type = field.getType();
        return Modifier.isStatic(field.getModifiers())
                && !field.isSynthetic()
                && Set.class.isAssignableFrom(type)
                && type.isAssignableFrom(AlwaysTrueSet.class);
    }

    private static boolean isTargetSet(Object value) {
        if (!(value instanceof Set<?>)) {
            return false;
        }
        Set<?> set = (Set<?>) value;
        return set.size() == 1 && set.contains(AlwaysTrueSet.ELEMENT);
    }

    private static String reasonClass(Throwable throwable) {
        Throwable cause = throwable;
        while (cause instanceof InvocationTargetException
                && ((InvocationTargetException) cause).getCause() != null) {
            cause = ((InvocationTargetException) cause).getCause();
        }
        String name = simpleName(cause);
        Throwable nested = cause.getCause();
        if (nested != null && nested != cause) {
            name += ">" + simpleName(nested);
        }
        return name;
    }

    private static String simpleName(Throwable throwable) {
        String name = throwable.getClass().getSimpleName();
        return name.isEmpty() ? throwable.getClass().getName() : name;
    }

    // ART 没有 staticFieldBase/staticFieldOffset；静态字段 base 是声明类，offset 走 Field.getOffset。
    private static final class UnsafeAccess {
        private final Object unsafe;
        private final String source;
        private final Method fieldGetOffset;
        private final Method getObjectVolatile;
        private final Method compareAndSwapObject;

        private UnsafeAccess(
                Object unsafe,
                String source,
                Method fieldGetOffset,
                Method getObjectVolatile,
                Method compareAndSwapObject) {
            this.unsafe = unsafe;
            this.source = source;
            this.fieldGetOffset = fieldGetOffset;
            this.getObjectVolatile = getObjectVolatile;
            this.compareAndSwapObject = compareAndSwapObject;
        }

        private static UnsafeAccess acquire(List<String> failures) {
            final Class<?> type;
            try {
                type = Class.forName("sun.misc.Unsafe");
            } catch (Throwable throwable) {
                failures.add("class=" + reasonClass(throwable));
                return null;
            }

            Method fieldGetOffset = declaredMethod(
                    Field.class, "Field.getOffset", "getOffset", failures);
            if (fieldGetOffset == null) {
                return null;
            }
            Method getObjectVolatile = declaredMethod(
                    type, "getObjectVolatile", "getObjectVolatile",
                    failures, Object.class, long.class);
            if (getObjectVolatile == null) {
                return null;
            }
            Method compareAndSwapObject = declaredMethod(
                    type, "compareAndSwapObject", "compareAndSwapObject",
                    failures, Object.class, long.class, Object.class, Object.class);
            if (compareAndSwapObject == null) {
                return null;
            }

            Object instance = singleton(type, "THE_ONE", failures);
            if (instance != null) {
                return new UnsafeAccess(
                        instance, "unsafe-THE_ONE",
                        fieldGetOffset, getObjectVolatile, compareAndSwapObject);
            }

            instance = singleton(type, "theUnsafe", failures);
            if (instance != null) {
                return new UnsafeAccess(
                        instance, "unsafe-theUnsafe",
                        fieldGetOffset, getObjectVolatile, compareAndSwapObject);
            }

            final Constructor<?> constructor;
            try {
                constructor = type.getDeclaredConstructor();
            } catch (Throwable throwable) {
                failures.add("ctor:lookup=" + reasonClass(throwable));
                return null;
            }
            try {
                constructor.setAccessible(true);
            } catch (Throwable throwable) {
                failures.add("ctor:access=" + reasonClass(throwable));
                return null;
            }

            try {
                instance = constructor.newInstance();
            } catch (Throwable throwable) {
                failures.add("ctor:new=" + reasonClass(throwable));
                return null;
            }
            return new UnsafeAccess(
                    instance, "unsafe-ctor",
                    fieldGetOffset, getObjectVolatile, compareAndSwapObject);
        }

        private static Object singleton(Class<?> type, String name, List<String> failures) {
            final Field field;
            try {
                field = type.getDeclaredField(name);
            } catch (Throwable throwable) {
                failures.add(name + ":field=" + reasonClass(throwable));
                return null;
            }
            try {
                field.setAccessible(true);
            } catch (Throwable throwable) {
                failures.add(name + ":access=" + reasonClass(throwable));
                return null;
            }

            final Object instance;
            try {
                instance = field.get(null);
            } catch (Throwable throwable) {
                failures.add(name + ":get=" + reasonClass(throwable));
                return null;
            }
            if (instance == null) {
                failures.add(name + ":null");
            }
            return instance;
        }

        private static Method declaredMethod(
                Class<?> type,
                String label,
                String name,
                List<String> failures,
                Class<?>... parameterTypes) {
            final Method method;
            try {
                method = type.getDeclaredMethod(name, parameterTypes);
            } catch (Throwable throwable) {
                failures.add("lookup:" + label + "=" + reasonClass(throwable));
                return null;
            }
            try {
                method.setAccessible(true);
            } catch (Throwable throwable) {
                failures.add("access:" + label + "=" + reasonClass(throwable));
                return null;
            }
            return method;
        }

        private Location location(Field field) throws Throwable {
            Object base = field.getDeclaringClass();
            long offset = ((Number) invoke(fieldGetOffset, field)).longValue();
            return new Location(base, offset);
        }

        private Object read(Location location) throws Throwable {
            return invoke(getObjectVolatile, unsafe, location.base, location.offset);
        }

        private boolean compareAndSwap(Location location, Object expected, Object value)
                throws Throwable {
            return (Boolean) invoke(
                    compareAndSwapObject, unsafe, location.base, location.offset, expected, value);
        }

        private Object invoke(Method method, Object receiver, Object... arguments)
                throws Throwable {
            try {
                return method.invoke(receiver, arguments);
            } catch (InvocationTargetException exception) {
                Throwable cause = exception.getCause();
                throw cause == null ? exception : cause;
            }
        }

        private static final class Location {
            private final Object base;
            private final long offset;

            private Location(Object base, long offset) {
                this.base = base;
                this.offset = offset;
            }
        }
    }
}
