package androidx.test.runner.lifecycle;
public class ApplicationLifecycleMonitorRegistry { static ApplicationLifecycleMonitor m; public static void registerInstance(ApplicationLifecycleMonitor x){m=x;} public static ApplicationLifecycleMonitor getInstance(){return m;} }
