package com.ratskey.keyboard;

import android.os.Handler;
import android.os.Looper;
import java.lang.ref.WeakReference;

/* JADX INFO: loaded from: classes.dex */
public class StaticInnerHandlerWrapper<T> extends Handler {
    private final WeakReference<T> mOuterInstanceRef;

    public StaticInnerHandlerWrapper(T outerInstance) {
        if (outerInstance == null) {
            throw new NullPointerException("outerInstance is null");
        }
        this.mOuterInstanceRef = new WeakReference<>(outerInstance);
    }

    public StaticInnerHandlerWrapper(T outerInstance, Looper looper) {
        super(looper);
        if (outerInstance == null) {
            throw new NullPointerException("outerInstance is null");
        }
        this.mOuterInstanceRef = new WeakReference<>(outerInstance);
    }

    public T getOuterInstance() {
        return this.mOuterInstanceRef.get();
    }
}
