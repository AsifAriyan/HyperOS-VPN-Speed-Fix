package de.robv.android.xposed;
import java.lang.reflect.Member;
public class XposedBridge {
    public static void log(String text) {}
    public static Object invokeOriginalMethod(Member method, Object thisObject, Object[] args) throws Throwable { return null; }
}
