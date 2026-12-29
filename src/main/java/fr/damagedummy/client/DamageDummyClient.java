package fr.damagedummy.client;

import fr.damagedummy.DamageDummyMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.gui.screen.ingame.HandledScreens;

public class DamageDummyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(DamageDummyMod.DUMMY, DummyRenderer::new);
        HandledScreens.register(DamageDummyMod.SCREEN, DummyScreen::new);
    }
}
