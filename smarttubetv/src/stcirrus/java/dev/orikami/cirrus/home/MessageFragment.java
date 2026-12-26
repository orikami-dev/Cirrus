package dev.orikami.cirrus.home;

import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.liskovsoft.smartyoutubetv2.common.app.models.errors.CategoryEmptyError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.ErrorFragmentData;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.PasswordError;
import com.liskovsoft.smartyoutubetv2.common.app.models.errors.SignInError;
import com.liskovsoft.smartyoutubetv2.tv.R;

import dev.orikami.cirrus.ui.Ui;

/** Empty page, page that failed, or page that needs an account: one sentence and one button. */
public class MessageFragment extends Fragment {
    private ErrorFragmentData mData;
    private boolean mWelcome;
    private Runnable mRetry;

    static MessageFragment create(ErrorFragmentData data, boolean welcome, Runnable retry) {
        MessageFragment fragment = new MessageFragment();
        fragment.mData = data;
        fragment.mWelcome = welcome;
        fragment.mRetry = retry;
        return fragment;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.cirrus_message, container, false);

        if (mData == null) { // recreated by the system
            return root;
        }

        ImageView icon = root.findViewById(R.id.cirrus_message_icon);
        TextView title = root.findViewById(R.id.cirrus_message_title);
        TextView text = root.findViewById(R.id.cirrus_message_text);
        TextView button = root.findViewById(R.id.cirrus_message_button);
        boolean hasAction = mData.getActionText() != null;

        if (mData instanceof SignInError) {
            icon.setImageResource(R.drawable.cirrus_ic_account);
            title.setText(mWelcome ? R.string.cirrus_welcome_title : R.string.cirrus_sign_in_title);
            text.setText(mWelcome ? getString(R.string.cirrus_welcome_text) : null);
        } else if (mData instanceof PasswordError) {
            icon.setImageResource(R.drawable.cirrus_ic_shield);
            title.setText(R.string.cirrus_locked_title);
        } else {
            icon.setImageResource(R.drawable.cirrus_ic_cloud_off);
            title.setText(R.string.cirrus_error_title);
            boolean isEmpty = mData instanceof CategoryEmptyError && getString(R.string.msg_cant_load_content).equals(mData.getMessage());
            text.setText(isEmpty ? R.string.cirrus_empty_text : R.string.cirrus_error_text);
            if (!isEmpty && mData.getMessage() != null) {
                // The technical reason, for a bug report. Only its first line: upstream gives the whole stack.
                TextView detail = root.findViewById(R.id.cirrus_message_detail);
                detail.setText(mData.getMessage().trim().split("\n", 2)[0]);
                detail.setVisibility(View.VISIBLE);
            }
        }

        if (text.getText().length() == 0) {
            text.setVisibility(View.GONE);
        }

        int accent = Ui.accent(root.getContext());
        icon.setImageTintList(ColorStateList.valueOf(accent));
        button.setText(hasAction ? mData.getActionText() : getString(R.string.cirrus_retry));
        button.setBackground(buttonBackground(accent));
        button.setTextColor(new ColorStateList(
                new int[][]{{android.R.attr.state_focused}, {}}, new int[]{Ui.onAccent(root.getContext()), Ui.LABEL}));
        Ui.plainFocus(button);
        button.setOnClickListener(v -> {
            if (hasAction) {
                mData.onAction();
            } else if (mRetry != null) {
                mRetry.run();
            }
        });

        return root;
    }

    private StateListDrawable buttonBackground(int accent) {
        float radius = Ui.dpf(requireContext(), 24);
        GradientDrawable focused = Ui.shape(accent, radius);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused}, focused);
        background.addState(new int[]{}, Ui.shape(Ui.FILL, radius));
        return background;
    }
}
