package tweakeroo.mixin;

import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiEditSign;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ChatAllowedCharacters;
import net.minecraft.util.text.TextComponentString;

import malilib.gui.BaseScreen;
import malilib.input.Keys;
import malilib.util.game.wrap.GameUtils;
import tweakeroo.config.DisableToggle;
import tweakeroo.config.FeatureToggle;
import tweakeroo.util.MiscUtils;

@Mixin(GuiEditSign.class)
public abstract class MixinGuiEditSign extends GuiScreen
{
    @Shadow @Final private TileEntitySign tileSign;
    @Shadow private int editLine;

    @Inject(method = "onGuiClosed", at = @At("HEAD"))
    private void storeText(CallbackInfo ci)
    {
        if (FeatureToggle.TWEAK_SIGN_COPY.getBooleanValue())
        {
            MiscUtils.copyTextFromSign(this.tileSign);
        }
    }

    @Inject(method = "initGui", at = @At("HEAD"), cancellable = true)
    private void preventGuiOpen(CallbackInfo ci)
    {
        if (FeatureToggle.TWEAK_SIGN_COPY.getBooleanValue())
        {
            MiscUtils.applyPreviousTextToSign(this.tileSign);
        }

        if (DisableToggle.DISABLE_SIGN_GUI.getBooleanValue())
        {
            BaseScreen.openScreen(null);

            // Update the keybind state, because opening a GUI resets them all.
            // Also, KeyBinding.updateKeyBindState() only works for keyboard keys
            int keyCode = GameUtils.getClient().gameSettings.keyBindUseItem.getKeyCode();
            KeyBinding.setKeyBindState(keyCode, Keys.isKeyDown(keyCode));

            ci.cancel();
        }
    }

    @Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
    private void handleSignClipboard(char typedChar, int keyCode, CallbackInfo ci)
    {
        if (GuiScreen.isKeyComboCtrlV(keyCode))
        {
            String clip = GuiScreen.getClipboardString();

            if (clip != null && clip.isEmpty() == false)
            {
                String[] lines = clip.replace("\r\n", "\n").replace('\r', '\n').split("\n", -1);
                int maxLines = Math.min(lines.length, this.tileSign.signText.length - this.editLine);

                for (int i = 0; i < maxLines; ++i)
                {
                    int lineIdx = this.editLine + i;
                    String existing = this.tileSign.signText[lineIdx].getUnformattedText();
                    StringBuilder sb = new StringBuilder(existing);
                    String toPaste = lines[i];

                    for (int cIdx = 0; cIdx < toPaste.length(); ++cIdx)
                    {
                        char c = toPaste.charAt(cIdx);

                        if (ChatAllowedCharacters.isAllowedCharacter(c))
                        {
                            sb.append(c);

                            if (this.fontRenderer.getStringWidth(sb.toString()) > 90)
                            {
                                sb.setLength(sb.length() - 1);
                                break;
                            }
                        }
                    }

                    this.tileSign.signText[lineIdx] = new TextComponentString(sb.toString());
                }

                if (maxLines > 1)
                {
                    this.editLine = Math.min(this.editLine + maxLines - 1, this.tileSign.signText.length - 1);
                }
            }

            ci.cancel();
            return;
        }

        if (GuiScreen.isKeyComboCtrlC(keyCode))
        {
            if (GuiScreen.isShiftKeyDown())
            {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < this.tileSign.signText.length; ++i)
                {
                    if (i > 0)
                    {
                        sb.append('\n');
                    }
                    sb.append(this.tileSign.signText[i].getUnformattedText());
                }
                GuiScreen.setClipboardString(sb.toString());
            }
            else
            {
                GuiScreen.setClipboardString(this.tileSign.signText[this.editLine].getUnformattedText());
            }

            ci.cancel();
            return;
        }

        if (GuiScreen.isKeyComboCtrlX(keyCode))
        {
            if (GuiScreen.isShiftKeyDown())
            {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < this.tileSign.signText.length; ++i)
                {
                    if (i > 0)
                    {
                        sb.append('\n');
                    }
                    sb.append(this.tileSign.signText[i].getUnformattedText());
                    this.tileSign.signText[i] = new TextComponentString("");
                }
                GuiScreen.setClipboardString(sb.toString());
            }
            else
            {
                GuiScreen.setClipboardString(this.tileSign.signText[this.editLine].getUnformattedText());
                this.tileSign.signText[this.editLine] = new TextComponentString("");
            }

            ci.cancel();
            return;
        }

        if (GuiScreen.isCtrlKeyDown() && keyCode == Keyboard.KEY_BACK)
        {
            this.tileSign.signText[this.editLine] = new TextComponentString("");
            ci.cancel();
        }
    }
}
