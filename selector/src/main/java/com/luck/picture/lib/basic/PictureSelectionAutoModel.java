package com.luck.picture.lib.basic;

import com.luck.picture.lib.engine.ImageEngine;
import com.luck.picture.lib.entity.LocalMedia;
import com.luck.picture.lib.interfaces.OnCallbackListener;
import com.luck.picture.lib.interfaces.OnResultCallbackListener;
import com.luck.picture.lib.utils.SdkVersionUtils;

/** Configures and launches the gallery selected for the current Android version. */
public final class PictureSelectionAutoModel {
    private final PictureSelectionModel gallery;
    private final PictureSelectionSystemModel systemGallery;

    PictureSelectionAutoModel(PictureSelector selector, int chooseMode) {
        if (SdkVersionUtils.isTIRAMISU()) {
            systemGallery = selector.openSystemGallery(chooseMode);
            gallery = null;
        } else {
            gallery = selector.openGallery(chooseMode);
            systemGallery = null;
        }
    }

    /** Supplies the image engine used by the custom gallery on API 32 and lower. */
    public PictureSelectionAutoModel setImageEngine(ImageEngine imageEngine) {
        return configureGallery(model -> model.setImageEngine(imageEngine));
    }

    public PictureSelectionAutoModel setSelectionMode(int selectionMode) {
        return configureGallery(model -> model.setSelectionMode(selectionMode))
                .configureSystemGallery(model -> model.setSelectionMode(selectionMode));
    }

    public PictureSelectionAutoModel setMaxSelectNum(int maxSelectNum) {
        return configureGallery(model -> model.setMaxSelectNum(maxSelectNum))
                .configureSystemGallery(model -> model.setMaxSelectNum(maxSelectNum));
    }

    /** Applies custom gallery options on API 32 and lower. */
    public PictureSelectionAutoModel configureGallery(OnCallbackListener<PictureSelectionModel> configure) {
        if (gallery != null) {
            configure.onCall(gallery);
        }
        return this;
    }

    /** Applies system picker options on API 33 and higher. */
    public PictureSelectionAutoModel configureSystemGallery(OnCallbackListener<PictureSelectionSystemModel> configure) {
        if (systemGallery != null) {
            configure.onCall(systemGallery);
        }
        return this;
    }

    public void forResult(OnResultCallbackListener<LocalMedia> callback) {
        if (systemGallery != null) {
            systemGallery.forSystemResult(callback);
        } else {
            gallery.forResult(callback);
        }
    }
}
