package com.jazzkuh.m0nitor.modules.tray;

import com.jazzkuh.m0nitor.framework.auron.enums.ControlLedColor;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.music.MusicModule;
import com.jazzkuh.m0nitor.modules.tray.windows.LogViewerWindow;
import com.jazzkuh.m0nitor.utils.EmberLedUtil;
import com.jazzkuh.modulemanager.generic.GenericModule;
import com.jazzkuh.modulemanager.generic.GenericModuleManager;
import lombok.SneakyThrows;

import javax.swing.*;
import java.awt.*;

public final class TrayModule extends GenericModule {

    private LogViewerWindow logViewerWindow;

    public TrayModule(GenericModuleManager owningManager, AuronModule auronModule, MusicModule musicModule) {
        super(owningManager);
    }

    @Override
    @SneakyThrows
    public void onEnable() {
        if (!SystemTray.isSupported()) return;

        AuronModule auronModule = this.getOwningManager().get(AuronModule.class);
        MusicModule musicModule = this.getOwningManager().get(MusicModule.class);

        PopupMenu popupMenu = new PopupMenu();

        MenuItem logsItem = new MenuItem("View Logs");
        logsItem.addActionListener(event -> SwingUtilities.invokeLater(() -> {
            if (this.logViewerWindow == null) this.logViewerWindow = new LogViewerWindow();
            this.logViewerWindow.setVisible(true);
        }));
        popupMenu.add(logsItem);

        MenuItem repairItem = new MenuItem("Repair");
        repairItem.addActionListener(event -> {
            musicModule.initializeSpotifyAPI();

            EmberLedUtil.writeAll(auronModule, ControlLedColor.OFF);
            auronModule.restoreButtonLeds();
        });
        popupMenu.add(repairItem);

        MenuItem closeItem = new MenuItem("Close");
        closeItem.addActionListener(event -> System.exit(0));
        popupMenu.add(closeItem);

        TrayIcon trayIcon = new TrayIcon(Toolkit.getDefaultToolkit().createImage(this.getClass().getClassLoader().getResource("tray.png")), "M0NITOR Deamon", popupMenu);
        trayIcon.setImageAutoSize(true);
        SystemTray.getSystemTray().add(trayIcon);
    }
}
