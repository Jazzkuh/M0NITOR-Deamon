package com.jazzkuh.m0nitor.modules.web.routes;

import com.jazzkuh.m0nitor.Deamon;
import com.jazzkuh.m0nitor.framework.web.enums.Route;
import com.jazzkuh.m0nitor.modules.web.WebModule;
import com.jazzkuh.m0nitor.modules.music.MusicModule;
import de.labystudio.spotifyapi.model.MediaKey;

import static spark.Spark.get;

public final class MediaRoute {
    public MediaRoute(WebModule webModule) {
        get(Route.MEDIA.getPath(), (request, response) -> {
            if (!webModule.authorized(request, response)) {
                return response.body();
            }

            String action = request.params(":action");
            MusicModule musicModule = Deamon.getModuleManager().get(MusicModule.class);
            switch (action.toLowerCase()) {
                case "play":
                    musicModule.pressMediaKey(MediaKey.PLAY_PAUSE);
                    break;
                case "next":
                    musicModule.pressMediaKey(MediaKey.NEXT);
                    break;
                case "previous":
                    musicModule.pressMediaKey(MediaKey.PREV);
                    break;
                default:
                    response.body(webModule.getError("Invalid action").toString());
                    return response.body();
            }

            response.body(webModule.getSuccess("PFL Control updated").toString());
            return response.body();
        });
    }
}
