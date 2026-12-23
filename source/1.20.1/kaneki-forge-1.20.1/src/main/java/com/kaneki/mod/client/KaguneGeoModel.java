package com.kaneki.mod.client;

import com.kaneki.mod.KanekiMod;
import com.kaneki.mod.ability.KaguneAnimState;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * GeckoLib skeletal controller for Kaneki's Rinkaku Kagune (25 bones: kagune_root + 4x6 segments).
 * Uses transitionTickTime = 1 tick on attacks/abilities so strikes never get eaten by blending,
 * and 4 ticks on locomotion (idle/move/sprint/aim) for organic glide.
 */
public class KaguneGeoModel extends GeoModel<KaguneGeoModel.KaguneAnimatable> {
    public static final ResourceLocation MODEL =
            new ResourceLocation(KanekiMod.MODID, "geo/entity/rinkaku_kagune.geo.json");
    public static final ResourceLocation TEXTURE =
            new ResourceLocation(KanekiMod.MODID, "textures/entity/rinkaku_kagune.png");
    public static final ResourceLocation ANIMATIONS =
            new ResourceLocation(KanekiMod.MODID, "animations/entity/rinkaku_kagune.animation.json");

    private static final RawAnimation ANIM_IDLE = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation ANIM_ENRAGED_IDLE = RawAnimation.begin().thenLoop("enraged_idle");
    private static final RawAnimation ANIM_MOVE = RawAnimation.begin().thenLoop("move");
    private static final RawAnimation ANIM_SPRINT = RawAnimation.begin().thenLoop("sprint");
    private static final RawAnimation ANIM_EMERGE = RawAnimation.begin().thenPlay("emerge");
    private static final RawAnimation ANIM_RETRACT = RawAnimation.begin().thenPlayAndHold("retract");
    private static final RawAnimation ANIM_ATK_1 = RawAnimation.begin().thenPlay("attack_1");
    private static final RawAnimation ANIM_ATK_2 = RawAnimation.begin().thenPlay("attack_2");
    private static final RawAnimation ANIM_ATK_3 = RawAnimation.begin().thenPlay("attack_3");
    private static final RawAnimation ANIM_ATK_4 = RawAnimation.begin().thenPlay("attack_4");
    private static final RawAnimation ANIM_LEAP_AIM = RawAnimation.begin().thenLoop("leap_aim");
    private static final RawAnimation ANIM_LEAP_GRAPPLE = RawAnimation.begin().thenPlay("leap_grapple");
    private static final RawAnimation ANIM_LEAP_GRAB = RawAnimation.begin().thenPlay("leap_grab_attack");
    private static final RawAnimation ANIM_WHIP_SWEEP = RawAnimation.begin().thenPlay("whip_sweep");
    private static final RawAnimation ANIM_ENRAGED_TRANSFORM = RawAnimation.begin().thenPlay("enraged_transform");
    private static final RawAnimation ANIM_PASSIVE_BURST = RawAnimation.begin().thenPlay("passive_burst");

    @Override
    public ResourceLocation getModelResource(KaguneAnimatable animatable) {
        return MODEL;
    }

    @Override
    public ResourceLocation getTextureResource(KaguneAnimatable animatable) {
        return TEXTURE;
    }

    @Override
    public ResourceLocation getAnimationResource(KaguneAnimatable animatable) {
        return ANIMATIONS;
    }

    @Override
    public void setCustomAnimations(KaguneAnimatable animatable, long instanceId,
                                    AnimationState<KaguneAnimatable> animationState) {
        // 1. Overlapping smooth return of the previous striking tentacle back behind the back when rapid-clicking!
        if (animatable.prevStrikeState != null && animatable.prevStrikeFrac > 0.01F
                && animatable.prevStrikeState != animatable.state) {
            float decay = 0.5F - 0.5F * Mth.cos(animatable.prevStrikeFrac * Mth.PI);
            int[] prevTentacles = switch (animatable.prevStrikeState) {
                case LMB_COMBO_1 -> new int[]{2};
                case LMB_COMBO_2 -> new int[]{1};
                case LMB_COMBO_3 -> new int[]{4};
                case LMB_COMBO_4 -> new int[]{3, 4};
                default -> new int[0];
            };
            float[] uRx = {-26.0F, -32.0F, -34.0F, -30.0F, -18.0F, -6.0F};
            float[] lRy = {28.0F, 36.0F, 36.0F, 30.0F, 18.0F, 6.0F};
            for (int t : prevTentacles) {
                float side = (t == 1 || t == 3) ? 1.0F : -1.0F;
                boolean upper = (t == 1 || t == 2);
                for (int s = 1; s <= 6; s++) {
                    CoreGeoBone bone = getAnimationProcessor().getBone("tentacle_" + t + "_seg_" + s);
                    if (bone == null) continue;
                    if (upper) {
                        bone.setRotX(bone.getRotX() + uRx[s - 1] * decay * Mth.DEG_TO_RAD);
                    } else {
                        bone.setRotY(bone.getRotY() + side * lRy[s - 1] * decay * Mth.DEG_TO_RAD);
                    }
                }
            }
        }

        // 2. Slight peripheral splay during 1st-person forward strikes/aiming so center crosshair remains open
        if (animatable.isFirstPerson && (animatable.state.isActionPriority() || animatable.state == KaguneAnimState.LEAP_AIM)) {
            for (int t = 1; t <= 4; t++) {
                float side = (t == 1 || t == 3) ? 1.0F : -1.0F;
                CoreGeoBone bone = getAnimationProcessor().getBone("tentacle_" + t + "_seg_1");
                if (bone != null) {
                    bone.setRotY(bone.getRotY() - side * 5.0F * Mth.DEG_TO_RAD);
                }
            }
        }

        // 3. Steer tentacles accurately toward the aimed/targeted 3D point during LEAP_AIM, LEAP_GRAPPLE & LEAP_GRAB_ATTACK
        if (animatable.hasTarget && (animatable.state == KaguneAnimState.LEAP_AIM
                || animatable.state == KaguneAnimState.LEAP_GRAPPLE
                || animatable.state == KaguneAnimState.LEAP_GRAB_ATTACK)) {
            float env = animatable.state == KaguneAnimState.LEAP_AIM
                    ? 0.85F
                    : (float) Math.sin(Mth.clamp(animatable.animProgress, 0.0F, 1.0F) * Math.PI);
            if (env > 0.01F) {
                float pitchRad = Mth.clamp(animatable.targetPitchDeg, -42.0F, 42.0F) * Mth.DEG_TO_RAD * env * 0.60F;
                float yawRad = Mth.clamp(animatable.targetYawDeg, -45.0F, 45.0F) * Mth.DEG_TO_RAD * env * 0.50F;
                for (String name : new String[]{"tentacle_1_seg_1", "tentacle_2_seg_1"}) {
                    CoreGeoBone bone = getAnimationProcessor().getBone(name);
                    if (bone != null) {
                        bone.setRotX(bone.getRotX() + pitchRad);
                        bone.setRotY(bone.getRotY() + yawRad);
                    }
                }
            }
        }
    }

    public static final class KaguneAnimatable implements GeoAnimatable {
        public final int entityId;
        private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

        public double tick;
        public boolean kaguneActive;
        public boolean enragedActive;
        public KaguneAnimState state = KaguneAnimState.IDLE;
        public int actionSeq = 0;
        public int consumedSeq = 0;
        public float horizSpeed = 0.0F;
        public boolean sprinting = false;
        public boolean hasTarget = false;
        public float targetYawDeg = 0.0F;
        public float targetPitchDeg = 0.0F;
        public float animProgress = 0.0F;
        public boolean isFirstPerson = false;
        public KaguneAnimState prevStrikeState = null;
        public float prevStrikeFrac = 0.0F;

        public KaguneAnimatable(int entityId) {
            this.entityId = entityId;
        }

        @Override
        public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
            controllers.add(new AnimationController<>(this, "kagune", 1, state -> {
                boolean fastAction = this.state.isActionPriority();
                state.getController().setTransitionLength(fastAction ? 1 : 4);

                if (this.consumedSeq != this.actionSeq) {
                    this.consumedSeq = this.actionSeq;
                    state.getController().forceAnimationReset();
                    state.resetCurrentAnimation();
                }

                RawAnimation anim = switch (this.state) {
                    case RETRACT -> ANIM_RETRACT;
                    case DEPLOY -> ANIM_EMERGE;
                    case LMB_COMBO_1 -> ANIM_ATK_1;
                    case LMB_COMBO_2 -> ANIM_ATK_2;
                    case LMB_COMBO_3 -> ANIM_ATK_3;
                    case LMB_COMBO_4 -> ANIM_ATK_4;
                    case LEAP_AIM -> ANIM_LEAP_AIM;
                    case LEAP_GRAPPLE -> ANIM_LEAP_GRAPPLE;
                    case LEAP_GRAB_ATTACK -> ANIM_LEAP_GRAB;
                    case WHIP_SWEEP -> ANIM_WHIP_SWEEP;
                    case ENRAGED_TRANSFORM -> ANIM_ENRAGED_TRANSFORM;
                    case PASSIVE_BURST -> ANIM_PASSIVE_BURST;
                    default -> resolveLocomotion();
                };
                return state.setAndContinue(anim);
            }));
        }

        private RawAnimation resolveLocomotion() {
            if (this.sprinting || this.horizSpeed > 0.17F) {
                return ANIM_SPRINT;
            }
            if (this.horizSpeed > 0.02F) {
                return ANIM_MOVE;
            }
            return this.enragedActive ? ANIM_ENRAGED_IDLE : ANIM_IDLE;
        }

        @Override
        public AnimatableInstanceCache getAnimatableInstanceCache() {
            return this.cache;
        }

        @Override
        public double getTick(Object object) {
            return this.tick;
        }
    }
}
