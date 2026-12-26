package dev.orikami.cirrus.home;

/** What remains of a video that is not finished, from the duration written on its card. */
final class TimeLeft {
    private static final float STARTED = 3;
    private static final float FINISHED = 95;

    private TimeLeft() {
    }

    /** @return 0 when the video is not started, or when its duration is not known */
    static int getMinutes(String duration, float percentWatched) {
        if (duration == null || percentWatched < STARTED || percentWatched > FINISHED || !duration.matches("\\d+(:\\d{2}){1,2}")) {
            return 0;
        }

        int seconds = 0;
        for (String part : duration.split(":")) {
            seconds = seconds * 60 + Integer.parseInt(part);
        }

        return Math.max(1, Math.round(seconds * (100 - percentWatched) / 100 / 60));
    }
}
