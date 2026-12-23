package com.jazzkuh.m0nitor.modules.music.listeners;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlButton;
import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.framework.music.enums.ReconnectDelay;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.music.MusicModule;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import de.labystudio.spotifyapi.SpotifyListener;
import de.labystudio.spotifyapi.model.Track;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public final class SpotifyPlaybackListener implements SpotifyListener {

    private final MusicModule musicModule;

    @Override
    public void onConnect() {
        this.musicModule.getLogger().info("Connected to Spotify");
    }

    @Override
    public void onTrackChanged(Track track) {
    }

    @Override
    public void onPositionChanged(int position) {
    }

    @Override
    public void onPlayBackChanged(boolean isPlaying) {
        AuronModule auronModule = Deamon.getModuleManager().get(AuronModule.class);
        if (isPlaying) {
            EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_1A, ControlLedColor.GREEN);
        } else {
            EmberLedUtil.writeStaticLed(auronModule, ControlButton.LED_1A, ControlLedColor.RED);
        }
    }

    @Override
    public void onSync() {
    }

    @Override
    public void onDisconnect(Exception exception) {
        this.musicModule.getLogger().info("Disconnected from Spotify");
        this.musicModule.initializeSpotifyAPI(ReconnectDelay.DEFAULT.next());
    }
}
