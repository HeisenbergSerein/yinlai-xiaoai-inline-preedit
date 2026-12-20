# libxposed 从入口元数据按完整类名加载；必须保持 hook.YinlaiModule 的类名不变。
# 只显式保留无参构造与框架生命周期入口，私有编排方法仍可优化、混淆和内联。
-keep,allowoptimization class io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.hook.YinlaiModule {
    public <init>();
    public void onModuleLoaded(io.github.libxposed.api.XposedModuleInterface$ModuleLoadedParam);
    public void onPackageReady(io.github.libxposed.api.XposedModuleInterface$PackageReadyParam);
}

# Manifest Application 和 Activity 由 Android 实例化；保留类名、无参构造及直接框架入口。
-keep,allowoptimization class io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.ui.MainActivity {
    public <init>();
    void onCreate(android.os.Bundle);
}

-keep,allowoptimization class io.github.heisenbergserein.yinlaixiaoaiinlinepreedit.YinlaiApplication {
    public <init>();
    public void onCreate();
    public void onTrimMemory(int);
    public void onLowMemory();
}

# 保留框架可能读取的运行时注解元数据，不保留整个 Hook 包。
-keepattributes RuntimeVisibleAnnotations,AnnotationDefault

# 仅抑制 Unsafe 兼容兜底所涉及的非公开平台类型警告。
-dontwarn sun.misc.Unsafe
