/*
 * Copyright (C) 2023-2024 the risingOS Android Project           
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.chaldeaprjkt.gamespace.preferences;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.graphics.Rect;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.view.ContextThemeWrapper;
import android.view.View;
import android.view.Window;
import android.view.ViewGroup;
import android.widget.FrameLayout;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.preference.PreferenceDialogFragmentCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;

import io.chaldeaprjkt.gamespace.R;

public class QuickStartAppPreferenceDialogFragment extends PreferenceDialogFragmentCompat {

    private Set<String> selectedPackages = new HashSet<>();

    public static QuickStartAppPreferenceDialogFragment newInstance(String key) {
        final QuickStartAppPreferenceDialogFragment fragment = new QuickStartAppPreferenceDialogFragment();
        final Bundle b = new Bundle(1);
        b.putString(ARG_KEY, key);
        fragment.setArguments(b);
        return fragment;
    }

    @Override
    protected void onPrepareDialogBuilder(@NonNull AlertDialog.Builder builder) {
        super.onPrepareDialogBuilder(builder);
        QuickStartAppPreference preference = (QuickStartAppPreference) getPreference();
        Context context = getContext();
        if (preference == null || context == null) {
            return;
        }
        String savedApps = Settings.System.getString(context.getContentResolver(), "quick_start_apps");
        if (savedApps != null && !savedApps.isEmpty()) {
            String[] savedAppsArray = savedApps.split(",");
            for (String app : savedAppsArray) {
                selectedPackages.add(app);
            }
        }
        final Context themed = new ContextThemeWrapper(context,
                com.google.android.material.R.style.Theme_Material3_DynamicColors_DayNight);
        final RecyclerView list = new RecyclerView(themed);
        list.setLayoutManager(new LinearLayoutManager(themed));
        list.setAdapter(new QuickStartAppAdapter(preference.getAppNames(),
                preference.getAppPackageNames(), preference.getAppIcons(), selectedPackages));
        list.addItemDecoration(new RecyclerView.ItemDecoration() {
            @Override
            public void getItemOffsets(@NonNull Rect outRect, @NonNull View view,
                    @NonNull RecyclerView parent, @NonNull RecyclerView.State state) {
                if (parent.getChildAdapterPosition(view) > 0) {
                    outRect.top = dp(2);
                }
            }
        });
        list.setClipToPadding(false);
        list.setPadding(dp(16), dp(8), dp(16), dp(8));

        final int maxHeight = (int) (context.getResources().getDisplayMetrics().heightPixels * 0.6f);
        final FrameLayout container = new FrameLayout(themed);
        container.addView(list, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, maxHeight));

        builder.setTitle(R.string.quick_start_apps_title)
                .setView(container)
                .setPositiveButton(android.R.string.ok, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface dialog, int which) {
                        saveSelectedApps(context);
                    }
                })
                .setNegativeButton(android.R.string.cancel, null);
    }

    @Override
    public void onDialogClosed(boolean positiveResult) {}

    @Override
    public void onStart() {
        super.onStart();
        final Dialog dialog = getDialog();
        if (dialog == null) return;

        final Window window = dialog.getWindow();
        if (window != null) {
            WindowCompat.setDecorFitsSystemWindows(window, false);
            final View decor = window.getDecorView();
            ViewCompat.setOnApplyWindowInsetsListener(decor, (v, insets) -> {
                Insets bars = insets.getInsets(
                        WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
                // Keep the content inside the 16dp inset of the dialog background
                v.setPadding(bars.left + dp(16), bars.top + dp(16),
                        bars.right + dp(16), bars.bottom + dp(16));
                return insets;
            });

            final GradientDrawable background = new GradientDrawable();
            background.setColor(window.getContext().getColor(R.color.quick_start_dialog_bg));
            background.setCornerRadius(dp(28));
            window.setBackgroundDrawable(new InsetDrawable(background, dp(16)));
            ViewCompat.requestApplyInsets(decor);
        }
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void saveSelectedApps(Context context) {
        String[] selectedArray = selectedPackages.toArray(new String[0]);
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < selectedArray.length; i++) {
            sb.append(selectedArray[i]);

            if (i < selectedArray.length - 1) {
                sb.append(",");
            }
        }
        Settings.System.putString(context.getContentResolver(), "quick_start_apps", sb.toString());
        QuickStartAppPreference preference = (QuickStartAppPreference) getPreference();
        if (preference != null) {
            preference.saveValue(sb.toString());
        }
    }
}
