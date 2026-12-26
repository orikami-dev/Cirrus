package dev.orikami.cirrus.home;

import android.view.ViewGroup;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.tv.presenter.base.LongClickPresenter;

/** Large card with the name of the video on its picture. */
class FeatureCardPresenter extends LongClickPresenter {
    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent) {
        return new ViewHolder(new FeatureCard(parent.getContext()));
    }

    @Override
    public void onBindViewHolder(ViewHolder viewHolder, Object item) {
        super.onBindViewHolder(viewHolder, item);
        ((FeatureCard) viewHolder.view).bind((Video) item);
    }

    @Override
    public void onUnbindViewHolder(ViewHolder viewHolder) {
        super.onUnbindViewHolder(viewHolder);
        ((FeatureCard) viewHolder.view).clear();
    }
}
