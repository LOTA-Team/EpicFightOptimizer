package com.lota.epicfightoptimizer.mixin;

import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import yesman.epicfight.world.capabilities.entitypatch.LivingEntityPatch;
import yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch;
import yesman.epicfight.world.entity.ai.attribute.EpicFightAttributes;

@Mixin(value = PlayerPatch.class, remap = false)
abstract class PlayerPatchMixin extends LivingEntityPatch<Player> {
    @Shadow
    protected int tickSinceLastAction;

    @Shadow
    protected int staminaRegenAwaitTicks;

    @Shadow
    public abstract float getStamina();

    @Shadow
    public abstract float getMaxStamina();

    @Shadow
    public abstract void setStamina(float value);

    /**
     * @author Codex
     * @reason Preserve Epic Fight's regen wait mechanic while keeping fractional stamina regeneration values from disabling regen entirely.
     */
    @Overwrite
    public void serverTick(LivingEvent.LivingTickEvent event) {
        super.serverTick(event);

        if (this.state.canBasicAttack()) {
            this.tickSinceLastAction++;
        }

        if (!this.state.inaction() && this.staminaRegenAwaitTicks > 0) {
            this.staminaRegenAwaitTicks--;
        }

        float stamina = this.getStamina();
        float maxStamina = this.getMaxStamina();
        float staminaRegen = (float) this.original.getAttributeValue(EpicFightAttributes.STAMINA_REGEN.get());

        if (staminaRegen > 0.0F) {
            int regenWhenLessThan = Math.max(0, Math.round(30.0F * (1.0F - Math.min(staminaRegen, 1.0F))));

            if (stamina < maxStamina && this.staminaRegenAwaitTicks <= regenWhenLessThan) {
                float staminaFactor = 1.0F + (float) Math.pow(stamina / (maxStamina - stamina * 0.5F), 2);
                this.setStamina(stamina + maxStamina * 0.01F * staminaFactor * staminaRegen);
            }
        }

        if (maxStamina < stamina) {
            this.setStamina(maxStamina);
        }
    }
}
