package tweakeroo.gui;

import malilib.gui.config.forge.BaseModGuiFactory;

public class TweakerooGuiFactory extends BaseModGuiFactory
{
    public TweakerooGuiFactory()
    {
        super(ConfigScreen::create);
    }
}
