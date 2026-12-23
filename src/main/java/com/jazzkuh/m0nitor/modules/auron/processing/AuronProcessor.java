package com.jazzkuh.m0nitor.modules.auron.processing;

import com.google.gson.JsonObject;
import com.jazzkuh.m0nitor.framework.auron.AuronHandler;
import com.jazzkuh.m0nitor.modules.auron.AuronModule;
import com.jazzkuh.m0nitor.modules.auron.processing.handlers.*;
import lombok.Getter;

import java.util.List;

@Getter
public final class AuronProcessor {
    private final AuronModule auronModule;
    private final List<AuronHandler> handlers;

    public AuronProcessor(AuronModule auronModule) {
        this.auronModule = auronModule;
        this.handlers = List.of(
                new InitialStatesHandler(auronModule),
                new ModuleHandler(auronModule),
                new FaderHandler(auronModule),
                new CueHandler(auronModule),
                new MicrophoneHandler(auronModule),
                new ButtonHandler(auronModule),
                new MeteringHandler(auronModule),
                new ModuleActiveHandler(auronModule),
                new RouteHandler(auronModule),
                new ConfigSourceHandler(auronModule)
        );
    }

    public void process(String msg, JsonObject param) {
        try {
            for (AuronHandler handler : this.handlers) {
                if (!handler.shouldProcess(msg)) continue;
                handler.process(msg, param);
            }
        } catch (Exception exception) {
            this.auronModule.getLogger().warn("Error while processing {}: {}", msg, exception.getMessage());
        }
    }
}
