// 已知宿主白名单的冷路径替换；不确定即停，不批量初始化陌生类。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Set;

public final class WhitelistUnlock {
    private static final String KNOWN_CLASS_NAME = "cb2";
    private static final String KNOWN_FIELD_NAME = "o";
    private static final UnsafeAccess UNSAFE = UnsafeAccess.create();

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

    /** 被动尝试：宿主自己初始化已知类后才替换，绝不主动初始化。 */
    public static Result installIfReady(ClassLoader classLoader) {
        if (classLoader == null || UNSAFE == null) {
            return Result.of(Code.FATAL, UNSAFE == null ? "unsafe-unavailable" : "null-class-loader");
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
        try {
            Object current = UNSAFE.getObject(field);
            if (current == AlwaysTrueSet.INSTANCE) {
                return Result.of(Code.SUCCESS, "known");
            }
            if (current == null) {
                // 类尚未初始化或名单延迟赋值；等下一次输入再试。
                return Result.of(Code.RETRYABLE, "known-not-ready");
            }
            if (!isTargetSet(current)) {
                return Result.of(Code.FATAL, "target-changed");
            }
            UNSAFE.putObject(field, AlwaysTrueSet.INSTANCE);
            return UNSAFE.getObject(field) == AlwaysTrueSet.INSTANCE
                    ? Result.of(Code.SUCCESS, "known")
                    : Result.of(Code.FATAL, "write-state-unknown");
        } catch (Throwable throwable) {
            return Result.of(Code.FATAL, "replace-" + reasonClass(throwable));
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
        String name = throwable.getClass().getSimpleName();
        return name.isEmpty() ? throwable.getClass().getName() : name;
    }

    private static final class UnsafeAccess {
        private final Object unsafe;
        private final Method staticFieldBase;
        private final Method staticFieldOffset;
        private final Method getObject;
        private final Method putObjectVolatile;

        private UnsafeAccess(
                Object unsafe,
                Method staticFieldBase,
                Method staticFieldOffset,
                Method getObject,
                Method putObjectVolatile
        ) {
            this.unsafe = unsafe;
            this.staticFieldBase = staticFieldBase;
            this.staticFieldOffset = staticFieldOffset;
            this.getObject = getObject;
            this.putObjectVolatile = putObjectVolatile;
        }

        private static UnsafeAccess create() {
            try {
                Class<?> unsafeClass = Class.forName("sun.misc.Unsafe");
                Field unsafeField = unsafeClass.getDeclaredField("theUnsafe");
                unsafeField.setAccessible(true);
                Object unsafe = unsafeField.get(null);
                return new UnsafeAccess(
                        unsafe,
                        unsafeClass.getMethod("staticFieldBase", Field.class),
                        unsafeClass.getMethod("staticFieldOffset", Field.class),
                        unsafeClass.getMethod("getObject", Object.class, long.class),
                        unsafeClass.getMethod(
                                "putObjectVolatile",
                                Object.class,
                                long.class,
                                Object.class
                        )
                );
            } catch (Throwable ignored) {
                return null;
            }
        }

        private Object getObject(Field field) throws Throwable {
            Object base = staticFieldBase.invoke(unsafe, field);
            long offset = ((Number) staticFieldOffset.invoke(unsafe, field)).longValue();
            return getObject.invoke(unsafe, base, offset);
        }

        private void putObject(Field field, Object value) throws Throwable {
            Object base = staticFieldBase.invoke(unsafe, field);
            long offset = ((Number) staticFieldOffset.invoke(unsafe, field)).longValue();
            putObjectVolatile.invoke(unsafe, base, offset, value);
        }
    }
}
