package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import android.app.Application;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.util.Log;
import android.view.inputmethod.EditorInfo;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.PackageNames;
import io.github.libxposed.api.XposedInterface.Chain;
import io.github.libxposed.api.XposedInterface.HookHandle;
import io.github.libxposed.api.XposedModule;
import io.github.libxposed.api.XposedModuleInterface.ModuleLoadedParam;
import io.github.libxposed.api.XposedModuleInterface.PackageReadyParam;

import static io.github.libxposed.api.XposedInterface.ExceptionMode.PROTECTIVE;
import static io.github.libxposed.api.XposedInterface.PRIORITY_DEFAULT;

public final class YinlaiModule extends XposedModule {
    private static final int MAX_INPUT_ATTEMPTS = 20;

    private final AtomicBoolean packageHandled = new AtomicBoolean();
    private final AtomicBoolean applicationHandled = new AtomicBoolean();
    private final AtomicBoolean serviceHandled = new AtomicBoolean();
    private final AtomicInteger inputAttempts = new AtomicInteger();

    private ClassLoader hostClassLoader;
    private volatile HookHandle applicationHook;
    private volatile HookHandle serviceHook;
    private volatile HookHandle inputHook;
    private volatile boolean installed;
    private volatile boolean abandoned;
    private volatile String processName;
    private volatile String currentDetail = "not-attempted";

    public YinlaiModule() {
    }

    @Override
    public void onModuleLoaded(ModuleLoadedParam param) {
        try {
            processName = param.getProcessName();
            log(Log.INFO, "YinlaiPinyin", processName);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onPackageReady(PackageReadyParam param) {
        try {
            if (!PackageNames.HOST_PACKAGE.equals(param.getPackageName())
                    || !PackageNames.HOST_PACKAGE.equals(processName)
                    || !packageHandled.compareAndSet(false, true)) {
                return;
            }
            hostClassLoader = param.getClassLoader();
            attemptInstall();
            try {
                for (KeyFacePatch.Result r : KeyFacePatch.tryPatchAll(hostClassLoader, this::deoptimize)) {
                    logDiagnostic(r.name + ":" + r.code.name().toLowerCase(Locale.ROOT) + ":" + r.detail);
                }
            } catch (Throwable throwable) {
                logDiagnostic("patch:failed:" + throwableType(throwable));
            }
            if (!isTerminal()) {
                installApplicationHook();
            }
            if (!isTerminal()) {
                installServiceHook();
            }
        } catch (Throwable throwable) {
            recordThrowable("package-ready", throwable);
        }
    }

    private boolean isTerminal() {
        return installed || abandoned;
    }

    private synchronized void attemptInstall() {
        if (isTerminal() || hostClassLoader == null) {
            return;
        }
        try {
            handleResult(WhitelistUnlock.installIfReady(hostClassLoader));
        } catch (Throwable throwable) {
            recordThrowable("attempt-install", throwable);
        }
        if (isTerminal()) {
            removeHooks();
        }
    }

    private void handleResult(WhitelistUnlock.Result result) {
        if (result.isSuccess()) {
            installed = true;
            logDiagnostic("installed:" + result.detail);
            return;
        }
        if (result.code == WhitelistUnlock.Code.FATAL) {
            abandoned = true;
            logDiagnostic("abandoned:" + result.detail);
            removeHooks();
            return;
        }
        logDiagnostic(result.code.name().toLowerCase(Locale.ROOT) + ":" + result.detail);
    }

    private synchronized void installApplicationHook() {
        if (applicationHook != null || applicationHandled.get() || isTerminal()) {
            return;
        }
        try {
            applicationHook = hook(Application.class.getDeclaredMethod("onCreate"))
                    .setPriority(PRIORITY_DEFAULT)
                    .setExceptionMode(PROTECTIVE)
                    .intercept(chain -> {
                        if (isTerminal()) {
                            removeHooks();
                            return chain.proceed();
                        }
                        try {
                            return chain.proceed();
                        } finally {
                            if (applicationHandled.compareAndSet(false, true)) {
                                removeApplicationHook();
                                if (!isTerminal()) {
                                    attemptInstall();
                                }
                            } else if (isTerminal()) {
                                removeHooks();
                            } else {
                                // 一次性闩锁已消费：只重试自撤，不牵连其他未终态路径。
                                removeApplicationHook();
                            }
                        }
                    });
        } catch (Throwable throwable) {
            failHook("application", throwable);
        }
    }

    private synchronized void installServiceHook() {
        if (serviceHook != null || serviceHandled.get() || isTerminal()) {
            return;
        }
        try {
            serviceHook = hook(InputMethodService.class.getDeclaredMethod("onCreate"))
                    .setPriority(PRIORITY_DEFAULT)
                    .setExceptionMode(PROTECTIVE)
                    .intercept(chain -> {
                        if (isTerminal()) {
                            removeHooks();
                            return chain.proceed();
                        }
                        try {
                            return chain.proceed();
                        } finally {
                            if (serviceHandled.compareAndSet(false, true)) {
                                if (isTerminal()) {
                                    removeHooks();
                                } else {
                                    installInputHook(chain.getThisObject().getClass());
                                    if (!isTerminal()) {
                                        removeServiceHook();
                                    }
                                    if (!isTerminal()) {
                                        attemptInstall();
                                    }
                                }
                            } else if (isTerminal()) {
                                removeHooks();
                            } else {
                                // 一次性闩锁已消费：只重试自撤，不牵连 Input 路径。
                                removeServiceHook();
                            }
                        }
                    });
        } catch (Throwable throwable) {
            failHook("service", throwable);
        }
    }

    private synchronized void installInputHook(Class<?> serviceClass) {
        if (inputHook != null || isTerminal()) {
            return;
        }
        try {
            Method onStartInput = findOnStartInput(serviceClass);
            inputHook = hook(onStartInput)
                    .setPriority(PRIORITY_DEFAULT)
                    .setExceptionMode(PROTECTIVE)
                    .intercept(this::interceptOnStartInput);
        } catch (Throwable throwable) {
            failHook("input", throwable);
        }
    }

    private static Method findOnStartInput(Class<?> serviceClass) throws NoSuchMethodException {
        for (Class<?> current = serviceClass;
             current != null && current != Object.class;
             current = current.getSuperclass()) {
            try {
                return current.getDeclaredMethod("onStartInput", EditorInfo.class, boolean.class);
            } catch (NoSuchMethodException ignored) {
            }
        }
        throw new NoSuchMethodException("onStartInput");
    }

    private Object interceptOnStartInput(Chain chain) throws Throwable {
        if (isTerminal()) {
            removeHooks();
            return chain.proceed();
        }

        attemptInstall();
        try {
            return chain.proceed();
        } finally {
            if (isTerminal()) {
                removeHooks();
            } else {
                attemptInstall();
            }
            if (!isTerminal()
                    && isRealInput(chain)
                    && inputAttempts.incrementAndGet() >= MAX_INPUT_ATTEMPTS) {
                abandon("abandoned:input-attempts-exhausted");
            }
        }
    }

    private static boolean isRealInput(Chain chain) {
        try {
            Object arg = chain.getArg(0);
            return arg instanceof EditorInfo
                    && ((EditorInfo) arg).inputType != InputType.TYPE_NULL;
        } catch (Throwable ignored) {
            return false;
        }
    }

    // 自撤失败只保留句柄待后续入口/终态清理重试；未终态时不得连带撤掉其他路径，
    // 否则一次 unhook 失败就会误杀尚可成功的安装机会。已终态时才升级为全量清理。
    private synchronized void removeApplicationHook() {
        if (!unhook("application", applicationHook, () -> applicationHook = null) && isTerminal()) {
            removeHooks();
        }
    }

    private synchronized void removeServiceHook() {
        if (!unhook("service", serviceHook, () -> serviceHook = null) && isTerminal()) {
            removeHooks();
        }
    }

    private synchronized void removeHooks() {
        unhook("application", applicationHook, () -> applicationHook = null);
        unhook("service", serviceHook, () -> serviceHook = null);
        unhook("input", inputHook, () -> inputHook = null);
    }

    private boolean unhook(String hookName, HookHandle handle, Runnable clearHandle) {
        if (handle == null) {
            return true;
        }
        try {
            handle.unhook();
            clearHandle.run();
            return true;
        } catch (Throwable throwable) {
            recordUnhookFailure(hookName, throwable);
            return false;
        }
    }

    private synchronized void failHook(String hookName, Throwable throwable) {
        if (!isTerminal()) {
            abandoned = true;
        }
        logDiagnostic("abandoned:" + hookName + "-hook:" + throwableType(throwable));
        removeHooks();
    }

    private synchronized void recordThrowable(String stage, Throwable throwable) {
        if (!isTerminal()) {
            abandoned = true;
        }
        logDiagnostic("abandoned:" + stage + ":" + throwableType(throwable));
        removeHooks();
    }

    private synchronized void recordUnhookFailure(String hookName, Throwable throwable) {
        // 仅记录并保留句柄：unhook 失败不改变终态，未终态路径继续尝试安装，
        // 存活 Hook 的后续入口或终态清理会再重试撤除。
        logDiagnostic("unhook-failed:" + hookName + ":" + throwableType(throwable));
    }

    private synchronized void abandon(String detail) {
        if (!isTerminal()) {
            abandoned = true;
            logDiagnostic(detail);
        }
        removeHooks();
    }

    private static String throwableType(Throwable throwable) {
        if (throwable == null) {
            return "Unknown";
        }
        String name = throwable.getClass().getName();
        Throwable cause = throwable.getCause();
        if (cause != null && cause != throwable) {
            name += ">" + cause.getClass().getName();
        }
        return name;
    }

    private synchronized void logDiagnostic(String detail) {
        if (detail.equals(currentDetail)) {
            return;
        }
        currentDetail = detail;
        try {
            log(Log.INFO, "YinlaiPinyin", detail);
        } catch (Throwable ignored) {
        }
    }
}
