package io.github.ibraheemchand.slabwork.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.InputEvent;
import com.badlogic.gdx.scenes.scene2d.InputListener;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.actions.Actions;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import io.github.ibraheemchand.slabwork.SlabworkGame;
import io.github.ibraheemchand.slabwork.gfx.World;

/** One full screen: a 3D part below and an interface tree on top. */
public abstract class Scene {
    protected final SlabworkGame game;
    protected final Ui ui;
    public final Group root = new Group();
    protected Group dialog;

    protected Scene(SlabworkGame game) {
        this.game = game;
        this.ui = game.ui;
        root.setTouchable(Touchable.childrenOnly);
    }

    /** Creates the interface. Called on entry and again whenever the window changes size. */
    protected abstract void build();

    public final void rebuild() {
        root.clearChildren();
        dialog = null;
        root.setSize(ui.width(), ui.height());
        build();
    }

    public void update(float dt) {}

    public void draw3d(World w) {}

    /** Handles the system back button. */
    public void back() { game.go(new MenuScene(game, false)); }

    public void suspend() {}

    /** False when the picture is still, which lets the phone rest. */
    public boolean animating() { return true; }

    // ---- Helpers ------------------------------------------------------------------------------

    /** Standard sub-page: back button, title and a scrolling column. */
    protected Table page(String title) {
        Table all = new Table();
        all.setFillParent(true);
        all.top().padTop(ui.safeTop + 40).padBottom(ui.safeBottom);
        Table head = new Table();
        head.add(ui.iconButton("back", this::back)).size(116);
        head.add(ui.label(title, Ui.Type.TITLE)).expandX().left().padLeft(34);
        all.add(head).width(ui.column()).row();
        Table body = new Table();
        body.top().padTop(20).padBottom(60);
        ScrollPane sp = new ScrollPane(body);
        sp.setScrollingDisabled(true, false);
        sp.setFadeScrollBars(false);
        sp.setOverscroll(false, true);
        all.add(sp).expand().fill().padTop(24);
        root.addActor(all);
        ui.stage.setScrollFocus(sp);
        return body;
    }

    /** Dims the screen and shows a centred panel that pops in. */
    protected Table openDialog(Runnable onBack) {
        closeDialog();
        dialog = new Group();
        dialog.setSize(ui.width(), ui.height());
        Actor dim = new Actor() {
            @Override public void draw(Batch b, float a) {
                b.setColor(0, 0, 0, a * (ui.theme.light ? .45f : .62f));
                ui.fill(b, 0, 0, getWidth(), getHeight());
                b.setColor(Color.WHITE);
            }
        };
        dim.setSize(ui.width(), ui.height());
        dim.addListener(new InputListener() {
            @Override public boolean touchDown(InputEvent e, float x, float y, int p, int b) { return true; }
        });
        dialog.addActor(dim);
        Table panel = new Table();
        panel.setBackground(ui.panel());
        panel.setTouchable(Touchable.enabled);
        panel.pad(56, 56, 56, 56);
        panel.setTransform(true);
        dialog.addActor(panel);
        dialog.setUserObject(onBack);
        root.addActor(dialog);
        return panel;
    }

    /** Call once the panel has its content. */
    protected void present(Table panel) {
        // Wrapped text only knows its height once it has its width, so settle in a few passes.
        panel.setWidth(Math.min(ui.column(), 920));
        for (int i = 0; i < 3; i++) {
            panel.invalidate();
            panel.validate();
            panel.setHeight(panel.getPrefHeight());
        }
        panel.setPosition(Math.round((ui.width() - panel.getWidth()) / 2), Math.round((ui.height() - panel.getHeight()) / 2));
        panel.setOrigin(Align.center);
        dialog.getColor().a = 0;
        dialog.addAction(Actions.fadeIn(.18f));
        panel.setScale(.90f);
        panel.addAction(Actions.scaleTo(1, 1, .32f, Interpolation.swingOut));
    }

    protected void closeDialog() {
        if (dialog != null) dialog.remove();
        dialog = null;
    }

    /** Lets an open dialog consume the back button. */
    public final void onBack() {
        if (dialog != null && dialog.getUserObject() instanceof Runnable r) r.run();
        else if (dialog == null) back();
    }

    protected Stage stage() { return ui.stage; }
}
