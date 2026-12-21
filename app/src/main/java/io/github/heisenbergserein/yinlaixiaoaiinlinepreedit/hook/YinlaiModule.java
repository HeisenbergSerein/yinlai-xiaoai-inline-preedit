// 仅在宿主主进程冷路径被动安装；生效或放弃后立即撤除全部 Hook，零常驻。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import android.app.Application;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.util.Log;
import android.view.inputmethod.EditorInfo;

import java.lang.reflect.Method;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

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

    private ClassLoader hostClassLoader;
    private volatile HookHandle applicationHook;
    private volatile HookHandle serviceHook;
    private volatile HookHandle inputHook;
    private volatile boolean installed;
    private volatile boolean abandoned;
    private volatile String processName;
    private int inputAttempts;
    private String currentDetail = "not-attempted";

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
            if (!isTerminal()) {
                installApplicationHook();
                installServiceHook();
            }
        } catch (Throwable throwable) {
            recordThrowable(throwable);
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
            recordThrowable(throwable);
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
        }
        logDiagnostic(result.code.name().toLowerCase(Locale.ROOT) + ":" + result.detail);
    }

    private synchronized void installApplicationHook() {
        if (applicationHook != null || applicationHandled.get()) {
            return;
        }
        try {
            applicationHook = hook(Application.class.getDeclaredMethod("onCreate"))
                    .setPriority(PRIORITY_DEFAULT)
                    .setExceptionMode(PROTECTIVE)
                    .intercept(chain -> {
                        try {
                            return chain.proceed();
                        } finally {
                            if (applicationHandled.compareAndSet(false, true)) {
                                attemptInstall();
                            }
                        }
                    });
        } catch (Throwable throwable) {
            recordThrowable(throwable);
        }
    }

    private synchronized void installServiceHook() {
        if (serviceHook != null || serviceHandled.get()) {
            return;
        }
        try {
            serviceHook = hook(InputMethodService.class.getDeclaredMethod("onCreate"))
                    .setPriority(PRIORITY_DEFAULT)
                    .setExceptionMode(PROTECTIVE)
                    .intercept(chain -> {
                        try {
                            return chain.proceed();
                        } finally {
                            if (serviceHandled.compareAndSet(false, true)) {
                                attemptInstall();
                                if (!isTerminal()) {
                                    installInputHook(chain.getThisObject().getClass());
                                }
                            }
                        }
                    });
        } catch (Throwable throwable) {
            recordThrowable(throwable);
        }
    }

    // 挂宿主子类实际重写的 onStartInput，避免基类 Hook 被子类绕过。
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
            recordThrowable(throwable);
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
        // 输入开始前后双检：宿主可能在本次会话内才初始化白名单类。
        attemptInstall();
        try {
            return chain.proceed();
        } finally {
            if (!isTerminal()) {
                attemptInstall();
            }
            if (!isTerminal() && isRealInput(chain) && ++inputAttempts >= MAX_INPUT_ATTEMPTS) {
                abandoned = true;
                logDiagnostic("abandoned:input-attempts-exhausted");
                removeHooks();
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

    private synchronized void removeHooks() {
        applicationHook = unhook(applicationHook);
        serviceHook = unhook(serviceHook);
        inputHook = unhook(inputHook);
    }

    private static HookHandle unhook(HookHandle handle) {
        if (handle == null) {
            return null;
        }
        try {
            handle.unhook();
        } catch (Throwable ignored) {
        }
        return null;
    }

    private synchronized void recordThrowable(Throwable throwable) {
        String reason = throwable == null ? "Unknown" : throwable.getClass().getName();
        logDiagnostic("reason=" + reason);
    }

    private void logDiagnostic(String detail) {
        try {
            log(Log.INFO, "YinlaiPinyin", currentDetail = detail);
        } catch (Throwable ignored) {
        }
    }
}
