package com.jazzkuh.m0nitor.modules.music;

import com.google.gson.JsonArray;
import com.jazzkuh.m0nitor.framework.music.enums.ReconnectDelay;
import com.jazzkuh.m0nitor.modules.music.listeners.SpotifyPlaybackListener;
import com.jazzkuh.m0nitor.modules.music.tempo.PgmTempoDetector;
import com.jazzkuh.m0nitor.utils.RequestUtils;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import de.labystudio.spotifyapi.SpotifyAPI;
import de.labystudio.spotifyapi.SpotifyAPIFactory;
import de.labystudio.spotifyapi.config.SpotifyConfiguration;
import de.labystudio.spotifyapi.model.MediaKey;
import de.labystudio.spotifyapi.model.Track;
import lombok.Getter;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Getter
public final class MusicModule extends GenericModule {

    private final PgmTempoDetector pgmTempoDetector = new PgmTempoDetector();

    private final ExecutorService mediaKeyExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "music-media-keys");
        thread.setDaemon(true);
        return thread;
    });

    private SpotifyAPI spotifyAPI;

    private volatile double trackBpm = 0;
    private volatile String bpmTrackId;

    public MusicModule(GenericModuleManager owningManager) {
        super(owningManager);
    }

    @Override
    public void onEnable() {
        this.spotifyAPI = SpotifyAPIFactory.create();
        this.spotifyAPI.registerListener(new SpotifyPlaybackListener(this));
        this.initializeSpotifyAPI();
    }

    public void initializeSpotifyAPI() {
        this.initializeSpotifyAPI(ReconnectDelay.DEFAULT);
    }

    public void initializeSpotifyAPI(ReconnectDelay reconnectDelay) {
        if (this.spotifyAPI.isInitialized()) {
            this.spotifyAPI.stop();
        }

        this.spotifyAPI.initializeAsync(new SpotifyConfiguration.Builder()
                .autoReconnect(false)
                .exceptionReconnectDelay(reconnectDelay.getDelay())
                .build());
    }

    public void pressMediaKey(MediaKey mediaKey) {
        this.mediaKeyExecutor.execute(() -> {
            try {
                this.spotifyAPI.pressMediaKey(mediaKey);
            } catch (Exception exception) {
                this.getLogger().error("Failed to press media key {}", mediaKey, exception);
            }
        });
    }

    public boolean isPlaying() {
        if (!this.spotifyAPI.isConnected()) return false;
        return this.spotifyAPI.isPlaying();
    }

    public double getTrackBpm() {
        if (!this.spotifyAPI.isConnected()) return 0;

        Track track = this.spotifyAPI.getTrack();
        if (track == null) return 0;

        if (!track.getId().equals(this.bpmTrackId)) {
            this.bpmTrackId = track.getId();
            this.trackBpm = 0;

            String query = URLEncoder.encode(track.getArtist() + " " + track.getName(), StandardCharsets.UTF_8);
            RequestUtils.get("https://api.deezer.com/search?limit=1&q=" + query).thenCompose(search -> {
                JsonArray data = search.getAsJsonArray("data");
                if (data == null || data.isEmpty()) return CompletableFuture.completedFuture(null);

                return RequestUtils.get("https://api.deezer.com/track/" + data.get(0).getAsJsonObject().get("id").getAsString());
            }).whenComplete((details, throwable) -> {
                if (!track.getId().equals(this.bpmTrackId)) return;

                if (throwable != null || details == null || !details.has("bpm") || details.get("bpm").getAsDouble() <= 0) {
                    this.getLogger().info("No BPM found for {} - {}", track.getArtist(), track.getName());
                    return;
                }

                this.trackBpm = details.get("bpm").getAsDouble();
                this.getLogger().info("BPM for {} - {}: {}", track.getArtist(), track.getName(), this.trackBpm);
            });
        }

        return this.trackBpm;
    }
}
