package fr.damagedummy;

import net.minecraft.item.Item;
import net.minecraft.item.ItemUsageContext;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.math.BlockPos;

public class DummyItem extends Item {
    public DummyItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult useOnBlock(ItemUsageContext context) {
        if (context.getWorld() instanceof ServerWorld world) {
            BlockPos pos = context.getBlockPos().offset(context.getSide());
            float yaw = context.getPlayer() == null ? 0f : context.getPlayer().getYaw() + 180f;
            if (!spawn(world, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, yaw)) return ActionResult.FAIL;
            if (context.getPlayer() == null || !context.getPlayer().isCreative()) context.getStack().decrement(1);
        }
        return ActionResult.success(context.getWorld().isClient);
    }

    static boolean spawn(ServerWorld world, double x, double y, double z, float yaw) {
        DummyEntity dummy = DamageDummyMod.DUMMY.create(world);
        if (dummy == null) return false;
        dummy.refreshPositionAndAngles(x, y, z, yaw, 0f);
        dummy.setBodyYaw(yaw);
        dummy.setHeadYaw(yaw);
        return world.spawnEntity(dummy);
    }
}
