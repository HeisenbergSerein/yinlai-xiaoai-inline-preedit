// 在冷路径安全定位白名单；每个进程最多完整扫描一次，不确定时停止替换。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Set;

public final class WhitelistUnlock {
    private static final String KNOWN_CLASS_NAME = "cb2";
    private static final String KNOWN_FIELD_NAME = "o";

    private static final int MAX_CLASS_NAMES = 8192;
    private static final int MAX_COMPATIBLE_FIELDS = 64;
    private static final long SCAN_TIMEOUT_NANOS = 500_000_000L;

    private static final Object SCAN_LOCK = new Object();
    private static final UnsafeAccess UNSAFE = UnsafeAccess.create();
    private static boolean fullScanAttempted;

    private WhitelistUnlock() {
    }

    public enum Code {
        SUCCESS_KNOWN,
        SUCCESS_SCAN,
        NOT_FOUND,
        AMBIGUOUS,
        REPLACE_FAILED,
        ERROR
    }

    public static final class Result {
        public final Code code;
        public final String detail;

        private Result(Code code, String detail) {
            this.code = code;
            this.detail = detail == null ? "" : detail;
        }

        public boolean isSuccess() {
            return code == Code.SUCCESS_KNOWN || code == Code.SUCCESS_SCAN;
        }

        private static Result of(Code code, String detail) {
            return new Result(code, detail);
        }
    }

    private static final class Candidate {
        private final Field field;

        private Candidate(Field field) {
            this.field = field;
        }
    }

    public static Result install(ClassLoader classLoader) {
        return install(classLoader, true);
    }

    public static Result installKnownOnly(ClassLoader classLoader) {
        return install(classLoader, false);
    }

    private static Result install(ClassLoader classLoader, boolean allowScan) {
        if (classLoader == null) {
            return Result.of(Code.ERROR, "null-class-loader");
        }
        try {
            Candidate known = findKnownCandidate(classLoader);
            if (known != null) {
                return replace(known, Code.SUCCESS_KNOWN);
            }
            return allowScan
                    ? scanOnce(classLoader)
                    : Result.of(Code.NOT_FOUND, "known-only-not-found");
        } catch (Throwable throwable) {
            return Result.of(Code.ERROR, "install-uncertain-" + reasonClass(throwable));
        }
    }

    private static Candidate findKnownCandidate(ClassLoader classLoader) throws Throwable {
        final Class<?> owner;
        final Field field;
        try {
            owner = Class.forName(KNOWN_CLASS_NAME, false, classLoader);
            field = owner.getDeclaredField(KNOWN_FIELD_NAME);
        } catch (ClassNotFoundException | NoSuchFieldException missing) {
            return null;
        }

        if (!isCompatibleStaticField(field)) {
            return null;
        }

        return readMatchingCandidate(field);
    }

    private static Result scanOnce(ClassLoader classLoader) {
        synchronized (SCAN_LOCK) {
            if (fullScanAttempted) {
                return Result.of(Code.ERROR, "scan-already-attempted");
            }
            fullScanAttempted = true;
        }
        return scanForCandidate(classLoader);
    }

    private static Result scanForCandidate(ClassLoader classLoader) {
        if (UNSAFE == null) {
            return Result.of(Code.ERROR, "unsafe-unavailable");
        }

        final long deadline = System.nanoTime() + SCAN_TIMEOUT_NANOS;
        final Set<String> seenNames = new HashSet<>();
        Candidate match = null;
        int classNameCount = 0;
        int compatibleFieldCount = 0;
        int dexFileCount = 0;

        try {
            Object dexElements = findDexElements(classLoader);
            int elementCount = Array.getLength(dexElements);

            for (int elementIndex = 0; elementIndex < elementCount; elementIndex++) {
                checkDeadline(deadline);
                Object element = Array.get(dexElements, elementIndex);

                Object dexFile = readField(element, "dexFile");
                if (dexFile == null) {
                    continue;
                }
                dexFileCount++;

                Enumeration<?> names = openEntries(dexFile);
                if (names == null) {
                    return Result.of(Code.ERROR, "dex-enumeration-failed");
                }

                while (names.hasMoreElements()) {
                    checkDeadline(deadline);

                    Object next = names.nextElement();
                    if (!(next instanceof String)) {
                        return Result.of(Code.ERROR, "invalid-class-name");
                    }
                    String className = (String) next;
                    if (!isShortTopLevelName(className)) {
                        continue;
                    }
                    if (++classNameCount > MAX_CLASS_NAMES) {
                        return Result.of(Code.ERROR, "class-name-limit");
                    }
                    if (!seenNames.add(className)) {
                        continue;
                    }

                    Class<?> owner = Class.forName(className, false, classLoader);
                    Field[] fields = owner.getDeclaredFields();

                    for (Field field : fields) {
                        checkDeadline(deadline);
                        if (!isCompatibleStaticField(field)) {
                            continue;
                        }
                        if (++compatibleFieldCount > MAX_COMPATIBLE_FIELDS) {
                            return Result.of(Code.ERROR, "compatible-field-limit");
                        }

                        Candidate candidate = readMatchingCandidate(field);
                        checkDeadline(deadline);
                        if (candidate == null) {
                            continue;
                        }
                        if (match != null) {
                            return Result.of(Code.AMBIGUOUS, "multiple-matches");
                        }
                        match = candidate;
                    }
                }
            }

            checkDeadline(deadline);
            if (dexFileCount == 0) {
                return Result.of(Code.ERROR, "dex-file-missing");
            }
            if (match == null) {
                return Result.of(Code.NOT_FOUND, "scan-not-found");
            }
            return replace(match, Code.SUCCESS_SCAN);
        } catch (ScanTimeoutException timeout) {
            return Result.of(Code.ERROR, "scan-timeout");
        } catch (Throwable throwable) {
            return Result.of(Code.ERROR, "scan-uncertain-" + reasonClass(throwable));
        }
    }

    private static Candidate readMatchingCandidate(Field field) throws Throwable {
        if (!isCompatibleStaticField(field)) {
            return null;
        }
        Object value = readStaticValue(field);
        return isTargetSet(value) ? new Candidate(field) : null;
    }

    private static Result replace(Candidate candidate, Code successCode) {
        Field field = candidate.field;
        if (!isCompatibleStaticField(field)) {
            return Result.of(Code.REPLACE_FAILED, "incompatible-field-type");
        }

        try {
            Object current = readStaticValue(field);
            if (current == AlwaysTrueSet.INSTANCE) {
                return success(successCode);
            }
            if (!isTargetSet(current)) {
                return Result.of(Code.REPLACE_FAILED, "target-changed");
            }
        } catch (Throwable throwable) {
            return Result.of(Code.REPLACE_FAILED, "recheck-" + reasonClass(throwable));
        }

        if (!replaceWithUnsafe(field)) {
            return Result.of(Code.REPLACE_FAILED, "write-state-unknown");
        }

        if (verifyReplacement(field)) {
            return success(successCode);
        }

        return Result.of(Code.REPLACE_FAILED, "write-state-unknown");
    }

    private static Result success(Code code) {
        return Result.of(code, code == Code.SUCCESS_KNOWN ? "known" : "scan");
    }

    private static boolean verifyReplacement(Field field) {
        if (!isCompatibleStaticField(field)) {
            return false;
        }
        try {
            return readStaticValue(field) == AlwaysTrueSet.INSTANCE;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object readStaticValue(Field field) throws Throwable {
        UnsafeAccess unsafe = UNSAFE;
        if (unsafe == null) {
            throw new UnsafeUnavailableException();
        }
        return unsafe.getObject(field);
    }

    private static boolean replaceWithUnsafe(Field field) {
        if (!isCompatibleStaticField(field) || UNSAFE == null) {
            return false;
        }
        try {
            UNSAFE.putObject(field, AlwaysTrueSet.INSTANCE);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    private static Object findDexElements(ClassLoader classLoader) throws Throwable {
        Object pathList = readField(classLoader, "pathList");
        Object dexElements = readField(pathList, "dexElements");
        if (dexElements == null || !dexElements.getClass().isArray()) {
            throw new IllegalStateException("invalid-dex-elements");
        }
        return dexElements;
    }

    private static Enumeration<?> openEntries(Object dexFile) throws Throwable {
        Method entriesMethod = findMethod(dexFile.getClass(), "entries");
        entriesMethod.setAccessible(true);
        Object entries = entriesMethod.invoke(dexFile);
        return entries instanceof Enumeration<?> ? (Enumeration<?>) entries : null;
    }

    private static Object readField(Object target, String fieldName) throws Throwable {
        if (target == null) {
            throw new NullPointerException("null-field-owner");
        }
        Field field = findField(target.getClass(), fieldName);
        field.setAccessible(true);
        return field.get(target);
    }

    private static Field findField(Class<?> type, String fieldName)
            throws NoSuchFieldException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredField(fieldName);
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldException(fieldName);
    }

    private static Method findMethod(Class<?> type, String methodName)
            throws NoSuchMethodException {
        for (Class<?> current = type; current != null; current = current.getSuperclass()) {
            try {
                return current.getDeclaredMethod(methodName);
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodException(methodName);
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

    private static boolean isShortTopLevelName(String className) {
        return !className.isEmpty()
                && className.length() <= 5
                && className.indexOf('.') < 0
                && className.indexOf('$') < 0
                && className.indexOf('/') < 0;
    }

    private static String reasonClass(Throwable throwable) {
        if (throwable == null) {
            return "Unknown";
        }
        try {
            String name = throwable.getClass().getSimpleName();
            return name.isEmpty() ? throwable.getClass().getName() : name;
        } catch (Throwable ignored) {
            return "Unknown";
        }
    }

    private static void checkDeadline(long deadline) {
        if (System.nanoTime() - deadline >= 0L) {
            throw new ScanTimeoutException();
        }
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

    private static final class UnsafeUnavailableException extends IllegalStateException {
        private UnsafeUnavailableException() {
            super("unsafe-unavailable");
        }
    }

    private static final class ScanTimeoutException extends RuntimeException {
        private ScanTimeoutException() {
        }
    }
}
