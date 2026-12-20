package com.example.quizbyte.data.repository;

import androidx.lifecycle.LiveData;

public class SnapshotLiveData<T> extends LiveData<T> {

    public interface ListenerFactory<T> {
        CloudListenerHandle start(ValueConsumer<T> consumer);
    }

    public interface ValueConsumer<T> {
        void onValue(T value);
    }

    private final ListenerFactory<T> listenerFactory;
    private CloudListenerHandle activeHandle;

    public SnapshotLiveData(ListenerFactory<T> listenerFactory) {
        this.listenerFactory = listenerFactory;
    }

    @Override
    protected void onActive() {
        super.onActive();
        if (activeHandle == null && listenerFactory != null) {
            activeHandle = listenerFactory.start(this::setValue);
        }
    }

    @Override
    protected void onInactive() {
        super.onInactive();
        if (activeHandle != null) {
            activeHandle.remove();
            activeHandle = null;
        }
    }
}
