package net.kinggregv.blacklist;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.MultiLineTextWidget;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;

/** Shows how many servers are on the list and when it was updated. There's no off switch. */
public final class BlacklistScreen extends Screen {
	private final Screen parent;

	public BlacklistScreen(Screen parent) {
		super(Component.translatable("mcos_blacklist.title"));
		this.parent = parent;
	}

	@Override
	protected void init() {
		int w = 310;
		int left = (width - w) / 2;
		int y = height / 2 - 60;
		int titleWidth = font.width(getTitle());
		addRenderableWidget(new StringWidget((width - titleWidth) / 2, y, titleWidth, 12, getTitle(), font));
		addRenderableWidget(new StringWidget(left, y + 20, w, 12, Component.translatable("mcos_blacklist.count", Blacklist.size()), font));
		Component when = Blacklist.updated() == null ? Component.translatable("mcos_blacklist.never")
			: Component.literal(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT).withZone(ZoneId.systemDefault()).format(Blacklist.updated()));
		addRenderableWidget(new StringWidget(left, y + 34, w, 12, Component.translatable("mcos_blacklist.updated", when), font));
		addRenderableWidget(Button.builder(Component.translatable("mcos_blacklist.update"), b -> {
			b.active = false;
			b.setMessage(Component.translatable("mcos_blacklist.updating"));
			Blacklist.update().thenRun(() -> { if (minecraft != null) minecraft.execute(this::rebuildWidgets); });
		}).bounds(left, y + 50, w, 20).build());
		MultiLineTextWidget explain = new MultiLineTextWidget(Component.translatable("mcos_blacklist.explain"), font);
		explain.setMaxWidth(w);
		explain.setPosition(left, y + 78);
		addRenderableWidget(explain);
		addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
			.bounds(left, y + 120, w, 20).build());
	}

	@Override
	public void onClose() {
		if (minecraft != null) BlacklistClient.setScreen(minecraft, parent);
	}
}
