package com.luck.picture.lib.config;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;

import java.util.LinkedList;

/**
 * @author：luck
 * @date：2023/3/31 4:15 下午
 * @describe：SelectorProviders
 */
public class SelectorProviders {

    private final LinkedList<SelectorConfig> selectionConfigsQueue = new LinkedList<>();

    public synchronized void addSelectorConfigQueue(SelectorConfig config) {
        selectionConfigsQueue.add(config);
    }

    public synchronized SelectorConfig getSelectorConfig() {
        return selectionConfigsQueue.size() > 0 ? selectionConfigsQueue.getLast() : new SelectorConfig();
    }

    public static final String EXTRA_REQUEST_ID = "com.luck.picture.lib.REQUEST_ID";

    public synchronized SelectorConfig findRequest(String requestId) {
        for (SelectorConfig config : selectionConfigsQueue) {
            if (config.requestId.equals(requestId)) return config;
        }
        return null;
    }

    public SelectorConfig forIntent(Intent intent) {
        return intent == null ? null : findRequest(intent.getStringExtra(EXTRA_REQUEST_ID));
    }

    public SelectorConfig forContext(Context context) {
        while (context instanceof ContextWrapper) {
            Object config = context.getSystemService(EXTRA_REQUEST_ID);
            if (config instanceof SelectorConfig) return (SelectorConfig) config;
            if (context instanceof Activity) {
                SelectorConfig activityConfig = forIntent(((Activity) context).getIntent());
                if (activityConfig != null) return activityConfig;
            }
            context = ((ContextWrapper) context).getBaseContext();
        }
        return getSelectorConfig();
    }

    public synchronized void destroy() {
        if (!selectionConfigsQueue.isEmpty()) {
            destroy(selectionConfigsQueue.getLast());
        }
    }

    public synchronized void destroy(SelectorConfig config) {
        if (selectionConfigsQueue.remove(config)) {
            config.destroy();
        }
    }

    public synchronized void reset() {
        for (int i = 0; i < selectionConfigsQueue.size(); i++) {
            SelectorConfig selectorConfig = selectionConfigsQueue.get(i);
            if (selectorConfig != null) {
                selectorConfig.destroy();
            }
        }
        selectionConfigsQueue.clear();
    }

    private static volatile SelectorProviders selectorProviders;

    public static SelectorProviders getInstance() {
        if (selectorProviders == null) {
            synchronized (SelectorProviders.class) {
                if (selectorProviders == null) {
                    selectorProviders = new SelectorProviders();
                }
            }
        }
        return selectorProviders;
    }
}
