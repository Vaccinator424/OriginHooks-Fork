package de.robv.android.xposed;

import java.lang.reflect.Member;
import java.util.HashMap;

/**
 * Minimal classic-Xposed API compatibility shim used by the merged
 * Ultra Game Mode Plus hooks. Backed by libxposed through UgmpBridge.
 */
public class XC_MethodHook {
    protected void beforeHookedMethod(MethodHookParam param) throws Throwable {
    }

    protected void afterHookedMethod(MethodHookParam param) throws Throwable {
    }

    public final void callBefore(MethodHookParam param) throws Throwable {
        beforeHookedMethod(param);
    }

    public final void callAfter(MethodHookParam param) throws Throwable {
        afterHookedMethod(param);
    }

    public static class MethodHookParam {
        public Object thisObject;
        public Object[] args = new Object[0];
        public Member method;

        private Object result;
        private Throwable throwable;
        private boolean resultSet;
        private HashMap<String, Object> extras;

        public Object getResult() {
            return result;
        }

        public void setResult(Object result) {
            this.result = result;
            this.throwable = null;
            this.resultSet = true;
        }

        public Throwable getThrowable() {
            return throwable;
        }

        public boolean hasThrowable() {
            return throwable != null;
        }

        public void setThrowable(Throwable throwable) {
            this.throwable = throwable;
            this.resultSet = false;
        }

        public Object getResultOrThrowable() throws Throwable {
            if (throwable != null) {
                throw throwable;
            }
            return result;
        }

        public Object getObjectExtra(String key) {
            if (extras == null) {
                return null;
            }
            return extras.get(key);
        }

        public void setObjectExtra(String key, Object value) {
            if (extras == null) {
                extras = new HashMap<>();
            }
            extras.put(key, value);
        }

        public boolean didSetResult() {
            return resultSet;
        }

        public void clearResultSet() {
            resultSet = false;
        }

        public void prepareAfterOriginal(Object result, Throwable throwable) {
            this.result = result;
            this.throwable = throwable;
            this.resultSet = false;
        }

        public void setOriginalResult(Object result, Throwable throwable) {
            this.result = result;
            this.throwable = throwable;
        }
    }
}
