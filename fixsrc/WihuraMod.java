package pl.wihura;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.BlockItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.entity.effect.StatusEffects;
import org.lwjgl.glfw.GLFW;

public class WihuraMod implements ClientModInitializer {
    private static boolean addedNightVision;
    private static Integer fovBeforeZoom;
    private static boolean sprintHeld;
    private static boolean menuWasDown;

    @Override
    public void onInitializeClient() {
        Config.load();
        KeyBinding menu = register("key.wihura.menu", GLFW.GLFW_KEY_RIGHT_SHIFT);
        KeyBinding zoom = register("key.wihura.zoom", GLFW.GLFW_KEY_C);

        HudRenderCallback.EVENT.register((context, tickCounter) -> Hud.render(context));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            boolean menuDown = menu.isPressed()
                    || GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
            if (menuDown && !menuWasDown && mc.currentScreen == null) {
                mc.setScreen(new MenuScreen());
            }
            menuWasDown = menuDown;

            zoom(mc, Feature.ZOOM.on && zoom.isPressed() && mc.currentScreen == null);
            sprint(mc);
            fastPlace(mc);
            fullbright(mc);
            if (Feature.NO_WEATHER.on && mc.world != null) {
                mc.world.setRainGradient(0);
                mc.world.setThunderGradient(0);
            }
        });
    }

    private static KeyBinding register(String id, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(id, InputUtil.Type.KEYSYM, key, "key.categories.wihura"));
    }

    // Powtarza standardową interakcję Minecrafta podczas trzymania PPM.
    // Serwer nadal decyduje, czy i jak szybko zaakceptuje stawianie.
    private static void fastPlace(MinecraftClient mc) {
        if (!Feature.FAST_PLACE.on || mc.player == null || mc.world == null
                || mc.interactionManager == null || mc.currentScreen != null
                || !mc.options.useKey.isPressed() || mc.player.isUsingItem()) return;

        Hand hand;
        if (mc.player.getMainHandStack().getItem() instanceof BlockItem) {
            hand = Hand.MAIN_HAND;
        } else if (mc.player.getOffHandStack().getItem() instanceof BlockItem) {
            hand = Hand.OFF_HAND;
        } else {
            return;
        }

        if (mc.crosshairTarget instanceof BlockHitResult hit) {
            var result = mc.interactionManager.interactBlock(mc.player, hand, hit);
            if (result.isAccepted()) mc.player.swingHand(hand);
        }
    }

    private static void zoom(MinecraftClient mc, boolean active) {
        if (active && fovBeforeZoom == null) {
            fovBeforeZoom = mc.options.getFov().getValue();
            mc.options.getFov().setValue(30);
            mc.options.smoothCameraEnabled = true;
        } else if (!active && fovBeforeZoom != null) {
            mc.options.getFov().setValue(fovBeforeZoom);
            mc.options.smoothCameraEnabled = false;
            fovBeforeZoom = null;
        }
    }

    private static void sprint(MinecraftClient mc) {
        if (mc.options.getSprintToggled().getValue()) return;
        if (Feature.SPRINT.on && mc.player != null && mc.currentScreen == null) {
            mc.options.sprintKey.setPressed(true);
            sprintHeld = true;
        } else if (sprintHeld) {
            mc.options.sprintKey.setPressed(false);
            sprintHeld = false;
        }
    }

    private static void fullbright(MinecraftClient mc) {
        if (mc.player == null) {
            addedNightVision = false;
            return;
        }
        StatusEffectInstance current = mc.player.getStatusEffect(StatusEffects.NIGHT_VISION);
        if (Feature.FULLBRIGHT.on && (current == null || isOurNightVision(current))) {
            mc.player.addStatusEffect(new StatusEffectInstance(StatusEffects.NIGHT_VISION, StatusEffectInstance.INFINITE, 0, false, false, false));
            addedNightVision = true;
        } else if (!Feature.FULLBRIGHT.on && addedNightVision) {
            if (current != null && isOurNightVision(current)) mc.player.removeStatusEffect(StatusEffects.NIGHT_VISION);
            addedNightVision = false;
        }
    }

    static boolean isOurNightVision(StatusEffectInstance e) {
        return addedNightVision && e.getEffectType() == StatusEffects.NIGHT_VISION && e.isInfinite() && !e.shouldShowIcon();
    }
}