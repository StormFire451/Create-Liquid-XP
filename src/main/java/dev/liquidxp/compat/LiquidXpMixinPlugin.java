package dev.liquidxp.compat;

import net.neoforged.fml.loading.LoadingModList;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Each optional-mod mixin only applies when that mod is installed. */
public class LiquidXpMixinPlugin implements IMixinConfigPlugin {
    private static boolean has(String id) { return LoadingModList.get().getModFileById(id) != null; }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith("SoftFluidTankMixin") || mixinClassName.endsWith("SoftFluidStackImplMixin")
                || mixinClassName.endsWith("FluidsHelperImplMixin")) return has("moonlight");
        if (mixinClassName.endsWith("FaucetBlockTileMixin")) return has("supplementaries") && has("moonlight");
        if (mixinClassName.endsWith("LiquidCauldronTileMixin") || mixinClassName.endsWith("ModCauldronBlockMixin"))
            return has("amendments") && has("moonlight");
        return true;
    }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String t, ClassNode c, String m, IMixinInfo i) {}
    @Override public void postApply(String t, ClassNode c, String m, IMixinInfo i) {}
}
