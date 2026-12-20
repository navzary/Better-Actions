package net.nav.betteractions;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.BlockItem;
import net.minecraft.block.BlockState;
import static net.fabricmc.loader.api.FabricLoader.getInstance;
import static org.slf4j.LoggerFactory.getLogger;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.util.Properties;

@Mixin(MinecraftClient.class) class BetterActions { @Shadow int itemUseCooldown;
    private static final int[] ba$settings = ba$config();
    private static int[] ba$config() {
        int[] v = {3,0,1,4,0}; String[] keys = {"blockPlacementDelay","miningCooldown","accurateMiningCooldown","itemUseDelay","jumpCooldown"};
        var config = getInstance().getConfigDir().resolve("better-actions.txt");
        var defaults = "blockPlacementDelay=3\nminingCooldown=0\naccurateMiningCooldown=1\nitemUseDelay=4\njumpCooldown=0";
        try {
            try {String s; if (!(s = Files.readString(config)).equals(defaults)) { var p = new Properties(); p.load(new StringReader(s));
                for (int i = 0; i < keys.length; i++) {String x = p.getProperty(keys[i]); if (x != null) try {v[i] = Math.max(0,Integer.parseInt(x.trim()));}
                catch (NumberFormatException e) {getLogger("better-actions").warn("{} in {} must be a whole number, using {}",keys[i],config,v[i]);}}
            }
            } catch (NoSuchFileException e) {Files.writeString(config,defaults);}
        } catch (Exception e) {getLogger("better-actions").warn("Could not read {}, using defaults",config,e);}

        getInstance().getObjectShare().put("better-actions:x",v);
        return v;
    }
    @ModifyConstant(method = "doItemUse",constant = @Constant(intValue = 4))
    private int itemUse(int v) {return ba$settings[3];}

    @WrapOperation(method = "doItemUse",at = @At(value = "INVOKE",target = "Lnet/minecraft/item/ItemStack;getCount()I",ordinal = 0))
    private int placement(ItemStack s,Operation<Integer> o) {if (s.getItem() instanceof BlockItem) itemUseCooldown = ba$settings[0]; return o.call(s);}
}
@Mixin(ClientPlayerInteractionManager.class) class BetterActionsBreaking { @Shadow int blockBreakingCooldown;
    private static final int ba$mining,ba$accurateMining;
    static {int[] v = (int[]) getInstance().getObjectShare().get("better-actions:x");
        ba$mining = v != null ? v[1] : 0; ba$accurateMining = v != null ? v[2] : 1;
    }
    @ModifyConstant(method = "attackBlock",constant = @Constant(intValue = 5))
    private int mining(int v) {return Math.max(blockBreakingCooldown,ba$mining);}

    @ModifyConstant(method = "updateBlockBreakingProgress", constant = @Constant(intValue = 5))
    private int miningProgress(int v) {return Math.max(blockBreakingCooldown,ba$mining);}

    @ModifyArg(method = "breakBlock",at = @At(value = "INVOKE",
            target = "Lnet/minecraft/block/Block;onBroken(Lnet/minecraft/world/WorldAccess;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/BlockState;)V"))
    private BlockState accurateMining(BlockState s) {if (ba$accurateMining > 0) blockBreakingCooldown = ba$accurateMining; return s;}
}
@Mixin(LivingEntity.class) class BetterActionsJump {
    private static int ba$jump = -1;
    @ModifyConstant(method = "tickMovement",constant = @Constant(intValue = 10))
    private int jump(int v) {if (!((Object) this instanceof ClientPlayerEntity)) return v;
        if (ba$jump < 0) {int[] c = (int[]) getInstance().getObjectShare().get("better-actions:x"); ba$jump = c != null ? c[4] : 0;} return ba$jump;}
}