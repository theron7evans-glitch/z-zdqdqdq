package fr.damagedummy;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.util.Identifier;

public class DamageDummyMod implements ModInitializer {
    public static final String ID = "damagedummy";

    public static EntityType<DummyEntity> DUMMY;
    public static Item DUMMY_ITEM;
    public static ScreenHandlerType<DummyScreenHandler> SCREEN;

    @Override
    public void onInitialize() {
        DUMMY = Registry.register(Registries.ENTITY_TYPE, Identifier.of(ID, "damage_dummy"),
                EntityType.Builder.<DummyEntity>create(DummyEntity::new, SpawnGroup.MISC)
                        .dimensions(0.6f, 1.8f).eyeHeight(1.62f)
                        .maxTrackingRange(10).trackingTickInterval(2)
                        .build("damage_dummy"));
        FabricDefaultAttributeRegistry.register(DUMMY, DummyEntity.createLivingAttributes());

        DUMMY_ITEM = Registry.register(Registries.ITEM, Identifier.of(ID, "damage_dummy"),
                new DummyItem(new Item.Settings()));
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(e -> e.add(DUMMY_ITEM));

        SCREEN = Registry.register(Registries.SCREEN_HANDLER, Identifier.of(ID, "dummy"),
                new ExtendedScreenHandlerType<>(DummyScreenHandler::new, PacketCodecs.VAR_INT));

        CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> DummyCommands.register(dispatcher));
    }
}
