package mchorse.bbs_mod.ui.framework.elements.input.keyframes.factories;

import mchorse.bbs_mod.actions.crowd.CrowdJump;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.framework.elements.UIElement;
import mchorse.bbs_mod.ui.framework.elements.buttons.UIToggle;
import mchorse.bbs_mod.ui.framework.elements.input.UITrackpad;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UIKeyframes;
import mchorse.bbs_mod.ui.framework.elements.input.keyframes.UITrackValue;
import mchorse.bbs_mod.ui.utils.UI;
import mchorse.bbs_mod.ui.utils.UIConstants;

import java.util.function.Consumer;

/**
 * Apple/1UI-grade keyframe editor for crowd jumping dynamics.
 */
public class UICrowdJumpKeyframeFactory extends UIKeyframeFactory<CrowdJump>
{
    private final UITrackpad amount;
    private final UITrackpad rate;
    private final UIToggle random;

    public UICrowdJumpKeyframeFactory(UITrackValue<CrowdJump> track, UIKeyframes editor)
    {
        super(track, editor);

        if (track.getValue() == null)
        {
            track.setValue(new CrowdJump());
        }

        this.amount = new UITrackpad((value) -> this.edit((jump) -> jump.amount = value.floatValue()));
        this.amount.limit(0D, 1D).increment(0.05D).values(0.05D, 0.01D, 0.2D);
        this.amount.tooltip(IKey.constant("Share of the crowd participating in jumps (0.0 = none, 1.0 = entire crowd)."));

        this.rate = new UITrackpad((value) -> this.edit((jump) -> jump.rate = value.floatValue()));
        this.rate.limit(0D, 1D).increment(0.05D).values(0.05D, 0.01D, 0.2D);
        this.rate.tooltip(IKey.constant("Jump rate: 0.0 = single jump at keyframe, 0.1 to 1.0 = repeated jump frequency."));

        this.random = new UIToggle(IKey.constant("Variation"), (b) -> this.edit((jump) -> jump.random = b.getValue()));
        this.random.tooltip(IKey.constant("Staggers timings and heights across members for an organic look. When off, members jump in unison."));

        UIElement content = UI.column(
            UIConstants.MARGIN,
            UI.label(IKey.constant("Crowd Jump")),
            UI.labelRow(IKey.constant("Share"), this.amount).marginTop(UIConstants.SECTION_GAP),
            UI.labelRow(IKey.constant("Rate"), this.rate),
            this.random.marginTop(UIConstants.SECTION_GAP)
        );

        this.scroll.add(content);
        this.display();
    }

    private void edit(Consumer<CrowdJump> consumer)
    {
        this.track.edit(consumer);
    }

    private void display()
    {
        CrowdJump jump = this.track.getValue();

        if (jump == null)
        {
            return;
        }

        this.amount.setValue(jump.amount);
        this.rate.setValue(jump.rate);
        this.random.setValue(jump.random);
    }

    @Override
    public void update()
    {
        super.update();
        this.display();
    }
}
