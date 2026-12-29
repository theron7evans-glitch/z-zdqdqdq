package fr.damagedummy.client;

import com.mojang.authlib.GameProfile;
import com.mojang.authlib.properties.PropertyMap;
import fr.damagedummy.DummyEntity;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.feature.ArmorFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeadFeatureRenderer;
import net.minecraft.client.render.entity.feature.HeldItemFeatureRenderer;
import net.minecraft.client.render.entity.model.ArmorEntityModel;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.type.ProfileComponent;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class DummyRenderer extends LivingEntityRenderer<DummyEntity, PlayerEntityModel<DummyEntity>> {
    private static final Identifier STEVE = Identifier.ofVanilla("textures/entity/player/wide/steve.png");
    private static final Map<String, GameProfile> PROFILES = new ConcurrentHashMap<>();
    private static final Map<String, Boolean> REQUESTED = new HashMap<>();

    private final PlayerEntityModel<DummyEntity> wide;
    private final PlayerEntityModel<DummyEntity> slim;

    public DummyRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false), 0.5f);
        wide = model;
        slim = new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_SLIM), true);
        addFeature(new ArmorFeatureRenderer<>(this,
                new ArmorEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_INNER_ARMOR)),
                new ArmorEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER_OUTER_ARMOR)),
                ctx.getModelManager()));
        addFeature(new HeldItemFeatureRenderer<>(this, ctx.getHeldItemRenderer()));
        addFeature(new HeadFeatureRenderer<>(this, ctx.getModelLoader(), ctx.getHeldItemRenderer()));
    }

    private SkinTextures skin(DummyEntity dummy) {
        String name = dummy.getSkin();
        if (name.isEmpty()) return null;
        if (REQUESTED.putIfAbsent(name, true) == null) {
            new ProfileComponent(Optional.of(name), Optional.empty(), new PropertyMap())
                    .getFuture().thenAccept(p -> PROFILES.put(name, p.gameProfile()));
        }
        GameProfile profile = PROFILES.get(name);
        return profile == null ? null : MinecraftClient.getInstance().getSkinProvider().getSkinTextures(profile);
    }

    @Override
    public void render(DummyEntity dummy, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider consumers, int light) {
        SkinTextures textures = skin(dummy);
        model = textures != null && textures.model() == SkinTextures.Model.SLIM ? slim : wide;
        model.rightArmPose = pose(dummy, Hand.MAIN_HAND);
        model.leftArmPose = pose(dummy, Hand.OFF_HAND);
        super.render(dummy, yaw, tickDelta, matrices, consumers, light);
    }

    private static BipedEntityModel.ArmPose pose(DummyEntity dummy, Hand hand) {
        if (dummy.isBlocking() && dummy.getActiveHand() == hand) return BipedEntityModel.ArmPose.BLOCK;
        return dummy.getStackInHand(hand).isEmpty() ? BipedEntityModel.ArmPose.EMPTY : BipedEntityModel.ArmPose.ITEM;
    }

    @Override
    protected void scale(DummyEntity dummy, MatrixStack matrices, float amount) {
        matrices.scale(0.9375f, 0.9375f, 0.9375f); // même échelle qu'un joueur
    }

    @Override
    public Identifier getTexture(DummyEntity dummy) {
        SkinTextures textures = skin(dummy);
        return textures == null ? STEVE : textures.texture();
    }
}
