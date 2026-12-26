package dev.orikami.cirrus;

import com.liskovsoft.smartyoutubetv2.common.app.models.data.BrowseSection;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.Video;
import com.liskovsoft.smartyoutubetv2.common.app.models.data.VideoGroup;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Made-up videos and channels for the captures. */
final class Samples {
    private static final String[][] VIDEOS = {
            {"Traverser les Alpes à pied en dix jours, seul et sans assistance", "Grand Air • 212 k vues • il y a 3 jours", "24:18", "00"},
            {"Une semaine en voilier", "Cap Large • 1,1 M de vues • il y a 1 mois", "41:07", "12"},
            {"Tokyo, la nuit", "Rues du monde • 890 k vues • il y a 1 an", "18:52", "41"},
            {"Bivouac dans le désert", "Grand Air • 96 k vues • il y a 5 jours", "32:40", "20"},
            {"Pourquoi la mer est salée", "Curieux • 45 k vues • il y a 2 heures", "12:03", "32"},
            {"Construire un pont en 3D", "Atelier Nord • 12 k vues • il y a 5 heures", "27:15", "51"},
            {"Le jardin en hiver", "Côté Jardin • 8 k vues • hier", "15:46", "60"},
            {"Lyon vue du ciel", "Rues du monde • 310 k vues • hier", "9:30", "01"},
            {"Le grand train du Nord", "Rails • 2,4 M de vues • il y a 2 ans", "1:12:09", "10"},
            {"Réparer un vieux poste de radio", "Atelier Nord • 77 k vues • il y a 4 jours", "21:33", "31"},
            {"Dix recettes de soupe", "La Cocotte • 530 k vues • il y a 3 semaines", "14:20", "22"},
            {"Les étoiles de décembre", "Curieux • 19 k vues • il y a 6 heures", "11:48", "42"},
    };

    private Samples() {
    }

    static List<Video> videos(int from, int count) {
        List<Video> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            String[] sample = VIDEOS[(from + i) % VIDEOS.length];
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

    static VideoGroup row(String title, BrowseSection section, int position, List<Video> videos) {
        VideoGroup group = VideoGroup.from(videos, section, position);
        group.setId(title.hashCode());
        group.setTitle(title);
        return group;
    }

    static String thumb(String name) {
        return new File("src/testStcirrus/resources/thumbs/" + name + ".jpg").toURI().toString().replace("file:/", "file:///");
    }
}
