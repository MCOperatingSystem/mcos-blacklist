package net.kinggregv.blacklist;

import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.toasts.SystemToast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** MCOS Blacklist: servers on the list can't be joined (see ServerNameResolverMixin). */
public final class BlacklistClient implements ClientModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("mcos-blacklist");
	private static final Map<String, Long> lastToast = new ConcurrentHashMap<>();

	@Override
	public void onInitializeClient() {
		Blacklist.init();
		if (Boolean.getBoolean("blacklist.smoketest")) SmokeTest.register();
	}

	/** Called (from any thread) when a listed server was refused. */
	public static void refused(String host, String reason) {
		LOG.info("Refused to join {}: on the MC OS blacklist{}", host, reason.isEmpty() ? "" : " (" + reason + ")");
		long now = System.currentTimeMillis();
		Long last = lastToast.put(host, now);
		if (last != null && now - last < 10_000) return; // the server list pings every few seconds
		Minecraft mc = Minecraft.getInstance();
		Component message = Component.literal(host + ": ").append(reason.isEmpty()
			? Component.translatable("mcos_blacklist.noReason") : Component.literal(reason));
		mc.execute(() -> SystemToast.addOrUpdate(toasts(mc), SystemToast.SystemToastId.PERIODIC_NOTIFICATION,
			Component.translatable("mcos_blacklist.blocked"), message));
	}

	private static ToastManager toasts(Minecraft mc) {
		//? if >=26.2 {
		return mc.gui.toastManager();
		//?} else {
		/*return mc.getToastManager();
		*///?}
	}

	public static void setScreen(Minecraft mc, Screen screen) {
		//? if >=26.2 {
		mc.gui.setScreen(screen);
		//?} else {
		/*mc.setScreen(screen);
		*///?}
	}

	public static Screen screen(Minecraft mc) {
		//? if >=26.2 {
		return mc.gui.screen();
		//?} else {
		/*return mc.screen;
		*///?}
	}
}
