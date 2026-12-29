package fr.damagedummy;

import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.damage.DamageTypes;
import net.minecraft.entity.data.DataTracker;
import net.minecraft.entity.data.TrackedData;
import net.minecraft.entity.data.TrackedDataHandlerRegistry;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Arm;
import net.minecraft.util.Hand;
import net.minecraft.util.UseAction;
import net.minecraft.util.collection.DefaultedList;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class DummyEntity extends LivingEntity implements ExtendedScreenHandlerFactory<Integer> {
    private static final TrackedData<Float> LAST = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> LAST_RAW = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Float> TOTAL = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.FLOAT);
    private static final TrackedData<Integer> HITS = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<Integer> BLOCKS = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.INTEGER);
    private static final TrackedData<String> SKIN = DataTracker.registerData(DummyEntity.class, TrackedDataHandlerRegistry.STRING);

    private final DefaultedList<ItemStack> armor = DefaultedList.ofSize(4, ItemStack.EMPTY);
    private final DefaultedList<ItemStack> hands = DefaultedList.ofSize(2, ItemStack.EMPTY);
    private int shieldCooldown;
    private float pendingRaw;
    private Vec3d home;

    public DummyEntity(EntityType<? extends DummyEntity> type, World world) {
        super(type, world);
    }

    @Override
    protected void initDataTracker(DataTracker.Builder builder) {
        super.initDataTracker(builder);
        builder.add(LAST, 0f);
        builder.add(LAST_RAW, 0f);
        builder.add(TOTAL, 0f);
        builder.add(HITS, 0);
        builder.add(BLOCKS, 0);
        builder.add(SKIN, "");
    }

    // ---------- Équipement ----------
    @Override
    public Iterable<ItemStack> getArmorItems() {
        return armor;
    }

    @Override
    public ItemStack getEquippedStack(EquipmentSlot slot) {
        return switch (slot.getType()) {
            case HAND -> hands.get(slot.getEntitySlotId());
            case HUMANOID_ARMOR -> armor.get(slot.getEntitySlotId());
            default -> ItemStack.EMPTY;
        };
    }

    @Override
    public void equipStack(EquipmentSlot slot, ItemStack stack) {
        DefaultedList<ItemStack> list = switch (slot.getType()) {
            case HAND -> hands;
            case HUMANOID_ARMOR -> armor;
            default -> null;
        };
        if (list == null) return;
        ItemStack old = list.set(slot.getEntitySlotId(), stack);
        onEquipStack(slot, old, stack);
    }

    @Override
    public Arm getMainArm() {
        return Arm.RIGHT;
    }

    // ---------- Usure : mêmes emplacements que PlayerEntity ----------
    @Override
    protected void damageArmor(DamageSource source, float amount) {
        damageEquipment(source, amount, EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD);
    }

    @Override
    protected void damageHelmet(DamageSource source, float amount) {
        damageEquipment(source, amount, EquipmentSlot.HEAD);
    }

    @Override
    protected void damageShield(float amount) {
        if (getWorld().isClient) return;
        setStat(BLOCKS, dataTracker.get(BLOCKS) + 1);
        if (activeItemStack.getUseAction() != UseAction.BLOCK || amount < 3f) return;
        Hand hand = getActiveHand();
        EquipmentSlot slot = getSlotForHand(hand);
        activeItemStack.damage(1 + (int) Math.floor(amount), this, slot);
        if (activeItemStack.isEmpty()) {
            equipStack(slot, ItemStack.EMPTY);
            clearActiveItem();
            playSound(SoundEvents.ITEM_SHIELD_BREAK, 0.8f, 0.8f + getWorld().random.nextFloat() * 0.4f);
        }
    }

    @Override
    protected void takeShieldHit(LivingEntity attacker) {
        super.takeShieldHit(attacker);
        if (attacker.disablesShield()) {
            shieldCooldown = 100;
            clearActiveItem();
            getWorld().sendEntityStatus(this, (byte) 30); // son de bouclier cassé
        }
    }

    // ---------- Dégâts ----------
    @Override
    public boolean damage(DamageSource source, float amount) {
        if (!getWorld().isClient && source.isScaledWithDifficulty()) {
            // Même mise à l'échelle que pour un joueur
            switch (getWorld().getDifficulty()) {
                case PEACEFUL -> amount = 0f;
                case EASY -> amount = Math.min(amount / 2f + 1f, amount);
                case HARD -> amount = amount * 3f / 2f;
                default -> { }
            }
            if (amount == 0f) return false;
        }
        pendingRaw = amount;
        return super.damage(source, amount);
    }

    @Override
    protected void applyDamage(DamageSource source, float amount) {
        float before = getHealth() + getAbsorptionAmount();
        super.applyDamage(source, amount);
        float dealt = before - (getHealth() + getAbsorptionAmount());
        if (!getWorld().isClient && dealt > 0f) {
            dataTracker.set(LAST, dealt);
            dataTracker.set(LAST_RAW, pendingRaw);
            dataTracker.set(TOTAL, dataTracker.get(TOTAL) + dealt);
            setStat(HITS, dataTracker.get(HITS) + 1);
        }
    }

    private void setStat(TrackedData<Integer> key, int value) {
        dataTracker.set(key, value);
    }

    // ---------- Mort sans disparition ----------
    @Override
    public void onDeath(DamageSource source) {
        // Pas de super : ni butin, ni suppression de l'équipement
        clearActiveItem();
        if (!getWorld().isClient && source.isOf(DamageTypes.OUT_OF_WORLD)) returnHome();
    }

    @Override
    protected void updatePostDeath() {
        if (deathTime < 20) deathTime++; // reste couché, jamais supprimé
    }

    private void returnHome() {
        if (home == null) return;
        requestTeleport(home.x, home.y, home.z);
        setVelocity(Vec3d.ZERO);
        fallDistance = 0;
    }

    public void revive() {
        setHealth(getMaxHealth());
        setAbsorptionAmount(0);
        clearStatusEffects();
        extinguish();
        deathTime = 0;
        hurtTime = 0;
        fallDistance = 0;
    }

    public void resetStats() {
        dataTracker.set(LAST, 0f);
        dataTracker.set(LAST_RAW, 0f);
        dataTracker.set(TOTAL, 0f);
        dataTracker.set(HITS, 0);
        dataTracker.set(BLOCKS, 0);
    }

    /** Suppression volontaire : l'équipement tombe au sol. */
    public void removeDummy() {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = getEquippedStack(slot);
            if (!stack.isEmpty()) {
                dropStack(stack.copy());
                equipStack(slot, ItemStack.EMPTY);
            }
        }
        discard();
    }

    // ---------- Tick ----------
    @Override
    public void tick() {
        super.tick();
        if (!isDead()) deathTime = 0;
        bodyYaw = getYaw();
        headYaw = getYaw();
        if (getWorld().isClient) return;

        if (home == null) home = getPos();
        if (isDead() && getY() < getWorld().getBottomY() - 64) returnHome();

        // Le mannequin garde son bouclier levé
        if (shieldCooldown > 0) shieldCooldown--;
        else if (!isDead() && !isUsingItem()) {
            if (getOffHandStack().getUseAction() == UseAction.BLOCK) setCurrentHand(Hand.OFF_HAND);
            else if (getMainHandStack().getUseAction() == UseAction.BLOCK) setCurrentHand(Hand.MAIN_HAND);
        }

        Text label = Text.literal(String.format("❤ %.1f/%.0f", getHealth(), getMaxHealth())
                + (dataTracker.get(HITS) > 0 ? String.format("  -%.2f", dataTracker.get(LAST)) : "")
                + (isDead() ? "  [MORT]" : ""));
        if (!label.equals(getCustomName())) {
            setCustomName(label);
            setCustomNameVisible(true);
        }
    }

    // ---------- Interaction ----------
    @Override
    public ActionResult interact(PlayerEntity player, Hand hand) {
        if (player.isSpectator()) return ActionResult.PASS;
        if (!getWorld().isClient) player.openHandledScreen(this);
        return ActionResult.success(getWorld().isClient);
    }

    @Override
    public Integer getScreenOpeningData(ServerPlayerEntity player) {
        return getId();
    }

    @Override
    public ScreenHandler createMenu(int syncId, PlayerInventory inventory, PlayerEntity player) {
        return new DummyScreenHandler(syncId, inventory, this);
    }

    // ---------- Sauvegarde ----------
    @Override
    public void writeCustomDataToNbt(NbtCompound nbt) {
        super.writeCustomDataToNbt(nbt);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = getEquippedStack(slot);
            if (!stack.isEmpty()) nbt.put("Eq_" + slot.getName(), stack.encode(getRegistryManager()));
        }
        nbt.putFloat("StatLast", dataTracker.get(LAST));
        nbt.putFloat("StatRaw", dataTracker.get(LAST_RAW));
        nbt.putFloat("StatTotal", dataTracker.get(TOTAL));
        nbt.putInt("StatHits", dataTracker.get(HITS));
        nbt.putInt("StatBlocks", dataTracker.get(BLOCKS));
        nbt.putString("Skin", getSkin());
        if (home != null) {
            nbt.putDouble("HomeX", home.x);
            nbt.putDouble("HomeY", home.y);
            nbt.putDouble("HomeZ", home.z);
        }
    }

    @Override
    public void readCustomDataFromNbt(NbtCompound nbt) {
        super.readCustomDataFromNbt(nbt);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            String key = "Eq_" + slot.getName();
            if (nbt.contains(key)) equipStack(slot, ItemStack.fromNbtOrEmpty(getRegistryManager(), nbt.getCompound(key)));
        }
        dataTracker.set(LAST, nbt.getFloat("StatLast"));
        dataTracker.set(LAST_RAW, nbt.getFloat("StatRaw"));
        dataTracker.set(TOTAL, nbt.getFloat("StatTotal"));
        dataTracker.set(HITS, nbt.getInt("StatHits"));
        dataTracker.set(BLOCKS, nbt.getInt("StatBlocks"));
        setSkin(nbt.getString("Skin"));
        if (nbt.contains("HomeX")) home = new Vec3d(nbt.getDouble("HomeX"), nbt.getDouble("HomeY"), nbt.getDouble("HomeZ"));
    }

    public float lastDamage() { return dataTracker.get(LAST); }
    public float lastRawDamage() { return dataTracker.get(LAST_RAW); }
    public float totalDamage() { return dataTracker.get(TOTAL); }
    public int hits() { return dataTracker.get(HITS); }
    public int blocks() { return dataTracker.get(BLOCKS); }
    public String getSkin() { return dataTracker.get(SKIN); }
    public void setSkin(String name) { dataTracker.set(SKIN, name); }

    public Text[] statsLines() {
        return new Text[] {
            Text.translatable("damagedummy.stats.health", f(getHealth()), f(getMaxHealth())),
            Text.translatable("damagedummy.stats.hearts", f(getHealth() / 2f)),
            Text.translatable("damagedummy.stats.last", f(lastDamage()), f(lastRawDamage())),
            Text.translatable("damagedummy.stats.total", f(totalDamage())),
            Text.translatable("damagedummy.stats.hits", hits(), blocks()),
            Text.translatable("damagedummy.stats.armor", getArmor(),
                    f((float) getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ARMOR_TOUGHNESS)))
        };
    }

    private static String f(float v) {
        return String.format("%.2f", v);
    }
}
