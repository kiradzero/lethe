package com.dzero.lethe.mixin;

import com.dzero.lethe.spell.attribute.ModAttributes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Attach Lethe's θ and max-mana attributes to the player's default attribute supplier
// so they exist on every player and respond to the vanilla /attribute command.
@Mixin(Player.class)
public class PlayerAttributesMixin {

  @Inject(method = "createAttributes", at = @At("RETURN"))
  private static void lethe$addAttributes(CallbackInfoReturnable<AttributeSupplier.Builder> cir) {
    cir.getReturnValue()
        .add(ModAttributes.INSTANCE.getTHETA())
        .add(ModAttributes.INSTANCE.getMANA_MAX())
        .add(ModAttributes.INSTANCE.getMANA_RATE())
        .add(ModAttributes.INSTANCE.getMAGIC_RESIST());
  }
}
