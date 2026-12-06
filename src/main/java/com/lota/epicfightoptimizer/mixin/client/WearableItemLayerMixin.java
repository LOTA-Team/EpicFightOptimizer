package com.lota.epicfightoptimizer.mixin.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import javax.annotation.Nullable;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import yesman.epicfight.api.client.model.SkinnedMesh;
import yesman.epicfight.client.renderer.patched.layer.WearableItemLayer;

@Mixin(value = WearableItemLayer.class, remap = false)
abstract class WearableItemLayerMixin {
    @Unique
    private static final Map<ArmorTextureCacheKey, ResourceLocation> EPICFIGHTOPTIMIZER_TEXTURE_CACHE = new ConcurrentHashMap<>();

    @Inject(method = "clearModels", at = @At("TAIL"), remap = false)
    private static void epicfightoptimizer$clearTextureCache(CallbackInfo ci) {
        EPICFIGHTOPTIMIZER_TEXTURE_CACHE.clear();
    }

    @Inject(method = "getArmorTexture", at = @At("HEAD"), cancellable = true, remap = false)
    private void epicfightoptimizer$useCachedArmorTexture(
        ItemStack itemStack,
        LivingEntity entity,
        SkinnedMesh armorMesh,
        EquipmentSlot slot,
        @Nullable String type,
        HumanoidModel<?> originalModel,
        CallbackInfoReturnable<ResourceLocation> cir
    ) {
        ArmorTextureCacheKey cacheKey = epicfightoptimizer$createTextureCacheKey(itemStack, entity, armorMesh, slot, type, originalModel);

        if (cacheKey == null) {
            return;
        }

        ResourceLocation cachedTexture = EPICFIGHTOPTIMIZER_TEXTURE_CACHE.get(cacheKey);

        if (cachedTexture != null) {
            cir.setReturnValue(cachedTexture);
        }
    }

    @Inject(method = "getArmorTexture", at = @At("RETURN"), remap = false)
    private void epicfightoptimizer$storeArmorTexture(
        ItemStack itemStack,
        LivingEntity entity,
        SkinnedMesh armorMesh,
        EquipmentSlot slot,
        @Nullable String type,
        HumanoidModel<?> originalModel,
        CallbackInfoReturnable<ResourceLocation> cir
    ) {
        ArmorTextureCacheKey cacheKey = epicfightoptimizer$createTextureCacheKey(itemStack, entity, armorMesh, slot, type, originalModel);

        if (cacheKey != null) {
            EPICFIGHTOPTIMIZER_TEXTURE_CACHE.putIfAbsent(cacheKey, cir.getReturnValue());
        }
    }

    @Unique
    @Nullable
    private static ArmorTextureCacheKey epicfightoptimizer$createTextureCacheKey(
        ItemStack itemStack,
        LivingEntity entity,
        SkinnedMesh armorMesh,
        EquipmentSlot slot,
        @Nullable String type,
        HumanoidModel<?> originalModel
    ) {
        ResourceLocation itemId = ForgeRegistries.ITEMS.getKey(itemStack.getItem());

        if (itemId == null) {
            return null;
        }

        ResourceLocation meshTexture = armorMesh.getRenderProperties() == null ? null : armorMesh.getRenderProperties().customTexturePath();
        int tagHash = itemStack.hasTag() ? itemStack.getTag().hashCode() : 0;

        return new ArmorTextureCacheKey(itemId, slot, type, entity.getType(), originalModel.getClass(), meshTexture, tagHash);
    }

    @Unique
    private record ArmorTextureCacheKey(
        ResourceLocation itemId,
        EquipmentSlot slot,
        @Nullable String type,
        EntityType<?> entityType,
        Class<?> modelClass,
        @Nullable ResourceLocation meshTexture,
        int tagHash
    ) {
    }
}
