/*
 * SPDX-License-Identifier: Apache-2.0
 */
package io.chaldeaprjkt.gamespace.preferences;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.Set;

import io.chaldeaprjkt.gamespace.R;

class QuickStartAppAdapter extends RecyclerView.Adapter<QuickStartAppAdapter.Holder> {

    private final String[] mNames;
    private final String[] mPackages;
    private final Drawable[] mIcons;
    private final Set<String> mSelected;

    QuickStartAppAdapter(String[] names, String[] packages, Drawable[] icons,
            Set<String> selected) {
        mNames = names;
        mPackages = packages;
        mIcons = icons;
        mSelected = selected;
    }

    static class Holder extends RecyclerView.ViewHolder {
        final ImageView icon;
        final TextView name;
        final MaterialSwitch toggle;

        Holder(View view) {
            super(view);
            icon = view.findViewById(R.id.app_icon);
            name = view.findViewById(R.id.app_name);
            toggle = view.findViewById(R.id.app_switch);
        }
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.quick_start_app_choice, parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        final String packageName = mPackages[position];
        holder.icon.setImageDrawable(mIcons[position]);
        holder.name.setText(mNames[position]);
        holder.toggle.setChecked(mSelected.contains(packageName));
        holder.itemView.setBackground(cardBackground(holder.itemView.getContext(), position));
        holder.itemView.setAccessibilityDelegate(new View.AccessibilityDelegate() {
            @Override
            public void onInitializeAccessibilityNodeInfo(View host,
                    AccessibilityNodeInfo info) {
                super.onInitializeAccessibilityNodeInfo(host, info);
                info.setCheckable(true);
                info.setChecked(holder.toggle.isChecked());
            }
        });
        holder.itemView.setOnClickListener(v -> {
            final boolean checked = !holder.toggle.isChecked();
            holder.toggle.setChecked(checked);
            if (checked) {
                mSelected.add(packageName);
            } else {
                mSelected.remove(packageName);
            }
        });
    }

    @Override
    public int getItemCount() {
        return mPackages.length;
    }

    private Drawable cardBackground(Context context, int position) {
        final float outer = dp(context, 28);
        final float inner = dp(context, 4);
        final float top = position == 0 ? outer : inner;
        final float bottom = position == getItemCount() - 1 ? outer : inner;

        final GradientDrawable card = new GradientDrawable();
        card.setColor(context.getColor(R.color.quick_start_card));
        card.setCornerRadii(new float[] {
                top, top, top, top, bottom, bottom, bottom, bottom});

        final TypedValue highlight = new TypedValue();
        context.getTheme().resolveAttribute(android.R.attr.colorControlHighlight, highlight, true);
        return new RippleDrawable(ColorStateList.valueOf(highlight.data), card, null);
    }

    private static float dp(Context context, int value) {
        return value * context.getResources().getDisplayMetrics().density;
    }
}
