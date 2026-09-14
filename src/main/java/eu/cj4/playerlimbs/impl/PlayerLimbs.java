package eu.cj4.playerlimbs.impl;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;

public class PlayerLimbs implements ModInitializer {
    @Override
    public void onInitialize() {
        ServerLifecycleEvents.SERVER_STARTING.register(server -> SkinManagerImpl.INSTANCE.setServices(server.services()));
        ServerLifecycleEvents.SERVER_STOPPED.register(_ -> SkinManagerImpl.INSTANCE.setServices(null));
    }
}
