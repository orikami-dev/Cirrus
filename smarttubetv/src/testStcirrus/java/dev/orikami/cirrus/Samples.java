package dev.orikami.cirrus;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/** Made-up videos and channels for the captures. */
public final class Samples {
    private static final String[][] VIDEOS = {
            {"Traverser les Alpes à pied en dix jours, seul et sans assistance", "Grand Air • 212 k vues • il y a 3 jours", "24:18", "00"},
            {"Une semaine en voilier", "Cap Large • 1,1 M de vues • il y a 1 mois", "41:07", "12"},
            {"La ville, la nuit", "Rues du monde • 890 k vues • il y a 1 an", "18:52", "41"},
            {"Bivouac dans le désert", "Grand Air • 96 k vues • il y a 5 jours", "32:40", "20"},
            {"Pourquoi la mer est salée", "Curieux • 45 k vues • il y a 2 heures", "12:03", "32"},
            {"Construire un pont en 3D", "Atelier Nord • 12 k vues • il y a 5 heures", "27:15", "51"},
            {"Le jardin en hiver", "Côté Jardin • 8 k vues • hier", "15:46", "60"},
            {"Les toits vus du ciel", "Rues du monde • 310 k vues • hier", "9:30", "01"},
            {"Le grand train du Nord", "Rails • 2,4 M de vues • il y a 2 ans", "1:12:09", "10"},
            {"Réparer un vieux poste de radio", "Atelier Nord • 77 k vues • il y a 4 jours", "21:33", "31"},
            {"Dix recettes de soupe", "La Cocotte • 530 k vues • il y a 3 semaines", "14:20", "22"},
            {"Les étoiles de décembre", "Curieux • 19 k vues • il y a 6 heures", "11:48", "42"},
    };

    private static final String[][] VIDEOS_EN = {
            {"Crossing the Alps on foot in ten days, alone and unsupported", "Open Air • 212K views • 3 days ago", "24:18", "00"},
            {"A week on a sailing boat", "Wide Sea • 1.1M views • 1 month ago", "41:07", "12"},
            {"The city at night", "City Walks • 890K views • 1 year ago", "18:52", "41"},
            {"Camping in the desert", "Open Air • 96K views • 5 days ago", "32:40", "20"},
            {"Why the sea is salty", "Curious • 45K views • 2 hours ago", "12:03", "32"},
            {"Building a bridge in 3D", "North Workshop • 12K views • 5 hours ago", "27:15", "51"},
            {"The garden in winter", "Garden Side • 8K views • yesterday", "15:46", "60"},
            {"Roofs from the sky", "City Walks • 310K views • yesterday", "9:30", "01"},
            {"The great northern train", "Rails • 2.4M views • 2 years ago", "1:12:09", "10"},
            {"Repairing an old radio", "North Workshop • 77K views • 4 days ago", "21:33", "31"},
            {"Ten soup recipes", "The Pot • 530K views • 3 weeks ago", "14:20", "22"},
            {"The stars of December", "Curious • 19K views • 6 hours ago", "11:48", "42"},
    };

    private static final String[] CHANNELS = {
            "Grand Air", "Cap Large", "Rues du monde", "Curieux", "Atelier Nord", "Côté Jardin", "Rails", "La Cocotte"};
    private static final String[] CHANNELS_EN = {
            "Open Air", "Wide Sea", "City Walks", "Curious", "North Workshop", "Garden Side", "Rails", "The Pot"};
    private static final String[] CHANNEL_PICTURES = {"00", "12", "41", "20", "32", "51", "60", "01"};

    private Samples() {
    }

    /** The first ones have something new. */
    public static List<Video> channels(BrowseSection section) {
        String[] names = Locale.getDefault().getLanguage().equals("en") ? CHANNELS_EN : CHANNELS;
        List<Video> result = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            Video channel = new Video();
            channel.id = 5000 + i;
            channel.channelId = "channel" + i;
            channel.title = names[i];
            channel.hasNewContent = i < 3;
            channel.cardImageUrl = thumb(CHANNEL_PICTURES[i]);
            result.add(channel);
        }
        return VideoGroup.from(result, section, 0).getVideos();
    }

    /** What the presenter says once a channel or a video is removed. */
    public static VideoGroup removed(Video video) {
        VideoGroup group = VideoGroup.from(Collections.singletonList(video));
        group.setAction(VideoGroup.ACTION_REMOVE);
        return group;
    }

    public static List<Video> videos(int from, int count) {
        String[][] samples = Locale.getDefault().getLanguage().equals("en") ? VIDEOS_EN : VIDEOS;
        List<Video> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String[] sample = samples[(from + i) % samples.length];
            Video video = new Video();
            video.id = 100 * from + i + 1;
            video.videoId = "sample" + from + "_" + i;
            video.title = sample[0];
            video.secondTitle = sample[1];
            video.badge = sample[2];
            video.cardImageUrl = thumb(sample[3]);
            result.add(video);
        }
        return result;
    }

    public static VideoGroup row(String title, BrowseSection section, int position, List<Video> videos) {
        VideoGroup group = VideoGroup.from(videos, section, position);
        group.setId(title.hashCode());
        group.setTitle(title);
        return group;
    }

    public static String thumb(String name) {
        return new File("src/testStcirrus/resources/thumbs/" + name + ".jpg").toURI().toString().replace("file:/", "file:///");
    }
}
