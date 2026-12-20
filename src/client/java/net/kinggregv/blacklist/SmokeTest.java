package net.kinggregv.blacklist;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.multiplayer.resolver.ServerNameResolver;

import java.util.Map;

/**
 * Automated in-game check, run with ./gradlew :VERSION:runClient -Psmoketest: opens the screen,
 * then resolves listed and unlisted addresses through Minecraft's resolver, prints
 * "[blacklist smoke test] OK" (or FAILED) and quits.
 */
final class SmokeTest {
	private SmokeTest() {}

	private static int ticks;

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			ticks++;
			if (ticks == 300) {
				BlacklistClient.setScreen(mc, new BlacklistScreen(BlacklistClient.screen(mc)));
			} else if (ticks == 360) {
				String problem;
				try {
					problem = run(mc);
				} catch (Throwable t) {
					t.printStackTrace();
					problem = t.toString();
				}
				System.out.println(problem == null ? "[blacklist smoke test] OK" : "[blacklist smoke test] FAILED: " + problem);
				System.out.flush();
				Runtime.getRuntime().halt(problem == null ? 0 : 1);
			}
		});
	}

	private static String run(Minecraft mc) {
		if (!(BlacklistClient.screen(mc) instanceof BlacklistScreen s)) return "screen not open";
		s.onClose();
		ServerNameResolver r = ServerNameResolver.DEFAULT;
		Blacklist.setForTest(Map.of());
		if (r.resolveAddress(ServerAddress.parseString("localhost:25565")).isEmpty()) return "localhost didn't resolve without a list";
		Blacklist.setForTest(Blacklist.parse("bad.example # gambling\n127.0.0.1 # loopback test\n"));
		if (r.resolveAddress(ServerAddress.parseString("play.bad.example")).isPresent()) return "subdomain of a listed server resolved";
		if (r.resolveAddress(ServerAddress.parseString("localhost")).isPresent()) return "listed IP resolved";
		if (!"gambling".equals(Blacklist.reason("BAD.example:25565"))) return "reason/port/case handling wrong";
		if (Blacklist.reason("notbad.example") != null) return "unrelated address matched";
		Blacklist.setForTest(Blacklist.parse("127.0.0.1:25599 # one port\nshared.example:25570\n"));
		if (r.resolveAddress(ServerAddress.parseString("localhost:25599")).isPresent()) return "listed IP:port resolved";
		if (r.resolveAddress(ServerAddress.parseString("localhost:25565")).isEmpty()) return "other port of a listed IP:port was refused";
		if (Blacklist.reason("play.shared.example:25570") == null) return "host:port entry missed its subdomain";
		if (Blacklist.reason("shared.example:25565") != null) return "host:port entry blocked another port";
		return null;
	}
}
