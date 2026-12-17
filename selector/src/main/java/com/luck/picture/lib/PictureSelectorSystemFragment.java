package com.luck.picture.lib;

import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.luck.picture.lib.basic.PictureCommonFragment;
import com.luck.picture.lib.config.SelectMimeType;
import com.luck.picture.lib.config.SelectModeConfig;
import com.luck.picture.lib.entity.LocalMedia;
import com.luck.picture.lib.entity.MediaExtraInfo;
import com.luck.picture.lib.utils.MediaUtils;

import java.util.Collections;
import java.util.List;

public class PictureSelectorSystemFragment extends PictureCommonFragment {
    public static final String TAG = PictureSelectorSystemFragment.class.getSimpleName();
    private static final String PICKER_LAUNCHED = "picker_launched";

    private final ActivityResultLauncher<PickVisualMediaRequest> visualPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), this::handleSingleResult);
    private final ActivityResultLauncher<PickVisualMediaRequest> multipleVisualPicker =
            registerForActivityResult(new ActivityResultContracts.PickMultipleVisualMedia(), this::handleResult);
    private final ActivityResultLauncher<String[]> documentPicker =
            registerForActivityResult(new ActivityResultContracts.OpenDocument(), this::handleSingleResult);
    private final ActivityResultLauncher<String[]> multipleDocumentPicker =
            registerForActivityResult(new ActivityResultContracts.OpenMultipleDocuments(), this::handleResult);
    private boolean launched;

    public static PictureSelectorSystemFragment newInstance() {
        return new PictureSelectorSystemFragment();
    }

    @Override
    public String getFragmentTag() {
        return TAG;
    }

    @Override
    public int getResourceId() {
        return R.layout.ps_empty;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        if (launched || (savedInstanceState != null && savedInstanceState.getBoolean(PICKER_LAUNCHED))) {
            launched = true;
            return;
        }
        launched = true;
        boolean single = selectorConfig.selectionMode == SelectModeConfig.SINGLE;
        int mode = selectorConfig.chooseMode;
        try {
            if (mode == SelectMimeType.ofAudio()) {
                String[] types = {SelectMimeType.SYSTEM_AUDIO};
                if (single) {
                    documentPicker.launch(types);
                } else {
                    multipleDocumentPicker.launch(types);
                }
                return;
            }
            ActivityResultContracts.PickVisualMedia.VisualMediaType mediaType;
            if (mode == SelectMimeType.ofImage()) {
                mediaType = ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE;
            } else if (mode == SelectMimeType.ofVideo()) {
                mediaType = ActivityResultContracts.PickVisualMedia.VideoOnly.INSTANCE;
            } else {
                mediaType = ActivityResultContracts.PickVisualMedia.ImageAndVideo.INSTANCE;
            }
            PickVisualMediaRequest request = new PickVisualMediaRequest.Builder().setMediaType(mediaType).build();
            if (single) {
                visualPicker.launch(request);
            } else {
                multipleVisualPicker.launch(request);
            }
        } catch (ActivityNotFoundException e) {
            onKeyBackFragmentFinish();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(PICKER_LAUNCHED, launched);
    }

    private void handleSingleResult(@Nullable Uri uri) {
        handleResult(uri == null ? Collections.emptyList() : Collections.singletonList(uri));
    }

    @Override
    protected void showTipsDialog(String tips) {
        com.luck.picture.lib.utils.ToastUtils.showToast(getContext(), tips);
    }

    private void handleResult(List<Uri> uris) {
        if (uris.isEmpty()) {
            onKeyBackFragmentFinish();
            return;
        }
        for (Uri uri : new java.util.LinkedHashSet<>(uris)) {
            LocalMedia media = readPickedMedia(uri);
            if (media == null || !canSelect(media, false)) {
                selectorConfig.getSelectedResult().clear();
                onKeyBackFragmentFinish();
                return;
            }
            selectorConfig.addSelectResult(media);
        }
        dispatchTransformResult();
    }

    @Nullable
    private LocalMedia readPickedMedia(Uri uri) {
        LocalMedia media = LocalMedia.create();
        media.setPath(uri.toString());
        media.setChooseModel(selectorConfig.chooseMode);
        String[] projection = {OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
        try {
            ContentResolver resolver = requireContext().getContentResolver();
            String mimeType = resolver.getType(uri);
            try (Cursor cursor = resolver.query(uri, projection, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int nameColumn = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    int sizeColumn = cursor.getColumnIndex(OpenableColumns.SIZE);
                    if (nameColumn >= 0) {
                        media.setFileName(cursor.getString(nameColumn));
                    }
                    if (sizeColumn >= 0 && !cursor.isNull(sizeColumn)) {
                        media.setSize(cursor.getLong(sizeColumn));
                    }
                }
            }
            if (mimeType == null) {
                mimeType = MediaUtils.getMimeTypeFromMediaUrl(media.getFileName() == null ? uri.toString() : media.getFileName());
            }
            media.setMimeType(mimeType);
            MediaExtraInfo info;
            if (mimeType.startsWith("video/")) {
                info = MediaUtils.getVideoSize(requireContext(), media.getPath());
            } else if (mimeType.startsWith("audio/")) {
                info = MediaUtils.getAudioSize(requireContext(), media.getPath());
            } else {
                info = MediaUtils.getImageSize(requireContext(), media.getPath());
            }
            media.setWidth(info.getWidth());
            media.setHeight(info.getHeight());
            media.setDuration(info.getDuration());
            return media;
        } catch (SecurityException e) {
            return null;
        }
    }
}
