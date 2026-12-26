package dev.orikami.cirrus.update;

import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

/** Reads the announcement of the versions and downloads their APK, from GitHub and from nowhere else. */
class UpdateClient {
    static final String CHECK_URL = "https://raw.githubusercontent.com/orikami-dev/cirrus/update/check.json";
    private static final int MAX_CHECK_BYTES = 64 * 1024;
    private static final int MAX_REDIRECTS = 5;
    private static final int TIMEOUT_MS = 20_000;
    private final Connector mConnector;

    interface Connector {
        HttpURLConnection open(URL url) throws IOException;
    }

    interface Progress {
        /** @return false to stop */
        boolean onProgress(long done);
    }

    /** What was received is not what was announced. */
    static final class RefusedException extends IOException {
        RefusedException(String message) {
            super(message);
        }
    }

    static final class CancelledException extends IOException {
    }

    UpdateClient(Connector connector) {
        mConnector = connector;
    }

    /** @return null when nothing is announced */
    @Nullable
    String readCheck() throws IOException {
        HttpURLConnection connection = open(CHECK_URL);

        try {
            if (connection.getResponseCode() == HttpURLConnection.HTTP_NOT_FOUND) {
                return null;
            }
            requireOk(connection);

            ByteArrayOutputStream text = new ByteArrayOutputStream();
            try (InputStream input = connection.getInputStream()) {
                byte[] buffer = new byte[8 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    text.write(buffer, 0, count);
                    if (text.size() > MAX_CHECK_BYTES) {
                        throw new IOException("Too long");
                    }
                }
            }
            return text.toString("UTF-8");
        } finally {
            connection.disconnect();
        }
    }

    /** The file appears under its name only once it is whole and checked. */
    void download(UpdateInfo info, File target, Progress progress) throws IOException {
        File part = new File(target.getPath() + ".part");
        HttpURLConnection connection = open(info.url);

        try {
            requireOk(connection);
            MessageDigest digest = newDigest();
            long done = 0;

            try (InputStream input = connection.getInputStream(); OutputStream output = new FileOutputStream(part)) {
                byte[] buffer = new byte[64 * 1024];
                int count;
                while ((count = input.read(buffer)) != -1) {
                    done += count;
                    if (done > info.size) {
                        throw new RefusedException("Larger than announced");
                    }
                    output.write(buffer, 0, count);
                    digest.update(buffer, 0, count);
                    if (!progress.onProgress(done)) {
                        throw new CancelledException();
                    }
                }
            }

            if (done != info.size || !toHex(digest.digest()).equals(info.sha256)) {
                throw new RefusedException("Not the announced file");
            }
            target.delete();
            if (!part.renameTo(target)) {
                throw new IOException("Can't rename the file");
            }
        } finally {
            connection.disconnect();
            part.delete();
        }
    }

    /** The user can come back to a download that is already done. */
    static boolean isDownloaded(UpdateInfo info, File file) {
        if (file.length() != info.size) {
            return false;
        }

        try (InputStream input = new FileInputStream(file)) {
            MessageDigest digest = newDigest();
            byte[] buffer = new byte[64 * 1024];
            int count;
            while ((count = input.read(buffer)) != -1) {
                digest.update(buffer, 0, count);
            }
            return toHex(digest.digest()).equals(info.sha256);
        } catch (IOException e) {
            return false;
        }
    }

    /** GitHub sends the APK from another of its servers: each step is checked. */
    private HttpURLConnection open(String url) throws IOException {
        for (int i = 0; i <= MAX_REDIRECTS; i++) {
            if (!UpdateInfo.isGitHub(url)) {
                throw new RefusedException("Not GitHub");
            }

            HttpURLConnection connection = mConnector.open(new URL(url));
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("User-Agent", "Cirrus"); // Android would tell the model of the TV
            connection.setConnectTimeout(TIMEOUT_MS);
            connection.setReadTimeout(TIMEOUT_MS);
            String location = connection.getResponseCode() / 100 == 3 ? connection.getHeaderField("Location") : null;
            if (location == null) {
                return connection;
            }

            connection.disconnect();
            url = new URL(new URL(url), location).toString();
        }

        throw new IOException("Too many redirections");
    }

    private static void requireOk(HttpURLConnection connection) throws IOException {
        if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
            throw new IOException("Status " + connection.getResponseCode());
        }
    }

    private static MessageDigest newDigest() {
        try {
            return MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e); // every Android has it
        }
    }

    private static String toHex(byte[] data) {
        StringBuilder hex = new StringBuilder(data.length * 2);
        for (byte b : data) {
            hex.append(Character.forDigit((b >> 4) & 0xF, 16)).append(Character.forDigit(b & 0xF, 16));
        }
        return hex.toString();
    }
}
