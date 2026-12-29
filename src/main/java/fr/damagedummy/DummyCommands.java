package fr.damagedummy;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;

import java.util.function.Consumer;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

final class DummyCommands {
    static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(literal("dummy").requires(s -> s.hasPermissionLevel(2))
            .then(literal("spawn").executes(c -> {
                ServerCommandSource s = c.getSource();
                Vec3d p = s.getPosition();
                float yaw = s.getRotation().y;
                Vec3d front = p.add(-Math.sin(Math.toRadians(yaw)) * 2, 0, Math.cos(Math.toRadians(yaw)) * 2);
                return DummyItem.spawn(s.getWorld(), front.x, front.y, front.z, yaw + 180f) ? 1 : 0;
            }))
            .then(literal("remove").executes(c -> onTarget(c.getSource(), DummyEntity::removeDummy)))
            .then(literal("heal").executes(c -> onTarget(c.getSource(), DummyEntity::revive)))
            .then(literal("reset").executes(c -> onTarget(c.getSource(), d -> {
                d.revive();
                d.resetStats();
            })))
            .then(literal("stats").executes(c -> onTarget(c.getSource(), d -> {
                for (Text line : d.statsLines()) c.getSource().sendFeedback(() -> line, false);
            })))
            .then(literal("skin").then(argument("pseudo", StringArgumentType.word()).executes(c -> {
                String name = StringArgumentType.getString(c, "pseudo");
                return onTarget(c.getSource(), d -> d.setSkin(name.length() <= 16 ? name : ""));
            }))));
    }

    /** Mannequin visé (16 blocs), sinon le plus proche (8 blocs). */
    private static int onTarget(ServerCommandSource source, Consumer<DummyEntity> action) throws CommandSyntaxException {
        ServerPlayerEntity player = source.getPlayerOrThrow();
        Vec3d eye = player.getEyePos();
        Vec3d end = eye.add(player.getRotationVec(1f).multiply(16));
        DummyEntity looked = null, near = null;
        double lookedDist = Double.MAX_VALUE, nearDist = 64;
        for (DummyEntity d : source.getWorld().getEntitiesByClass(DummyEntity.class, player.getBoundingBox().expand(16), e -> true)) {
            var hit = d.getBoundingBox().expand(0.2).raycast(eye, end);
            if (hit.isPresent() && eye.squaredDistanceTo(hit.get()) < lookedDist) {
                lookedDist = eye.squaredDistanceTo(hit.get());
                looked = d;
            }
            if (player.squaredDistanceTo(d) < nearDist) {
                nearDist = player.squaredDistanceTo(d);
                near = d;
            }
        }
        DummyEntity target = looked != null ? looked : near;
        if (target == null) {
            source.sendError(Text.translatable("damagedummy.command.none"));
            return 0;
        }
        action.accept(target);
        return 1;
    }
}
