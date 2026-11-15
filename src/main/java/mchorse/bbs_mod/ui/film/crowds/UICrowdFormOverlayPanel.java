package mchorse.bbs_mod.ui.film.crowds;

import mchorse.bbs_mod.forms.forms.Form;
import mchorse.bbs_mod.l10n.keys.IKey;
import mchorse.bbs_mod.ui.forms.UIFormPalette;
import mchorse.bbs_mod.ui.framework.elements.overlay.UIOverlayPanel;

import java.util.function.Consumer;

/**
 * Scalable popup window for picking and editing crowd actor 3D models.
 * Covers most of the screen so the user can easily see and pick from all available models.
 */
public class UICrowdFormOverlayPanel extends UIOverlayPanel
{
    public final UIFormPalette palette;

    public UICrowdFormOverlayPanel(IKey title, boolean editing, Form form, Consumer<Form> callback)
    {
        super(title);

        this.icons.relative(this).x(1F, -20).y(0).w(20).h(20);
        this.content.relative(this).xy(0, 20).w(1F).h(1F, -20);

        this.palette = new UIFormPalette((f) ->
        {
            if (callback != null)
            {
                callback.accept(f);
            }
        })
        {
            @Override
            public void exit()
            {
                if (!this.editor.isEditing())
                {
                    UICrowdFormOverlayPanel.this.close();
                }
                else
                {
                    this.toggleEditor();
                }
            }
        };

        this.palette.full(this.content);
        this.palette.updatable();
        this.content.add(this.palette);

        this.palette.setSelected(form);
        this.palette.edit(editing);
    }

    @Override
    public void confirm()
    {
        if (this.palette != null)
        {
            this.palette.confirm();
        }
    }
}
