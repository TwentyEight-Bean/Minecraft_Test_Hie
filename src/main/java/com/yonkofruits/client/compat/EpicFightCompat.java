package com.yonkofruits.client.compat;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.registry.GuraItems;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.registry.HieItems;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import com.pikafruit.capability.IPikaData;
import com.pikafruit.capability.PikaDataProvider;
import com.pikafruit.registry.PikaItems;
import com.mojang.logging.LogUtils;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import org.slf4j.Logger;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Tich hop Hoat Anh Khung Xuong Chinh Xac Cho Epic Fight 20.14.17 (Forge 1.20.1 — Soft Dependency 100%):
 *  - Tach rieng tung try/catch cho EpicFightCapabilities, PlayerPatch, Battle-Mode check, getAnimator & playAnimation!
 *  - Quet day du cac method che do chien dau cua Epic Fight 20.14.17:
 *      1) isEpicFightMode() -> boolean
 *      2) isBattleMode()    -> boolean
 *      3) getPlayerMode()   -> PlayerMode enum (.name() chua "EPICFIGHT" hoac "BATTLE")
 *  - Khop chinh xac sampleAnimType = yesman.epicfight.api.animation.AnimationManager$AnimationAccessorImpl
 *    voi overload Animator.playAnimation(AssetAccessor/AnimationAccessor, float) & unwrap fallback!
 */
public final class EpicFightCompat {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final long WARN_RATE_LIMIT_MS = 5000L;

    private static boolean initialized = false;
    private static boolean loaded = false;
    private static boolean animCacheScannedLate = false;

    private static Class<?> playerPatchClass = null;
    private static Class<?> assetAccessorClass = null;
    private static Class<?> animationAccessorClass = null;
    private static Class<?> staticAnimationClass = null;

    private static Method getEntityPatchMethod = null;
    private static Method battleModeBoolMethod = null;   // isEpicFightMode() or isBattleMode()
    private static Method getPlayerModeMethod = null;    // getPlayerMode() -> enum
    private static Method getAnimatorMethod = null;
    private static Method getEntityStateMethod = null;
    private static Method stateAttackingMethod = null;
    private static Method playAnimationAccessorMethod = null;
    private static Method playAnimationStaticMethod = null;
    private static Method accessorGetMethod = null;

    private static final Map<String, Object> ANIM_CACHE = new HashMap<>();
    private static final Map<Integer, String> LAST_PLAYED_STATE = new HashMap<>();
    private static final Map<String, Long> LAST_WARN_TIME = new HashMap<>();

    private EpicFightCompat() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        loaded = ModList.get().isLoaded("epicfight");
        if (!loaded) {
            LOGGER.info("[YonkoFruits][EpicFight] Epic Fight not installed; using vanilla/mixin animations.");
            return;
        }

        // 1) EpicFightCapabilities.getEntityPatch(Entity, Class)
        try {
            Class<?> capsClass = Class.forName("yesman.epicfight.world.capabilities.EpicFightCapabilities");
            getEntityPatchMethod = capsClass.getMethod("getEntityPatch", Entity.class, Class.class);
        } catch (Throwable t) {
            LOGGER.warn("[YonkoFruits][EpicFight] Failed to resolve EpicFightCapabilities.getEntityPatch", t);
        }

        // 2) PlayerPatch class (isolated!)
        try {
            playerPatchClass = Class.forName("yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch");
        } catch (Throwable t) {
            LOGGER.warn("[YonkoFruits][EpicFight] Failed to resolve PlayerPatch class", t);
        }

        // 3) Battle-Mode check method on PlayerPatch (isolated! Supports Epic Fight 20.14.17 isEpicFightMode / getPlayerMode / isBattleMode!)
        if (playerPatchClass != null) {
            try {
                battleModeBoolMethod = findNoArgMethod(playerPatchClass, "isEpicFightMode", "isBattleMode", "isCombatMode");
                if (battleModeBoolMethod == null) {
                    getPlayerModeMethod = findNoArgMethod(playerPatchClass, "getPlayerMode", "getMode");
                }
                if (battleModeBoolMethod == null && getPlayerModeMethod == null) {
                    StringBuilder modeCandidates = new StringBuilder();
                    for (Method m : playerPatchClass.getMethods()) {
                        String ln = m.getName().toLowerCase(Locale.ROOT);
                        if (m.getParameterCount() == 0 && (ln.contains("mode") || ln.contains("battle") || ln.contains("epicfight") || ln.contains("mining"))) {
                            modeCandidates.append(m.getName()).append("()->").append(m.getReturnType().getSimpleName()).append("; ");
                        }
                    }
                    LOGGER.warn("[YonkoFruits][EpicFight] Could not find battle-mode method on PlayerPatch. Candidates found: {}", modeCandidates.toString());
                }
            } catch (Throwable t) {
                LOGGER.warn("[YonkoFruits][EpicFight] Error scanning battle-mode methods on PlayerPatch", t);
            }
        }

        // 4) getAnimator() on PlayerPatch / LivingEntityPatch (SEPARATE try/catch so mode lookup NEVER blocks it!)
        if (playerPatchClass != null) {
            try {
                getAnimatorMethod = findNoArgMethod(playerPatchClass, "getAnimator", "getClientAnimator");
                getEntityStateMethod = findNoArgMethod(playerPatchClass, "getEntityState");
                if (getEntityStateMethod != null) {
                    stateAttackingMethod = findNoArgMethod(getEntityStateMethod.getReturnType(), "attacking", "inaction");
                }
                if (getAnimatorMethod == null) {
                    LOGGER.warn("[YonkoFruits][EpicFight] getAnimator() not found on PlayerPatch!");
                }
            } catch (Throwable t) {
                LOGGER.warn("[YonkoFruits][EpicFight] Failed to resolve PlayerPatch.getAnimator()", t);
            }
        }

        // 5) Resolve AssetAccessor / AnimationAccessor / StaticAnimation classes (each isolated!)
        try {
            assetAccessorClass = Class.forName("yesman.epicfight.api.asset.AssetAccessor");
            accessorGetMethod = assetAccessorClass.getMethod("get");
        } catch (Throwable t) {
            LOGGER.warn("[YonkoFruits][EpicFight] AssetAccessor class lookup note: {}", t.toString());
        }
        try {
            animationAccessorClass = Class.forName("yesman.epicfight.api.animation.AnimationManager$AnimationAccessor");
            if (accessorGetMethod == null) {
                accessorGetMethod = animationAccessorClass.getMethod("get");
            }
        } catch (Throwable t) {
            LOGGER.warn("[YonkoFruits][EpicFight] AnimationManager$AnimationAccessor lookup note: {}", t.toString());
        }
        try {
            staticAnimationClass = Class.forName("yesman.epicfight.api.animation.types.StaticAnimation");
        } catch (Throwable t) {
            LOGGER.warn("[YonkoFruits][EpicFight] StaticAnimation class lookup note: {}", t.toString());
        }

        // 6) Scan yesman.epicfight.gameasset.Animations
        scanAnimationsClass();

        // 7) Resolve playAnimation(..., float) on Animator / ClientAnimator using ACTUAL sampleAnimType from ANIM_CACHE!
        Object sampleAnim = ANIM_CACHE.isEmpty() ? null : ANIM_CACHE.values().iterator().next();
        if (getAnimatorMethod != null) {
            resolveAnimatorPlayMethods(getAnimatorMethod.getReturnType(), sampleAnim);
        }
        if (playAnimationAccessorMethod == null && playAnimationStaticMethod == null) {
            try {
                Class<?> clientAnimator = Class.forName("yesman.epicfight.api.client.animation.ClientAnimator");
                resolveAnimatorPlayMethods(clientAnimator, sampleAnim);
            } catch (Throwable t) {
                LOGGER.warn("[YonkoFruits][EpicFight] Failed inspecting ClientAnimator.playAnimation", t);
            }
        }
        if (playAnimationAccessorMethod == null && playAnimationStaticMethod == null) {
            try {
                Class<?> baseAnimator = Class.forName("yesman.epicfight.api.animation.Animator");
                resolveAnimatorPlayMethods(baseAnimator, sampleAnim);
            } catch (Throwable t) {
                LOGGER.warn("[YonkoFruits][EpicFight] Failed inspecting Animator.playAnimation", t);
            }
        }

        String sampleType = sampleAnim == null ? "NONE" : sampleAnim.getClass().getName();
        String modeMethodStr = battleModeBoolMethod != null ? formatMethod(battleModeBoolMethod) : formatMethod(getPlayerModeMethod);
        LOGGER.info(
                "[YonkoFruits][EpicFight] Init summary: loaded={}, playerPatchFound={}, battleModeMethod={}, getAnimatorMethod={}, animCacheSize={}, sampleAnimType={}, playAnimAccessor={}, playAnimStatic={}",
                loaded,
                playerPatchClass != null && getEntityPatchMethod != null,
                modeMethodStr,
                formatMethod(getAnimatorMethod),
                ANIM_CACHE.size(),
                sampleType,
                formatMethod(playAnimationAccessorMethod),
                formatMethod(playAnimationStaticMethod)
        );
    }

    private static Method findNoArgMethod(Class<?> cls, String... names) {
        for (String name : names) {
            try {
                return cls.getMethod(name);
            } catch (NoSuchMethodException ignored) {}
        }
        return null;
    }

    private static void scanAnimationsClass() {
        ANIM_CACHE.clear();
        try {
            Class<?> animsClass = Class.forName("yesman.epicfight.gameasset.Animations");
            for (Field f : animsClass.getFields()) {
                if (!Modifier.isStatic(f.getModifiers())) continue;
                try {
                    Object val = f.get(null);
                    if (val == null) continue;
                    boolean isAcc = (assetAccessorClass != null && assetAccessorClass.isInstance(val))
                            || (animationAccessorClass != null && animationAccessorClass.isInstance(val));
                    boolean isStatic = staticAnimationClass != null && staticAnimationClass.isInstance(val);
                    if (isAcc || isStatic || val.getClass().getName().toLowerCase(Locale.ROOT).contains("anim")) {
                        ANIM_CACHE.put(f.getName().toUpperCase(Locale.ROOT), val);
                    }
                } catch (Throwable t) {
                    warnRateLimited("scan_field_" + f.getName(),
                            "[YonkoFruits][EpicFight] Failed reading Animations." + f.getName() + ": " + t);
                }
            }
        } catch (Throwable t) {
            LOGGER.warn("[YonkoFruits][EpicFight] Failed scanning yesman.epicfight.gameasset.Animations", t);
        }
    }

    private static void resolveAnimatorPlayMethods(Class<?> animatorClass, Object sampleAnim) {
        if (animatorClass == null) return;
        StringBuilder foundSignatures = new StringBuilder();
        for (Method meth : animatorClass.getMethods()) {
            if (!meth.getName().equals("playAnimation")) continue;
            Class<?>[] params = meth.getParameterTypes();
            foundSignatures.append(formatMethod(meth)).append("; ");
            if (params.length != 2 || params[1] != float.class) continue;

            // Direct match against actual runtime AnimationAccessorImpl / AssetAccessor!
            if (sampleAnim != null && params[0].isInstance(sampleAnim)) {
                playAnimationAccessorMethod = meth;
                continue;
            }
            if ((assetAccessorClass != null && params[0].isAssignableFrom(assetAccessorClass))
                    || (animationAccessorClass != null && params[0].isAssignableFrom(animationAccessorClass))
                    || params[0].getSimpleName().contains("Accessor")) {
                if (playAnimationAccessorMethod == null) playAnimationAccessorMethod = meth;
            } else if ((staticAnimationClass != null && params[0].isAssignableFrom(staticAnimationClass))
                    || params[0].getSimpleName().contains("Animation")) {
                if (playAnimationStaticMethod == null) playAnimationStaticMethod = meth;
            }
        }
        if (playAnimationAccessorMethod == null && playAnimationStaticMethod == null) {
            LOGGER.warn("[YonkoFruits][EpicFight] No 2-arg playAnimation(..., float) matched on {}. Found: {}",
                    animatorClass.getName(), foundSignatures.toString());
        }
    }

    private static String formatMethod(Method m) {
        if (m == null) return "NULL";
        return m.getDeclaringClass().getSimpleName() + "." + m.getName() + "("
                + Arrays.stream(m.getParameterTypes()).map(Class::getSimpleName).reduce((a, b) -> a + ", " + b).orElse("")
                + ")";
    }

    private static void warnRateLimited(String key, String message) {
        long now = System.currentTimeMillis();
        Long prev = LAST_WARN_TIME.get(key);
        if (prev == null || (now - prev) >= WARN_RATE_LIMIT_MS) {
            LAST_WARN_TIME.put(key, now);
            LOGGER.warn(message);
        }
    }

    public static boolean isEpicFightLoaded() {
        if (!initialized) init();
        return loaded;
    }

    public static boolean isInBattleMode(Player player) {
        if (!isEpicFightLoaded() || player == null || getEntityPatchMethod == null || playerPatchClass == null) {
            return false;
        }
        if (battleModeBoolMethod == null && getPlayerModeMethod == null) {
            return false;
        }
        try {
            Object patch = getEntityPatchMethod.invoke(null, player, playerPatchClass);
            if (patch == null) return false;
            if (battleModeBoolMethod != null) {
                return Boolean.TRUE.equals(battleModeBoolMethod.invoke(patch));
            }
            if (getPlayerModeMethod != null) {
                Object modeObj = getPlayerModeMethod.invoke(patch);
                if (modeObj != null) {
                    String name = modeObj.toString().toUpperCase(Locale.ROOT);
                    return name.contains("EPICFIGHT") || name.contains("BATTLE") || name.contains("COMBAT");
                }
            }
        } catch (Throwable t) {
            warnRateLimited("battle_mode_err", "[YonkoFruits][EpicFight] isInBattleMode reflection error: " + t);
        }
        return false;
    }

    /** Kiem tra nhan vat co dang vung don danh trong Battle Mode cua Epic Fight khong (de gan Gang Tay Dung Nham bam tay!). */
    public static boolean isAttacking(Player player) {
        if (player == null) return false;
        if (player.attackAnim > 0.04F) return true;
        if (!isInBattleMode(player) || getEntityStateMethod == null || stateAttackingMethod == null) return false;
        try {
            Object patch = getEntityPatchMethod.invoke(null, player, playerPatchClass);
            if (patch == null) return false;
            Object st = getEntityStateMethod.invoke(patch);
            if (st != null) return Boolean.TRUE.equals(stateAttackingMethod.invoke(st));
        } catch (Throwable ignored) {}
        return false;
    }

    public static void clearStateCache() {
        LAST_PLAYED_STATE.clear();
    }

    public static boolean playSkillAnimation(Player player, float transitionTime, String... preferredNames) {
        if (!isInBattleMode(player) || getAnimatorMethod == null) {
            return false;
        }
        if (ANIM_CACHE.isEmpty() && !animCacheScannedLate) {
            animCacheScannedLate = true;
            scanAnimationsClass();
            Object sample = ANIM_CACHE.isEmpty() ? null : ANIM_CACHE.values().iterator().next();
            if (playAnimationAccessorMethod == null && playAnimationStaticMethod == null) {
                resolveAnimatorPlayMethods(getAnimatorMethod.getReturnType(), sample);
            }
            LOGGER.info("[YonkoFruits][EpicFight] Late scan complete: animCacheSize={}, playAnimAccessor={}, playAnimStatic={}",
                    ANIM_CACHE.size(), formatMethod(playAnimationAccessorMethod), formatMethod(playAnimationStaticMethod));
        }
        if (playAnimationAccessorMethod == null && playAnimationStaticMethod == null) {
            warnRateLimited("no_play_method", "[YonkoFruits][EpicFight] Cannot play animation: no playAnimation method resolved.");
            return false;
        }

        Object animObj = resolveAnimation(preferredNames);
        if (animObj == null) {
            warnRateLimited("missing_anim_" + String.join("_", preferredNames),
                    "[YonkoFruits][EpicFight] Animation not found in ANIM_CACHE (size=" + ANIM_CACHE.size()
                            + ") for candidates=" + Arrays.toString(preferredNames));
            return false;
        }

        try {
            Object patch = getEntityPatchMethod.invoke(null, player, playerPatchClass);
            if (patch == null) return false;
            Object animator = getAnimatorMethod.invoke(patch);
            if (animator == null) return false;

            if (playAnimationAccessorMethod != null && playAnimationAccessorMethod.getParameterTypes()[0].isInstance(animObj)) {
                playAnimationAccessorMethod.invoke(animator, animObj, transitionTime);
                return true;
            }
            if (playAnimationStaticMethod != null && playAnimationStaticMethod.getParameterTypes()[0].isInstance(animObj)) {
                playAnimationStaticMethod.invoke(animator, animObj, transitionTime);
                return true;
            }
            if (playAnimationStaticMethod != null && accessorGetMethod != null) {
                Object unwrapped = accessorGetMethod.invoke(animObj);
                if (unwrapped != null && playAnimationStaticMethod.getParameterTypes()[0].isInstance(unwrapped)) {
                    playAnimationStaticMethod.invoke(animator, unwrapped, transitionTime);
                    return true;
                }
            }

            warnRateLimited("type_mismatch_" + animObj.getClass().getSimpleName(),
                    "[YonkoFruits][EpicFight] playAnimation parameter mismatch: animObj=" + animObj.getClass().getName()
                            + ", animator=" + animator.getClass().getName()
                            + ", accessorMethod=" + formatMethod(playAnimationAccessorMethod)
                            + ", staticMethod=" + formatMethod(playAnimationStaticMethod));
        } catch (Throwable t) {
            warnRateLimited("invoke_fail_" + (preferredNames.length > 0 ? preferredNames[0] : "unknown"),
                    "[YonkoFruits][EpicFight] playAnimation failed for " + Arrays.toString(preferredNames) + ": " + t);
        }
        return false;
    }

    private static Object resolveAnimation(String... names) {
        for (String name : names) {
            Object exact = ANIM_CACHE.get(name.toUpperCase(Locale.ROOT));
            if (exact != null) return exact;
        }
        for (String name : names) {
            String key = name.toUpperCase(Locale.ROOT);
            for (Map.Entry<String, Object> e : ANIM_CACHE.entrySet()) {
                if (e.getKey().contains(key)) return e.getValue();
            }
        }
        return null;
    }

    public static void tickPlayerBattleAnimations(Player player) {
        if (!isInBattleMode(player)) {
            LAST_PLAYED_STATE.remove(player.getId());
            return;
        }

        String stateKey = computeActiveSkillState(player);
        String prev = LAST_PLAYED_STATE.getOrDefault(player.getId(), "IDLE");
        if (stateKey.equals(prev)) return;
        LAST_PLAYED_STATE.put(player.getId(), stateKey);
        if (stateKey.equals("IDLE")) return;

        switch (stateKey) {
            case "MAGU_M1_1", "GURA_M1_1", "HIE_M1_1" -> playSkillAnimation(player, 0.05F, "FIST_AUTO1", "SWORD_AUTO1");
            case "MAGU_M1_2", "GURA_M1_2", "HIE_M1_2" -> playSkillAnimation(player, 0.05F, "FIST_AUTO2", "SWORD_AUTO2");
            case "MAGU_M1_3", "GURA_M1_3", "HIE_M1_3" -> playSkillAnimation(player, 0.05F, "FIST_AUTO3", "SWORD_AUTO3");
            case "SABER_M1_1" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO1", "UCHIGATANA_AUTO1", "LONGSWORD_AUTO1");
            case "SABER_M1_2" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO2", "UCHIGATANA_AUTO2", "LONGSWORD_AUTO2");
            case "SABER_M1_3" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO3", "UCHIGATANA_AUTO3", "SWEEPING_EDGE");
            case "BISENTO_M1_1" -> playSkillAnimation(player, 0.06F, "SPEAR_TWOHAND_AUTO1", "SPEAR_ONEHAND_AUTO", "LONGSWORD_AUTO1");
            case "BISENTO_M1_2" -> playSkillAnimation(player, 0.06F, "SPEAR_TWOHAND_AUTO2", "SWEEPING_EDGE", "LONGSWORD_AUTO2");
            case "BISENTO_M1_3" -> playSkillAnimation(player, 0.06F, "THE_GUILLOTINE", "SPEAR_TWOHAND_AIR_SLASH", "GREATSWORD_AUTO1");

            case "MAGU_Z_CHARGE", "GURA_Z_CHARGE", "HIE_Z_CHARGE" ->
                    playSkillAnimation(player, 0.12F, "BIPED_CHARGE", "FIST_AIR_SLASH", "BIPED_HOLD_SPEAR");
            // Cac chieu ban/phong tam xa CHI dung animation tai cho (KHONG dung *_DASH / METEOR_SLAM / DEMOLITION_LEAP de tranh lao vao dich!)
            case "GURA_Z_STRIKE", "HIE_Z_BARRAGE" ->
                    playSkillAnimation(player, 0.06F, "FIST_AUTO1", "FIST_AUTO2", "SWORD_AUTO1");

            case "MAGU_X_STOMP", "GURA_X_STOMP", "HIE_C_STOMP" ->
                    playSkillAnimation(player, 0.05F, "BIPED_LANDING", "BIPED_KNEEL", "FIST_AUTO3");
            case "HIE_X_CAST" ->
                    playSkillAnimation(player, 0.08F, "BIPED_CAST_SPELL", "SPEAR_ONEHAND_AUTO", "FIST_AUTO2");

            case "MAGU_C_CHARGE", "GURA_C_CLAMP" ->
                    playSkillAnimation(player, 0.08F, "BIPED_CHARGE", "FIST_AUTO2", "BIPED_HOLD_GREATSWORD");
            case "MAGU_C_TAP" ->
                    playSkillAnimation(player, 0.04F, "FIST_AUTO3", "FIST_AUTO1", "SWORD_AUTO1");
            case "MAGU_C_LUNGE" ->
                    playSkillAnimation(player, 0.04F, "FIST_DASH", "HEARTPIERCER", "SPEAR_DASH");
            case "MAGU_C_DRAG" -> playSkillAnimation(player, 0.05F, "RUSHING_TEMPO2", "FIST_AUTO2", "SWEEPING_EDGE");
            case "MAGU_C_BITE" -> playSkillAnimation(player, 0.04F, "THE_GUILLOTINE", "FIST_AUTO3", "RUSHING_TEMPO3");

            case "MAGU_G_WINDUP", "GURA_G_WINDUP", "HIE_G_WINDUP" ->
                    playSkillAnimation(player, 0.10F, "THE_GUILLOTINE", "BIPED_HOLD_TACHI", "FIST_AUTO2");
            case "MAGU_G_STRIKE", "GURA_G_STRIKE", "HIE_G_STRIKE" ->
                    playSkillAnimation(player, 0.04F, "BLADE_RUSH_FINALE", "FIST_DASH", "SWEEPING_EDGE");

            case "MAGU_V_PUNCH_0" -> playSkillAnimation(player, 0.04F, "FIST_AIR_SLASH", "FIST_AUTO1", "SWORD_AUTO1");
            case "MAGU_V_PUNCH_1" -> playSkillAnimation(player, 0.04F, "FIST_AUTO2", "RUSHING_TEMPO1", "SWORD_AUTO2");
            case "MAGU_V_PUNCH_2" -> playSkillAnimation(player, 0.04F, "FIST_AUTO3", "FIST_DASH", "SWORD_AUTO3");
            case "MAGU_V_PUNCH_3" -> playSkillAnimation(player, 0.04F, "FIST_AIR_SLASH", "RUSHING_TEMPO2", "SWEEPING_EDGE");

            case "GURA_V_WINDUP", "HIE_V_GATHER" ->
                    playSkillAnimation(player, 0.10F, "BIPED_CHARGE", "BIPED_CAST_SPELL", "BIPED_HOLD_GREATSWORD");
            case "GURA_V_STRIKE" ->
                    playSkillAnimation(player, 0.04F, "SWEEPING_EDGE", "BLADE_RUSH_FINALE", "FIST_DASH");
            // FIX CHIEU 5 HIE: Dung animation NEM TAM XA TAI CHO (tuyet doi KHONG dung METEOR_SLAM hay DEMOLITION_LEAP -> het lao vao dich!)
            case "HIE_V_APEX_HOLD" ->
                    playSkillAnimation(player, 0.06F, "BIPED_CHARGE", "BIPED_CAST_SPELL", "BIPED_HOLD_GREATSWORD");
            case "HIE_V_QUICK_THROW", "HIE_V_POWER_THROW" ->
                    playSkillAnimation(player, 0.04F, "BIPED_THROW_TRIDENT", "BIPED_MOB_THROW", "SWORD_AUTO1", "FIST_AUTO1");

            case "MAGU_R_CAST", "GURA_R_LEAP", "HIE_R_CAST" ->
                    playSkillAnimation(player, 0.10F, "BIPED_CAST_SPELL", "BIPED_KNEEL", "BIPED_CHARGE");
            case "MAGU_R_PULL", "HIE_R_DRILL" ->
                    playSkillAnimation(player, 0.06F, "BIPED_CAST_SPELL", "SWORD_AUTO3", "FIST_AUTO3");
            case "GURA_R_SLAM" ->
                    playSkillAnimation(player, 0.06F, "METEOR_SLAM", "THE_GUILLOTINE");

            case "GURA_F_STOMP" -> playSkillAnimation(player, 0.05F, "DEMOLITION_LEAP", "BIPED_LANDING", "METEOR_SLAM");
            case "GURA_F_DIVE"  -> playSkillAnimation(player, 0.05F, "METEOR_SLAM", "FIST_AIR_SLASH", "SPEAR_TWOHAND_AIR_SLASH");
            case "PIKA_Z_CHARGE", "PIKA_Z_SWEEP" ->
                    playSkillAnimation(player, 0.06F, "BIPED_CROSSBOW_AIM", "BIPED_BOW_AIM", "BIPED_TRIDENT_AIM", "BIPED_HOLD_SPEAR");
            case "PIKA_G_FLASH", "PIKA_V_BARRAGE", "PIKA_B_TENRAI" ->
                    playSkillAnimation(player, 0.09F, "BIPED_TRIDENT_AIM", "BIPED_HOLD_SPEAR", "BIPED_HOLD_TACHI");
            case "PIKA_F_HOVER" ->
                    playSkillAnimation(player, 0.06F, "BIPED_IDLE", "BIPED_HOLD_SPEAR");
            case "PIKA_X_KICK", "PIKA_C_ZIP" ->
                    playSkillAnimation(player, 0.04F, "FIST_DASH", "SWEEPING_EDGE", "FIST_AUTO3");
            case "PIKA_SWORD_1" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO1", "UCHIGATANA_AUTO1", "LONGSWORD_AUTO1");
            case "PIKA_SWORD_2" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO2", "UCHIGATANA_AUTO2", "LONGSWORD_AUTO2");
            case "PIKA_SWORD_3" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO3", "UCHIGATANA_AUTO3", "SWEEPING_EDGE");
            case "MAGU_F_SURGE", "HIE_F_GLIDE" -> playSkillAnimation(player, 0.12F, "BIPED_FLYING", "BIPED_RUN", "BIPED_FALL");
            default -> {}
        }
    }

    private static String computeActiveSkillState(Player p) {
        IMaguData m = p.getCapability(MaguDataProvider.MAGU_DATA).resolve().orElse(null);
        if (m != null && m.hasFruit()) {
            if (m.getDomainPullTicks() > 0) return "MAGU_R_PULL";
            if (m.getDomainCastTicks() > 0) return "MAGU_R_CAST";
            if (m.getMeigoPhase() == 2) return "MAGU_G_STRIKE";
            if (m.getMeigoPhase() == 1) return "MAGU_G_WINDUP";
            if (m.getHoundPhase() == 3) return "MAGU_C_BITE";
            if (m.getHoundPhase() == 2) return "MAGU_C_DRAG";
            if (m.getHoundPhase() == 1) return "MAGU_C_LUNGE";
            if (m.getHoundTapAnimTicks() >= 9) return "MAGU_C_TAP";
            if (m.getChargingSkill() == IMaguData.CHARGE_C) return "MAGU_C_CHARGE";
            if (m.getChargingSkill() == IMaguData.CHARGE_Z) return "MAGU_Z_CHARGE";
            if (m.getEruptionTicks() >= 6 && m.getEruptionTicks() <= 12) return "MAGU_X_STOMP";
            if (m.getStormTicks() > 0 && m.getStormTicks() <= 24) return "MAGU_V_PUNCH_" + (((m.getStormTicks() - 1) / 6) % 4);
            if (m.isSurgeActive()) return "MAGU_F_SURGE";
            if (m.getCdM1() >= 7) return "MAGU_M1_" + (1 + (m.getM1Combo() % 3));
        }

        IGuraData g = p.getCapability(GuraDataProvider.GURA_DATA).resolve().orElse(null);
        if (g != null && g.hasFruit()) {
            if (g.getShimaPhase() == 3) return "GURA_R_SLAM";
            if (g.getShimaPhase() == 1 || g.getShimaPhase() == 2) return "GURA_R_LEAP";
            if (g.getFState() == IGuraData.F_STOMP_WINDUP) return "GURA_F_STOMP";
            if (g.getFState() == IGuraData.F_SLAM_DIVE) return "GURA_F_DIVE";
            if (g.getMeidoPhase() == 2) return "GURA_G_STRIKE";
            if (g.getMeidoPhase() == 1) return "GURA_G_WINDUP";
            if (g.getClampPhase() > 0) return "GURA_C_CLAMP";
            if (g.getTsunamiTicks() >= 18 && g.getTsunamiTicks() <= 35) return "GURA_V_STRIKE";
            if (g.getTsunamiTicks() > 0 && g.getTsunamiTicks() < 18) return "GURA_V_WINDUP";
            if (g.getFaultlineTicks() >= 6 && g.getFaultlineTicks() <= 14) return "GURA_X_STOMP";
            if (g.getKaishinTicks() > 0) return "GURA_Z_STRIKE";
            if (g.isChargingZ()) return "GURA_Z_CHARGE";
            if (g.getM1AnimTicks() >= 7) {
                boolean bis = p.getMainHandItem().is(GuraItems.MURAKUMOGIRI.get());
                return (bis ? "BISENTO_M1_" : "GURA_M1_") + (1 + (g.getM1Combo() % 3));
            }
        }

        IHieData h = p.getCapability(HieDataProvider.HIE_DATA).resolve().orElse(null);
        if (h != null && h.hasFruit()) {
            if (h.getIceAgeCollapseTicks() > 0) return "HIE_R_DRILL";
            if (h.getIceAgeCastTicks() > 0) return "HIE_R_CAST";
            if (h.getMeteorPhase() == 2) {
                boolean full = com.hiefruit.skill.HieSkillManager.isMeteorFullCharge(h.getMeteorChargeRatio());
                int throwTick = com.hiefruit.skill.HieSkillManager.getMeteorThrowTick(h.getMeteorChargeRatio());
                int mt = h.getMeteorTicks();
                if (mt >= throwTick - 1) return full ? "HIE_V_POWER_THROW" : "HIE_V_QUICK_THROW";
                if (full && mt >= com.hiefruit.skill.HieSkillManager.METEOR_HOVER_START) return "HIE_V_APEX_HOLD";
                return "IDLE";
            }
            if (h.getMeteorPhase() == 1) return "HIE_V_GATHER";
            if (h.getGlovePhase() == 2) return "HIE_G_STRIKE";
            if (h.getGlovePhase() == 1) return "HIE_G_WINDUP";
            if (h.getCapsuleAnimTicks() >= 6 && h.getCapsuleAnimTicks() <= 12) return "HIE_C_STOMP";
            if (h.getPheasantTicks() > 0) return "HIE_X_CAST";
            if (h.getPartisanVolleyLeft() > 0) return "HIE_Z_BARRAGE";
            if (h.isChargingZ()) return "HIE_Z_CHARGE";
            if (h.isGlideActive()) return "HIE_F_GLIDE";
            if (h.getM1AnimTicks() >= 6) {
                boolean sab = p.getMainHandItem().is(HieItems.ICE_SABER.get());
                return (sab ? "SABER_M1_" : "HIE_M1_") + (1 + (h.getM1Combo() % 3));
            }
        }
        IPikaData pk = p.getCapability(PikaDataProvider.PIKA_DATA).resolve().orElse(null);
        if (pk != null && pk.hasFruit()) {
            if (pk.getBPhase() > 0) return "PIKA_B_TENRAI";
            if (pk.getSweepTicks() > 0) return "PIKA_Z_SWEEP";
            if (pk.getCPhase() > 0) return "PIKA_C_ZIP";
            if (pk.getXPhase() == 2) return "PIKA_X_KICK";
            if (pk.getGPhase() > 0) return "PIKA_G_FLASH";
            if (pk.getVTicks() > 0) return "PIKA_V_BARRAGE";
            if (pk.isChargingZ()) return "PIKA_Z_CHARGE";
            if (pk.getFAirHoverTicks() > 0) return "PIKA_F_HOVER";
            if (pk.getM1AnimTicks() >= 6) {
                boolean sw = p.getMainHandItem().is(PikaItems.AMA_NO_MURAKUMO.get());
                return (sw ? "PIKA_SWORD_" : "HIE_M1_") + (1 + (pk.getM1Combo() % 3));
            }
        }
        return "IDLE";
    }

    public static Vec3 resolveHandAnchor(Player player, float partialTick, boolean rightHand, double forwardOffset) {
        Vec3 pos = player.getPosition(partialTick);
        Vec3 look = player.getViewVector(partialTick).normalize();
        Vec3 rawRight = look.cross(new Vec3(0, 1, 0));
        Vec3 right = rawRight.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : rawRight.normalize();
        double side = rightHand ? 0.50 : -0.50;
        double yOff = isInBattleMode(player) ? (player.getEyeHeight() - 0.34) : (player.getEyeHeight() - 0.24);
        return pos.add(0, yOff, 0).add(right.scale(side)).add(look.scale(forwardOffset));
    }
}
