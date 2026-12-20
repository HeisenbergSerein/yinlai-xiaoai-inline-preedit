// 仅在宿主主进程执行冷路径安装；一次性 Hook 安装后立即撤除。
package io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook;

import android.app.Application;
import android.inputmethodservice.InputMethodService;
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
    private static final int MAX_FULL_INSTALL_ATTEMPTS = 3;

    private final AtomicBoolean packageHandled = new AtomicBoolean();
    private final AtomicBoolean applicationHandled = new AtomicBoolean();
    private final AtomicBoolean inputHandled = new AtomicBoolean();

    private ClassLoader hostClassLoader;
    private volatile HookHandle applicationHook;
    private volatile HookHandle inputMethodHook;
    private volatile boolean installed;

    private volatile String processName;
    // known-only 阶段不计入全量安装预算。
    private int fullInstallAttempts;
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
            attemptInstall(false);
            if (!installed) {
                installApplicationHook();
            }
        } catch (Throwable throwable) {
            recordThrowable(throwable);
        }
    }

    private synchronized void attemptInstall(boolean allowFullScan) {
        if (installed || hostClassLoader == null) {
            return;
        }
        if (allowFullScan) {
            if (fullInstallAttempts >= MAX_FULL_INSTALL_ATTEMPTS) {
                return;
            }
            fullInstallAttempts++;
        }

        try {
            WhitelistUnlock.Result result = allowFullScan
                    ? WhitelistUnlock.install(hostClassLoader)
                    : WhitelistUnlock.installKnownOnly(hostClassLoader);

            if (result.isSuccess()) {
                installed = true;
                currentDetail = result.detail;
                logDiagnostic("installed:" + result.detail);
                return;
            }

            currentDetail = result.code.name().toLowerCase(Locale.ROOT)
                    + ":" + result.detail;
            logDiagnostic(currentDetail);
        } catch (Throwable throwable) {
            recordThrowable(throwable);
        }
    }

    private synchronized void installApplicationHook() {
        if (applicationHook != null || applicationHandled.get()) {
            return;
        }
        try {
            Method onCreate = Application.class.getDeclaredMethod("onCreate");
            applicationHook = hook(onCreate)
                    .setPriority(PRIORITY_DEFAULT)
                    .setExceptionMode(PROTECTIVE)
                    .intercept(this::interceptApplicationOnCreate);
        } catch (Throwable throwable) {
            recordThrowable(throwable);
        }
    }

    private Object interceptApplicationOnCreate(Chain chain) throws Throwable {
        if (!applicationHandled.compareAndSet(false, true)) {
            return chain.proceed();
        }

        try {
            return chain.proceed();
        } finally {
            try {
                if (!installed) {
                    attemptInstall(true);
                }
                if (!installed) {
                    installInputMethodHook();
                }
            } catch (Throwable throwable) {
                recordThrowable(throwable);
            } finally {
                HookHandle handle = applicationHook;
                if (unhookQuietly(handle)) {
                    applicationHook = null;
                }
            }
        }
    }

    private synchronized void installInputMethodHook() {
        if (inputMethodHook != null || inputHandled.get() || installed) {
            return;
        }
        try {
            Method onStartInput = InputMethodService.class.getDeclaredMethod(
                    "onStartInput",
                    EditorInfo.class,
                    boolean.class
            );
            inputMethodHook = hook(onStartInput)
                    .setPriority(PRIORITY_DEFAULT)
                    .setExceptionMode(PROTECTIVE)
                    .intercept(this::interceptOnStartInput);
        } catch (Throwable throwable) {
            recordThrowable(throwable);
        }
    }

    private Object interceptOnStartInput(Chain chain) throws Throwable {
        if (!inputHandled.compareAndSet(false, true)) {
            return chain.proceed();
        }

        try {
            return chain.proceed();
        } finally {
            try {
                attemptInstall(false);
            } catch (Throwable throwable) {
                recordThrowable(throwable);
            } finally {
                HookHandle handle = inputMethodHook;
                if (unhookQuietly(handle)) {
                    inputMethodHook = null;
                }
            }
        }
    }

    private synchronized void recordThrowable(Throwable throwable) {
        String reason;
        try {
            reason = throwable == null ? "Unknown" : throwable.getClass().getName();
        } catch (Throwable ignored) {
            reason = "Unknown";
        }
        currentDetail = "reason=" + reason;
        logDiagnostic(currentDetail);
    }

    private void logDiagnostic(String detail) {
        try {
            log(Log.INFO, "YinlaiPinyin", currentDetail = detail);
        } catch (Throwable ignored) {
        }
    }

    private static boolean unhookQuietly(HookHandle handle) {
        if (handle == null) {
            return false;
        }
        try {
            handle.unhook();
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
