package sp;

import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

public class SpCheats implements ModInitializer {
    public static volatile float hitbox = 0;
    public static volatile boolean spam, stunSlam, totem;
    public static volatile int box = 0; // 0 = aus, 1 = 1x1, 2 = 2x2
    private static LivingEntity target;

    // Nur eigene Singleplayer-Welt, nicht per LAN geöffnet
    private static boolean allowed(MinecraftServer s) {
        return s != null && !s.isDedicatedServer() && !s.isPublished();
    }

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((d, reg, env) -> d.register(literal("sp")
            .then(literal("hitbox").then(argument("extra", FloatArgumentType.floatArg(0, 1))
                .executes(c -> { float v = FloatArgumentType.getFloat(c, "extra");
                    if (allowed(c.getSource().getServer())) hitbox = v;
                    return say(c, "Hitbox +" + v); })))
            .then(literal("spam").executes(c -> { spam = !spam; target = null; return say(c, "Mace-Spam: " + spam); }))
            .then(literal("stunslam").executes(c -> { stunSlam = !stunSlam; return say(c, "Stun-Slam: " + stunSlam); }))
            .then(literal("totem").executes(c -> { totem = !totem; return say(c, "Totem-Dummy: " + totem); }))
            .then(literal("box").then(argument("size", IntegerArgumentType.integer(0, 2))
                .executes(c -> { box = IntegerArgumentType.getInteger(c, "size"); return say(c, "Obsidian-Box: " + box); })))));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (!(player instanceof ServerPlayer p) || !allowed(p.server) || !(entity instanceof LivingEntity t)
                    || !p.getMainHandItem().is(Items.MACE)) return InteractionResult.PASS;
            if (stunSlam && t.isBlocking()) {
                if (t instanceof Player other) other.getCooldowns().addCooldown(Items.SHIELD, 100);
                t.stopUsingItem();
                world.playSound(null, t.blockPosition(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1, 1);
            }
            if (box > 0) trap((ServerLevel) world, p, t, box);
            if (spam && p.onGround()) { target = t; popHit(p, t); }
            return InteractionResult.PASS;
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (!allowed(server)) { hitbox = 0; target = null; return; }
            if (target == null || server.getTickCount() % 4 != 0) return;
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (spam && target.isAlive() && target.level() == p.level() && p.onGround()
                        && p.getMainHandItem().is(Items.MACE) && p.distanceTo(target) < 4) {
                    popHit(p, target);
                } else target = null;
                break;
            }
        });

        ServerLifecycleEvents.SERVER_STOPPED.register(s -> {
            hitbox = 0; box = 0; spam = stunSlam = totem = false; target = null;
        });
    }

    private static void popHit(ServerPlayer p, LivingEntity t) {
        if (totem && t.getOffhandItem().isEmpty())
            t.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        t.invulnerableTime = 0;
        p.swing(InteractionHand.MAIN_HAND, true);
        t.hurt(p.damageSources().playerAttack(p), 100f);
    }

    // Box um das Ziel: 2 Blöcke hoch, innen Cobwebs, außen Obsidian. Ersetzt nur Luft, Gras, Wasser usw.
    private static void trap(ServerLevel level, ServerPlayer p, LivingEntity t, int size) {
        BlockPos base = size == 1 ? t.blockPosition()
                : BlockPos.containing(t.getX() - 0.5, t.getY(), t.getZ() - 0.5);
        t.teleportTo(base.getX() + size / 2.0, base.getY(), base.getZ() + size / 2.0);
        for (int x = -1; x <= size; x++)
            for (int y = -1; y <= 2; y++)
                for (int z = -1; z <= size; z++) {
                    BlockPos pos = base.offset(x, y, z);
                    boolean inside = x >= 0 && x < size && z >= 0 && z < size && y >= 0 && y < 2;
                    if (!level.getBlockState(pos).canBeReplaced()) continue;
                    if (p.getBoundingBox().intersects(new AABB(pos))) continue;
                    level.setBlockAndUpdate(pos, (inside ? Blocks.COBWEB : Blocks.OBSIDIAN).defaultBlockState());
                }
    }

    private static int say(CommandContext<CommandSourceStack> c, String msg) {
        if (!allowed(c.getSource().getServer())) msg = "Nur im Singleplayer (ohne LAN) verfügbar.";
        String text = msg;
        c.getSource().sendSuccess(() -> Component.literal(text), false);
        return 1;
    }
}
