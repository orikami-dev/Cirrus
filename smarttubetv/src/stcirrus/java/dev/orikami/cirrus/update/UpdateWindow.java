package dev.orikami.cirrus.update;

import android.app.Dialog;
import android.content.Context;
import android.content.DialogInterface;
import android.content.res.ColorStateList;
import android.graphics.drawable.StateListDrawable;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.format.Formatter;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;

import com.liskovsoft.sharedutils.helpers.KeyHelpers;
import com.liskovsoft.smartyoutubetv2.tv.BuildConfig;
import com.liskovsoft.smartyoutubetv2.tv.R;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;

import dev.orikami.cirrus.ui.Ui;

/** « A new version is available »: what is new, then the download and the installer, in the same place. */
public class UpdateWindow extends DialogFragment implements Updates.Listener {
    static final String TAG = "cirrus_update";
    /** The window can come just as the user opens a video: that press isn't for it. */
    private static final long GUARD_MS = 700;
    private static final int PROGRESS_STEPS = 1_000;
    private static final int[] BUTTONS = {R.id.cirrus_update_button_1, R.id.cirrus_update_button_2, R.id.cirrus_update_button_3};
    private Updates mUpdates;
    private View mRoot;
    private Updates.State mShownState;
    private long mShownAtMs;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setStyle(STYLE_NO_FRAME, R.style.Cirrus_Window);
        mUpdates = Updates.instance(requireContext());

        if (mUpdates.getInfo() == null) { // brought back by the system in a new process
            dismiss();
        }
    }

    @NonNull
    @Override
    public Dialog onCreateDialog(@Nullable Bundle savedInstanceState) {
        Dialog dialog = super.onCreateDialog(savedInstanceState);
        mShownAtMs = SystemClock.uptimeMillis();
        dialog.setOnKeyListener((d, keyCode, event) ->
                KeyHelpers.isConfirmKey(keyCode) && SystemClock.uptimeMillis() - mShownAtMs < GUARD_MS);
        return dialog;
    }

    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        mRoot = inflater.inflate(R.layout.cirrus_update, container, false);
        mShownState = null;

        if (mUpdates.getInfo() != null) {
            bindInfo(mUpdates.getInfo());
            onUpdateChanged();
            mUpdates.setListener(this);
        }

        return mRoot;
    }

    @Override
    public void onStart() {
        super.onStart();
        requireDialog().getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT);
    }

    @Override
    public void onDestroyView() {
        mUpdates.setListener(null);
        mRoot = null;
        super.onDestroyView();
    }

    /** BACK */
    @Override
    public void onCancel(@NonNull DialogInterface dialog) {
        super.onCancel(dialog);
        mUpdates.later();
    }

    private void bindInfo(UpdateInfo info) {
        Context context = requireContext();
        Locale locale = getResources().getConfiguration().locale;

        setText(R.id.cirrus_update_title, getString(R.string.cirrus_update_title, info.version));
        String details = BuildConfig.VERSION_NAME + " → " + info.version + "  ·  " + Formatter.formatShortFileSize(context, info.size);
        String date = formatDate(info.date, locale);
        setText(R.id.cirrus_update_details, date != null ? details + "  ·  " + date : details);
        mRoot.findViewById(R.id.cirrus_update_major).setVisibility(info.isMajor ? View.VISIBLE : View.GONE);

        ViewGroup notes = mRoot.findViewById(R.id.cirrus_update_note_list);
        LayoutInflater inflater = LayoutInflater.from(notes.getContext());
        for (String note : info.getNotes(locale.getLanguage())) {
            View line = inflater.inflate(R.layout.cirrus_update_note, notes, false);
            ((TextView) line.findViewById(R.id.cirrus_update_note)).setText(note);
            line.findViewById(R.id.cirrus_update_bullet).setBackground(Ui.shape(Ui.accent(), Ui.dpf(context, 3)));
            notes.addView(line);
        }
        if (notes.getChildCount() == 0) {
            mRoot.findViewById(R.id.cirrus_update_notes).setVisibility(View.GONE);
            mRoot.findViewById(R.id.cirrus_update_notes_title).setVisibility(View.GONE);
        }
    }

    @Nullable
    private static String formatDate(@Nullable String date, Locale locale) {
        try {
            return date != null ? DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
                    .format(new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(date)) : null;
        } catch (ParseException e) {
            return null;
        }
    }

    @Override
    public void onUpdateChanged() {
        Updates.State state = mUpdates.getState();
        if (state == Updates.State.DOWNLOADING) {
            bindProgress();
        }
        if (state == mShownState) {
            return;
        }

        mShownState = state;
        mRoot.findViewById(R.id.cirrus_update_progress).setVisibility(state == Updates.State.DOWNLOADING ? View.VISIBLE : View.GONE);
        switch (state) {
            case OFFER:
                setText(R.id.cirrus_update_status, null);
                setButton(0, R.string.cirrus_update_start, mUpdates::download);
                setButton(1, R.string.cirrus_update_later, this::later);
                setButton(2, R.string.cirrus_update_ignore, this::ignore);
                break;
            case DOWNLOADING:
                setButtons(R.string.cirrus_update_cancel, this::later, 0);
                break;
            case READY:
                setText(R.id.cirrus_update_status, getString(R.string.cirrus_update_ready));
                setButtons(R.string.cirrus_update_install, mUpdates::install, R.string.cirrus_update_later);
                break;
            case FAILED:
                setText(R.id.cirrus_update_status, getString(R.string.cirrus_update_failed));
                setButtons(R.string.cirrus_update_retry, mUpdates::download, R.string.cirrus_update_later);
                break;
            case NO_SPACE:
                setText(R.id.cirrus_update_status, getString(R.string.cirrus_update_no_space));
                setButtons(R.string.cirrus_update_retry, mUpdates::download, R.string.cirrus_update_later);
                break;
            case REFUSED:
                setText(R.id.cirrus_update_status, getString(R.string.cirrus_update_refused));
                setButtons(R.string.cirrus_update_close, this::later, 0);
                break;
        }
        mRoot.findViewById(BUTTONS[0]).requestFocus();
    }

    private void bindProgress() {
        long size = mUpdates.getInfo().size;
        long done = mUpdates.getDone();
        ProgressBar bar = mRoot.findViewById(R.id.cirrus_update_progress);
        bar.setMax(PROGRESS_STEPS);
        bar.setProgress((int) (PROGRESS_STEPS * done / size));
        setText(R.id.cirrus_update_status, done >= size ? getString(R.string.cirrus_update_verifying)
                : getString(R.string.cirrus_update_progress, Formatter.formatShortFileSize(requireContext(), done),
                        Formatter.formatShortFileSize(requireContext(), size)));
    }

    private void later() {
        mUpdates.later();
        dismiss();
    }

    private void ignore() {
        mUpdates.ignore();
        dismiss();
    }

    /** @param laterRes 0 for a single button */
    private void setButtons(int textRes, Runnable action, int laterRes) {
        setButton(0, textRes, action);
        setButton(1, laterRes, this::later);
        setButton(2, 0, null);
    }

    private void setButton(int index, int textRes, @Nullable Runnable action) {
        TextView button = mRoot.findViewById(BUTTONS[index]);
        button.setVisibility(textRes != 0 ? View.VISIBLE : View.GONE);
        if (textRes == 0) {
            return;
        }

        float radius = Ui.dpf(button.getContext(), 22);
        StateListDrawable background = new StateListDrawable();
        background.addState(new int[]{android.R.attr.state_focused}, Ui.shape(Ui.accent(), radius));
        background.addState(new int[]{}, Ui.shape(Ui.fillHigh(), radius));
        button.setBackground(background);
        button.setTextColor(new ColorStateList(new int[][]{{android.R.attr.state_focused}, {}}, new int[]{Ui.onAccent(), Ui.label()}));
        button.setText(textRes);
        button.setOnClickListener(v -> action.run());
        Ui.plainFocus(button);
    }

    private void setText(int id, @Nullable String text) {
        ((TextView) mRoot.findViewById(id)).setText(text);
    }
}
