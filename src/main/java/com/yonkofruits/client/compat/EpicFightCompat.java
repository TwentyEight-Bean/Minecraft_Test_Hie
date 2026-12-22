package com.yonkofruits.client.compat;

import com.gurafruit.capability.GuraDataProvider;
import com.gurafruit.capability.IGuraData;
import com.gurafruit.registry.GuraItems;
import com.hiefruit.capability.HieDataProvider;
import com.hiefruit.capability.IHieData;
import com.hiefruit.registry.HieItems;
import com.magufruit.capability.IMaguData;
import com.magufruit.capability.MaguDataProvider;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Tich hop Hoat Anh Khung Xuong Thuc Su cho Epic Fight 20.14.17 (Soft Dependency — 0 hard imports, 0% crash khi khong cai!):
 *  - Quet & cache toan bo StaticAnimation / AssetAccessor tu yesman.epicfight.gameasset.Animations 1 lan duy nhat luc init.
 *  - Tu dong phat animation chuan Epic Fight tren bo xuong Battle Mode cho toan bo M1, Z, X, C, G, V, R, F & Vu Khi cua Magu, Gura, Hie!
 *  - Giu tinh tuong thich 100% voi CustomPlayerModels & PlayerAnimator o Mining Mode (HumanoidModelMixin chi nhuong xuong khi Battle Mode ON).
 */
public final class EpicFightCompat {
    private static boolean initialized = false;
    private static boolean loaded = false;

    private static Class<?> playerPatchClass = null;
    private static Method getEntityPatchMethod = null;
    private static Method isBattleModeMethod = null;
    private static Method getAnimatorMethod = null;
    private static Method playAnimationMethod = null;

    // Cache ten field -> Object (StaticAnimation hoac AssetAccessor<StaticAnimation> trong Epic Fight 20.14.x)
    private static final Map<String, Object> ANIM_CACHE = new HashMap<>();
    // Theo doi trang thai chieu cuoi cung cua moi player de phat animation dung luc chuyen pha (khong spam moi tick!)
    private static final Map<Integer, String> LAST_PLAYED_STATE = new HashMap<>();

    private EpicFightCompat() {}

    public static void init() {
        if (initialized) return;
        initialized = true;
        loaded = ModList.get().isLoaded("epicfight");
        if (!loaded) return;

        try {
            Class<?> capsClass = Class.forName("yesman.epicfight.world.capabilities.EpicFightCapabilities");
            getEntityPatchMethod = capsClass.getMethod("getEntityPatch", Entity.class, Class.class);
            playerPatchClass = Class.forName("yesman.epicfight.world.capabilities.entitypatch.player.PlayerPatch");
            isBattleModeMethod = playerPatchClass.getMethod("isBattleMode");

            // Tim getAnimator() tren LivingEntityPatch (cha cua PlayerPatch)
            getAnimatorMethod = playerPatchClass.getMethod("getAnimator");

            // Quet toan bo StaticAnimation / AssetAccessor trong yesman.epicfight.gameasset.Animations
            Class<?> animsClass = Class.forName("yesman.epicfight.gameasset.Animations");
            for (Field f : animsClass.getFields()) {
                try {
                    Object val = f.get(null);
                    if (val != null) {
                        ANIM_CACHE.put(f.getName().toUpperCase(Locale.ROOT), val);
                    }
                } catch (Throwable ignored) {}
            }

            // Tim overload playAnimation(AssetAccessor/StaticAnimation, float) tren Animator
            Class<?> animatorClass = getAnimatorMethod.getReturnType();
            for (Method meth : animatorClass.getMethods()) {
                if (!meth.getName().equals("playAnimation")) continue;
                Class<?>[] params = meth.getParameterTypes();
                if (params.length == 2 && params[1] == float.class) {
                    if (!ANIM_CACHE.isEmpty()) {
                        Object sample = ANIM_CACHE.values().iterator().next();
                        if (params[0].isInstance(sample)) {
                            playAnimationMethod = meth;
                            break;
                        }
                    }
                    if (playAnimationMethod == null) {
                        playAnimationMethod = meth;
                    }
                }
            }
        } catch (Throwable ignored) {
            getEntityPatchMethod = null;
            isBattleModeMethod = null;
            playAnimationMethod = null;
        }
    }

    public static boolean isEpicFightLoaded() {
        if (!initialized) init();
        return loaded;
    }

    public static boolean isInBattleMode(Player player) {
        if (!isEpicFightLoaded() || player == null || getEntityPatchMethod == null || isBattleModeMethod == null || playerPatchClass == null) {
            return false;
        }
        try {
            Object patch = getEntityPatchMethod.invoke(null, player, playerPatchClass);
            if (patch != null) {
                return Boolean.TRUE.equals(isBattleModeMethod.invoke(patch));
            }
        } catch (Throwable ignored) {}
        return false;
    }

    public static void clearStateCache() {
        LAST_PLAYED_STATE.clear();
    }

    /**
     * Phat 1 hoat anh thuc su tren khung xuong Epic Fight (tim theo danh sach uu tien ten animation -> keyword fallback!).
     */
    public static boolean playSkillAnimation(Player player, float transitionTime, String... preferredNames) {
        if (!isInBattleMode(player) || getAnimatorMethod == null || playAnimationMethod == null || ANIM_CACHE.isEmpty()) {
            return false;
        }
        Object animObj = resolveAnimation(preferredNames);
        if (animObj == null) return false;
        try {
            Object patch = getEntityPatchMethod.invoke(null, player, playerPatchClass);
            if (patch == null) return false;
            Object animator = getAnimatorMethod.invoke(patch);
            if (animator == null) return false;
            if (playAnimationMethod.getParameterTypes()[0].isInstance(animObj)) {
                playAnimationMethod.invoke(animator, animObj, transitionTime);
                return true;
            }
        } catch (Throwable ignored) {}
        return false;
    }

    private static Object resolveAnimation(String... names) {
        // 1) Tim chinh xac ten field
        for (String name : names) {
            Object exact = ANIM_CACHE.get(name.toUpperCase(Locale.ROOT));
            if (exact != null) return exact;
        }
        // 2) Fallback tim theo tu khoa (ben vung qua moi ban cap nhat 20.14.x!)
        for (String name : names) {
            String key = name.toUpperCase(Locale.ROOT);
            for (Map.Entry<String, Object> e : ANIM_CACHE.entrySet()) {
                if (e.getKey().contains(key)) return e.getValue();
            }
        }
        return null;
    }

    /**
     * Theo doi trang thai ky nang cua tung Player moi client tick ->
     * Tu dong kich hoat dung hoat anh khung xuong Epic Fight cho ca 3 Trai (Magu, Gura, Hie) khi o Battle Mode!
     */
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

        // Anh xa chinh xac tung pha chieu -> bo animation chien dau cua Epic Fight 20.14.17!
        switch (stateKey) {
            // --- M1 COMBOS ---
            case "MAGU_M1_1", "GURA_M1_1", "HIE_M1_1" -> playSkillAnimation(player, 0.05F, "FIST_AUTO1", "SWORD_AUTO1");
            case "MAGU_M1_2", "GURA_M1_2", "HIE_M1_2" -> playSkillAnimation(player, 0.05F, "FIST_AUTO2", "SWORD_AUTO2");
            case "MAGU_M1_3", "GURA_M1_3", "HIE_M1_3" -> playSkillAnimation(player, 0.05F, "FIST_AUTO3", "SWORD_AUTO3");
            case "SABER_M1_1" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO1", "KATANA_AUTO1", "LONGSWORD_AUTO1");
            case "SABER_M1_2" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO2", "KATANA_AUTO2", "LONGSWORD_AUTO2");
            case "SABER_M1_3" -> playSkillAnimation(player, 0.05F, "TACHI_AUTO3", "KATANA_AUTO3", "SWEEPING_EDGE");
            case "BISENTO_M1_1" -> playSkillAnimation(player, 0.06F, "SPEAR_TWOHAND_AUTO1", "SPEAR_ONEHAND_AUTO", "LONGSWORD_AUTO1");
            case "BISENTO_M1_2" -> playSkillAnimation(player, 0.06F, "SPEAR_TWOHAND_AUTO2", "SWEEPING_EDGE", "LONGSWORD_AUTO2");
            case "BISENTO_M1_3" -> playSkillAnimation(player, 0.06F, "THE_GUILLOTINE", "SPEAR_TWOHAND_AIR_SLASH", "GREATSWORD_AUTO1");

            // --- SLOT 1 [Z]: CHARGE & PUNCH/BARRAGE ---
            case "MAGU_Z_CHARGE", "GURA_Z_CHARGE", "HIE_Z_CHARGE" ->
                    playSkillAnimation(player, 0.12F, "BIPED_CHARGE", "FIST_AIR_SLASH", "BIPED_HOLD_SPEAR");
            case "GURA_Z_STRIKE", "HIE_Z_BARRAGE" ->
                    playSkillAnimation(player, 0.06F, "FIST_DASH", "RUSHING_TEMPO1", "SPEAR_DASH");

            // --- SLOT 2 [X]: ERUPTION / RUPTURE / PHEASANT ---
            case "HIE_X_CAST" -> playSkillAnimation(player, 0.08F, "HEARTPIERCER", "SPEAR_DASH", "FIST_DASH");
            case "GURA_X_RUPTURE" -> playSkillAnimation(player, 0.06F, "METEOR_SLAM", "FIST_AUTO3", "BIPED_LANDING");

            // --- SLOT 3 [C]: HOUND / CLAMP / CAPSULE ---
            case "MAGU_C_CHARGE", "GURA_C_CLAMP" -> playSkillAnimation(player, 0.10F, "BIPED_HOLD_GREATSWORD", "FIST_DASH", "SWEEPING_EDGE");
            case "MAGU_C_BITE" -> playSkillAnimation(player, 0.05F, "FIST_AUTO3", "RUSHING_TEMPO3", "THE_GUILLOTINE");

            // --- SLOT 4 [G]: CONQUEROR'S HAKI ---
            case "MAGU_G_WINDUP", "GURA_G_WINDUP", "HIE_G_WINDUP" ->
                    playSkillAnimation(player, 0.10F, "THE_GUILLOTINE", "BIPED_HOLD_TACHI", "FIST_AUTO2");
            case "MAGU_G_STRIKE", "GURA_G_STRIKE", "HIE_G_STRIKE" ->
                    playSkillAnimation(player, 0.04F, "BLADE_RUSH_FINALE", "FIST_DASH", "SWEEPING_EDGE");

            // --- SLOT 5 [V]: METEOR / TSUNAMI / GLACIAL METEOR ---
            case "MAGU_V_STORM", "GURA_V_TSUNAMI", "HIE_V_GATHER" ->
                    playSkillAnimation(player, 0.12F, "BIPED_CAST_SPELL", "BIPED_HOLD_GREATSWORD", "BIPED_JUMP");
            case "HIE_V_THROW" ->
                    playSkillAnimation(player, 0.06F, "METEOR_SLAM", "THE_GUILLOTINE", "FIST_AIR_SLASH");

            // --- SLOT 6 [R]: ULTIMATES (PUNK HAZARD / SHIMA YURASHI / ICE AGE) ---
            case "MAGU_R_CAST", "GURA_R_LEAP", "HIE_R_CAST" ->
                    playSkillAnimation(player, 0.10F, "DEMOLITION_LEAP_CHARGING", "BIPED_KNEEL", "BIPED_CAST_SPELL");
            case "MAGU_R_PULL", "GURA_R_SLAM", "HIE_R_DRILL" ->
                    playSkillAnimation(player, 0.06F, "METEOR_SLAM", "DEMOLITION_LEAP", "THE_GUILLOTINE");

            // --- SLOT 7 [F]: MOBILITY (SURGE / SOVEREIGN'S LEAP / SLIPSTREAM) ---
            case "GURA_F_STOMP" -> playSkillAnimation(player, 0.05F, "DEMOLITION_LEAP", "BIPED_LANDING", "METEOR_SLAM");
            case "GURA_F_DIVE"  -> playSkillAnimation(player, 0.05F, "METEOR_SLAM", "FIST_AIR_SLASH", "SPEAR_TWOHAND_AIR_SLASH");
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
            if (m.getHoundPhase() >= 2) return "MAGU_C_BITE";
            if (m.getChargingSkill() == IMaguData.CHARGE_C) return "MAGU_C_CHARGE";
            if (m.getChargingSkill() == IMaguData.CHARGE_Z) return "MAGU_Z_CHARGE";
            if (m.getStormTicks() > 0 && m.getStormTicks() <= 20) return "MAGU_V_STORM";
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
            if (g.getTsunamiTicks() > 0 && g.getTsunamiTicks() <= 24) return "GURA_V_TSUNAMI";
            if (g.getRuptureAnimTicks() > 0) return "GURA_X_RUPTURE";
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
            if (h.getMeteorPhase() == 2) return "HIE_V_THROW";
            if (h.getMeteorPhase() == 1) return "HIE_V_GATHER";
            if (h.getGlovePhase() == 2) return "HIE_G_STRIKE";
            if (h.getGlovePhase() == 1) return "HIE_G_WINDUP";
            if (h.getPheasantTicks() > 0) return "HIE_X_CAST";
            if (h.getPartisanVolleyLeft() > 0) return "HIE_Z_BARRAGE";
            if (h.isChargingZ()) return "HIE_Z_CHARGE";
            if (h.isGlideActive()) return "HIE_F_GLIDE";
            if (h.getM1AnimTicks() >= 6) {
                boolean sab = p.getMainHandItem().is(HieItems.ICE_SABER.get());
                return (sab ? "SABER_M1_" : "HIE_M1_") + (1 + (h.getM1Combo() % 3));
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
