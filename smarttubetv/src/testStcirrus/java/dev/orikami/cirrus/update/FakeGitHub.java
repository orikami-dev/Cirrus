package dev.orikami.cirrus.update;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Answers of a server, without a network. */
final class FakeGitHub implements UpdateClient.Connector {
    static final String CHECK = "https://raw.githubusercontent.com/orikami-dev/cirrus/update/check.json";
    static final String APK = "https://github.com/orikami-dev/cirrus/releases/download/v9.0/Cirrus-armeabi-v7a.apk";
    static final String STORAGE = "https://release-assets.githubusercontent.com/apk";
    private final Map<String, Answer> mAnswers = new HashMap<>();
    final List<String> asked = new ArrayList<>();
    String lastUserAgent;

    private static final class Answer {
        int status;
        String location;
        byte[] body;
        int cutAt = -1;
    }

    FakeGitHub page(String url, byte[] body) {
        return page(url, 200, body);
    }

    FakeGitHub page(String url, int status, byte[] body) {
        Answer answer = new Answer();
        answer.status = status;
        answer.body = body;
        mAnswers.put(url, answer);
        return this;
    }

    FakeGitHub redirect(String url, String location) {
        page(url, 302, new byte[0]);
        mAnswers.get(url).location = location;
        return this;
    }

    /** The connection is lost after some bytes. */
    FakeGitHub cut(String url, int at) {
        mAnswers.get(url).cutAt = at;
        return this;
    }

    /** A version published as it should be: the file that announces it, then its APK behind a redirection. */
    FakeGitHub release(String version, byte[] apk) {
        return page(CHECK, check(version, apk).getBytes(StandardCharsets.UTF_8)).redirect(APK, STORAGE).page(STORAGE, apk);
    }

    static String check(String version, byte[] apk) {
        return "{\"version\":\"" + version + "\",\"date\":\"2027-01-05\",\"apks\":{\"armeabi-v7a\":{\"url\":\"" + APK
                + "\",\"sha256\":\"" + sha256(apk) + "\",\"size\":" + apk.length + "}},"
                + "\"notes\":{\"fr\":[\"Nouveau lecteur\",\"Correctifs\"],\"en\":[\"New player\",\"Fixes\"]}}";
    }

    static String sha256(byte[] data) {
        try {
            StringBuilder hex = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(data)) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new AssertionError(e);
        }
    }

    @Override
    public HttpURLConnection open(URL url) throws IOException {
        asked.add(url.toString());
        Answer answer = mAnswers.get(url.toString());
        if (answer == null) {
            throw new IOException("No network");
        }

        return new HttpURLConnection(url) {
            @Override
            public int getResponseCode() {
                lastUserAgent = getRequestProperty("User-Agent");
                return answer.status;
            }

            @Override
            public String getHeaderField(String name) {
                return "Location".equalsIgnoreCase(name) ? answer.location : null;
            }

            @Override
            public InputStream getInputStream() {
                InputStream all = new ByteArrayInputStream(answer.body);
                return answer.cutAt < 0 ? all : new InputStream() {
                    private int mRead;

                    @Override
                    public int read() throws IOException {
                        if (mRead++ >= answer.cutAt) {
                            throw new IOException("Connection reset");
                        }
                        return all.read();
                    }
                };
            }

            @Override
            public void disconnect() {
            }

            @Override
            public boolean usingProxy() {
                return false;
            }

            @Override
            public void connect() {
            }
        };
    }
}
