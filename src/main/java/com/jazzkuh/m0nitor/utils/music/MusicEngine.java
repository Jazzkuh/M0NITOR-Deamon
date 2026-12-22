package com.jazzkuh.m0nitor.utils.music;

import com.google.gson.JsonArray;
import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.utils.Concurrency;
import com.jazzkuh.m0nitor.utils.RequestUtils;
import de.labystudio.spotifyapi.SpotifyAPI;
import de.labystudio.spotifyapi.SpotifyAPIFactory;
import de.labystudio.spotifyapi.config.SpotifyConfiguration;
import de.labystudio.spotifyapi.model.MediaKey;
import de.labystudio.spotifyapi.model.Track;
import lombok.Getter;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;

@Getter
public class MusicEngine {
	private SpotifyAPI spotifyAPI;
	private MusicEngineProvider provider;

	private volatile double trackBpm = 0;
	private volatile String bpmTrackId;

	public MusicEngine(MusicEngineProvider provider) {
		this.spotifyAPI = SpotifyAPIFactory.create();
		this.initializeSpotifyAPI();
		this.provider = provider;
	}

	public void initializeSpotifyAPI() {
		this.initializeSpotifyAPI(ReconnectDelay.DEFAULT, true);
	}

	public void initializeSpotifyAPI(ReconnectDelay reconnectDelay, boolean ignoreInitialized) {
		if (this.spotifyAPI.isInitialized()) {
			if (!ignoreInitialized) {
				return;
			}

			this.spotifyAPI.stop();
		}

		this.spotifyAPI.initializeAsync(
				new de.labystudio.spotifyapi.config.SpotifyConfiguration.Builder()
						.autoReconnect(false)
						.exceptionReconnectDelay(reconnectDelay.getDelay())
						.build()
		);
	}

	public void pressMediaKey(MediaKey mediaKey) {
		try {
			this.spotifyAPI.pressMediaKey(mediaKey);
		} catch (IllegalArgumentException e) {
			Deamon.getLogger().error("Failed to press media key", e);
		}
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
					Deamon.getLogger().info("No BPM found for " + track.getArtist() + " - " + track.getName() + "");
					return;
				}

				this.trackBpm = details.get("bpm").getAsDouble();
				Deamon.getLogger().info("BPM for " + track.getArtist() + " - " + track.getName() + ": " + this.trackBpm);
			});
		}

		return this.trackBpm;
	}

	public boolean isPlaying() {
		if (!spotifyAPI.isConnected()) return false;

		switch (this.provider) {
			case SPOTIFY -> {
				return spotifyAPI.isPlaying();
			}
		}

		return false;
	}

	public enum MusicEngineProvider {
		SPOTIFY,
		APPLE_MUSIC
	}
}
