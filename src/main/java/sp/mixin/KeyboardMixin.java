package sp.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import sp.CheatScreen;

@Mixin(KeyboardHandler.class)
public class KeyboardMixin {
    // Fängt die Bindestrich-Taste ab, bevor Minecraft damit den Chat öffnet
    @Inject(method = "keyPress", at = @At("HEAD"), cancellable = true)
    private void spcheats$menu(long window, int key, int scan, int action, int mods, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        if (action == GLFW.GLFW_PRESS && mc.screen == null && mc.player != null
                && "-".equals(GLFW.glfwGetKeyName(key, scan))
                && mc.hasSingleplayerServer() && !mc.getSingleplayerServer().isPublished()) {
            mc.setScreen(new CheatScreen());
            ci.cancel();
        }
    }
}
