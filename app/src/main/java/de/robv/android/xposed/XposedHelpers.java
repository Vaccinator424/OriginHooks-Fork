package de.robv.android.xposed;

import com.ultragamemode.plus.hooks.UgmpRuntime;

import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Member;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/** Minimal classic-Xposed helpers shim used by the merged UGMP hooks. */
public final class XposedHelpers {
    private static final WeakHashMap<Object, HashMap<String, Object>> sAdditionalFields =
            new WeakHashMap<>();

    private XposedHelpers() {
    }

    public static Class<?> findClass(String className, ClassLoader classLoader) {
        if (className == null) {
            throw new NullPointerException("className must not be null");
        }
        if ("android.app.AndroidAppHelper".equals(className)) {
            return UgmpRuntime.class;
        }
        switch (className) {
            case "void": return void.class;
            case "boolean": return boolean.class;
            case "byte": return byte.class;
            case "char": return char.class;
            case "short": return short.class;
            case "int": return int.class;
            case "long": return long.class;
            case "float": return float.class;
            case "double": return double.class;
            default:
                break;
        }
        if (className.endsWith("[]")) {
            Class<?> component = findClass(className.substring(0, className.length() - 2), classLoader);
            return Array.newInstance(component, 0).getClass();
        }
        try {
            return Class.forName(className, false, classLoader);
        } catch (Throwable first) {
            try {
                ClassLoader fallback = classLoader != null
                        ? classLoader
                        : XposedHelpers.class.getClassLoader();
                return Class.forName(className, false, fallback);
            } catch (Throwable second) {
                throw new RuntimeException("Class not found: " + className, second);
            }
        }
    }

    private static Class<?> resolveParamType(Object token, ClassLoader classLoader) {
        if (token instanceof Class<?>) {
            return (Class<?>) token;
        }
        if (token instanceof String) {
            return findClass((String) token, classLoader);
        }
        if (token == null) {
            throw new IllegalArgumentException("parameter type must not be null");
        }
        throw new IllegalArgumentException("Unknown parameter type: " + token);
    }

    public static Object findAndHookMethod(
            String className, ClassLoader classLoader, String methodName,
            Object... parameterTypesAndCallback) {
        return findAndHookMethod(
                findClass(className, classLoader), methodName, parameterTypesAndCallback);
    }

    public static Object findAndHookMethod(
            Class<?> clazz, String methodName, Object... parameterTypesAndCallback) {
        if (parameterTypesAndCallback.length == 0
                || !(parameterTypesAndCallback[parameterTypesAndCallback.length - 1] instanceof XC_MethodHook)) {
            throw new IllegalArgumentException("no callback specified for " + methodName);
        }
        XC_MethodHook callback =
                (XC_MethodHook) parameterTypesAndCallback[parameterTypesAndCallback.length - 1];
        Class<?>[] paramTypes = new Class<?>[parameterTypesAndCallback.length - 1];
        for (int i = 0; i < paramTypes.length; i++) {
            paramTypes[i] = resolveParamType(parameterTypesAndCallback[i], clazz.getClassLoader());
        }
        Method method = findMethodExact(clazz, methodName, paramTypes);
        com.ultragamemode.plus.hooks.UgmpBridge.hook(method, callback);
        return null;
    }

    private static Method findMethodExact(Class<?> clazz, String methodName, Class<?>[] paramTypes) {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(methodName, paramTypes);
                m.setAccessible(true);
                return m;
            } catch (NoSuchMethodException ignored) {
            }
        }
        for (Class<?> iface : clazz.getInterfaces()) {
            try {
                return findMethodExact(iface, methodName, paramTypes);
            } catch (Throwable ignored) {
            }
        }
        StringBuilder sig = new StringBuilder();
        for (Class<?> p : paramTypes) {
            if (sig.length() > 0) sig.append(", ");
            sig.append(p.getName());
        }
        throw new NoSuchMethodError(clazz.getName() + "." + methodName + "(" + sig + ")");
    }

    public static Object getObjectField(Object obj, String fieldName) {
        if (obj == null) {
            throw new NullPointerException("obj must not be null");
        }
        return getFieldValue(obj.getClass(), obj, fieldName);
    }

    public static Object getStaticObjectField(Class<?> clazz, String fieldName) {
        return getFieldValue(clazz, null, fieldName);
    }

    public static int getIntField(Object obj, String fieldName) {
        Object value = getObjectField(obj, fieldName);
        return ((Number) value).intValue();
    }

    public static boolean getBooleanField(Object obj, String fieldName) {
        Object value = getObjectField(obj, fieldName);
        return Boolean.TRUE.equals(value);
    }

    public static void setObjectField(Object obj, String fieldName, Object value) {
        setFieldValue(obj == null ? null : obj.getClass(), obj, fieldName, value);
    }

    public static void setIntField(Object obj, String fieldName, int value) {
        setObjectField(obj, fieldName, value);
    }

    public static void setBooleanField(Object obj, String fieldName, boolean value) {
        setObjectField(obj, fieldName, value);
    }

    public static Object getFieldValue(Class<?> clazz, Object obj, String fieldName) {
        Field field = findField(clazz, fieldName);
        try {
            return field.get(Modifier.isStatic(field.getModifiers()) ? null : obj);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to get field " + clazz.getName() + "." + fieldName, t);
        }
    }

    public static void setFieldValue(Class<?> clazz, Object obj, String fieldName, Object value) {
        Field field = findField(clazz, fieldName);
        try {
            field.set(Modifier.isStatic(field.getModifiers()) ? null : obj, value);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to set field " + clazz.getName() + "." + fieldName, t);
        }
    }

    private static Field findField(Class<?> clazz, String fieldName) {
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        for (Class<?> iface : clazz.getInterfaces()) {
            try {
                Field f = iface.getDeclaredField(fieldName);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            }
        }
        throw new NoSuchFieldError(clazz.getName() + "." + fieldName);
    }

    public static Object callMethod(Object obj, String methodName, Object... args) {
        if (obj == null) {
            throw new NullPointerException("obj must not be null");
        }
        Method method = findMethodBest(obj.getClass(), methodName, args, false);
        return invokeMethod(method, obj, args);
    }

    public static Object callStaticMethod(Class<?> clazz, String methodName, Object... args) {
        Method method = findMethodBest(clazz, methodName, args, true);
        return invokeMethod(method, null, args);
    }

    public static Object callStaticMethod(
            Class<?> clazz, String methodName, Class<?>[] parameterTypes, Object[] args) {
        Method method = findMethodExact(clazz, methodName, parameterTypes);
        return invokeMethod(method, null, args);
    }

    private static Method findMethodBest(Class<?> clazz, String methodName, Object[] args, boolean staticOnly) {
        if (args == null) {
            args = new Object[0];
        }
        Method best = null;
        int bestScore = -1;
        for (Class<?> c = clazz; c != null; c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) {
                if (!m.getName().equals(methodName)) continue;
                if (staticOnly && !Modifier.isStatic(m.getModifiers())) continue;
                Class<?>[] pts = m.getParameterTypes();
                if (pts.length != args.length) continue;
                int score = scoreParameters(pts, args);
                if (score > bestScore) {
                    bestScore = score;
                    best = m;
                }
            }
            if (best != null && bestScore >= 3) break;
        }
        if (best == null && !staticOnly) {
            for (Method m : clazz.getMethods()) {
                if (!m.getName().equals(methodName)) continue;
                Class<?>[] pts = m.getParameterTypes();
                if (pts.length != args.length) continue;
                int score = scoreParameters(pts, args);
                if (score > bestScore) {
                    bestScore = score;
                    best = m;
                }
            }
        }
        if (best == null) {
            StringBuilder sb = new StringBuilder();
            for (Object a : args) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(a == null ? "null" : a.getClass().getName());
            }
            throw new NoSuchMethodError(clazz.getName() + "." + methodName + "(" + sb + ")");
        }
        best.setAccessible(true);
        return best;
    }

    private static int scoreParameters(Class<?>[] params, Object[] args) {
        int total = 0;
        for (int i = 0; i < params.length; i++) {
            int s = scoreType(params[i], args[i]);
            if (s < 0) return -1;
            total += s;
        }
        return total;
    }

    private static int scoreType(Class<?> param, Object arg) {
        if (arg == null) {
            return param.isPrimitive() ? -1 : 1;
        }
        Class<?> actual = arg.getClass();
        if (param == actual) return 4;
        Class<?> boxed = box(param);
        if (boxed == actual) return 3;
        if (boxed.isAssignableFrom(actual)) return 2;
        Class<?> unboxedActual = unbox(actual);
        if (unboxedActual != actual) {
            if (param == unboxedActual) return 3;
            if (param.isAssignableFrom(unboxedActual)) return 2;
        }
        if (isNumeric(param) && isNumeric(actual)) {
            if (param == long.class || param == Long.class) {
                return (actual == int.class || actual == Integer.class
                        || actual == short.class || actual == Short.class
                        || actual == byte.class || actual == Byte.class
                        || actual == long.class || actual == Long.class) ? 1 : -1;
            }
            if (param == double.class || param == Double.class
                    || param == float.class || param == Float.class) {
                return 1;
            }
        }
        return -1;
    }

    private static boolean isNumeric(Class<?> c) {
        Class<?> u = unbox(c);
        return u == int.class || u == long.class || u == short.class || u == byte.class
                || u == float.class || u == double.class || u == char.class;
    }

    private static Class<?> box(Class<?> c) {
        if (c == int.class) return Integer.class;
        if (c == long.class) return Long.class;
        if (c == boolean.class) return Boolean.class;
        if (c == byte.class) return Byte.class;
        if (c == short.class) return Short.class;
        if (c == char.class) return Character.class;
        if (c == float.class) return Float.class;
        if (c == double.class) return Double.class;
        return c;
    }

    private static Class<?> unbox(Class<?> c) {
        if (c == Integer.class) return int.class;
        if (c == Long.class) return long.class;
        if (c == Boolean.class) return boolean.class;
        if (c == Byte.class) return byte.class;
        if (c == Short.class) return short.class;
        if (c == Character.class) return char.class;
        if (c == Float.class) return float.class;
        if (c == Double.class) return double.class;
        return c;
    }

    private static Object invokeMethod(Method method, Object receiver, Object[] args) {
        try {
            return method.invoke(receiver, args == null ? new Object[0] : args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getTargetException();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new RuntimeException(cause);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to invoke " + method, t);
        }
    }

    public static Object newInstance(Class<?> clazz, Object... args) {
        if (args == null) args = new Object[0];
        Constructor<?> best = null;
        int bestScore = -1;
        for (Constructor<?> c : clazz.getDeclaredConstructors()) {
            Class<?>[] pts = c.getParameterTypes();
            if (pts.length != args.length) continue;
            int score = scoreParameters(pts, args);
            if (score > bestScore) {
                bestScore = score;
                best = c;
            }
        }
        if (best == null) {
            StringBuilder sb = new StringBuilder();
            for (Object a : args) {
                if (sb.length() > 0) sb.append(", ");
                sb.append(a == null ? "null" : a.getClass().getName());
            }
            throw new RuntimeException("No constructor " + clazz.getName() + "(" + sb + ")");
        }
        try {
            best.setAccessible(true);
            return best.newInstance(args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getTargetException();
            if (cause instanceof RuntimeException) throw (RuntimeException) cause;
            if (cause instanceof Error) throw (Error) cause;
            throw new RuntimeException(cause);
        } catch (Throwable t) {
            throw new RuntimeException("Failed to instantiate " + clazz.getName(), t);
        }
    }

    public static Object getAdditionalInstanceField(Object obj, String key) {
        if (obj == null) throw new NullPointerException("obj must not be null");
        if (key == null) throw new NullPointerException("key must not be null");
        synchronized (sAdditionalFields) {
            Map<String, Object> map = sAdditionalFields.get(obj);
            return map == null ? null : map.get(key);
        }
    }

    public static Object setAdditionalInstanceField(Object obj, String key, Object value) {
        if (obj == null) throw new NullPointerException("obj must not be null");
        if (key == null) throw new NullPointerException("key must not be null");
        synchronized (sAdditionalFields) {
            HashMap<String, Object> map = sAdditionalFields.get(obj);
            if (map == null) {
                map = new HashMap<>();
                sAdditionalFields.put(obj, map);
            }
            return map.put(key, value);
        }
    }

    public static Object removeAdditionalInstanceField(Object obj, String key) {
        if (obj == null) throw new NullPointerException("obj must not be null");
        if (key == null) throw new NullPointerException("key must not be null");
        synchronized (sAdditionalFields) {
            Map<String, Object> map = sAdditionalFields.get(obj);
            if (map == null) return null;
            Object old = map.remove(key);
            if (map.isEmpty()) sAdditionalFields.remove(obj);
            return old;
        }
    }
}
