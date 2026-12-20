package net.kinggregv.blacklist;

import net.fabricmc.loader.api.FabricLoader;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The list of blocked servers: blacklist.txt on the repo's main branch, saved in
 * config/mcos-blacklist.txt so it works offline, with the copy built into the jar as the fallback.
 * Format: one address or IP per line, optionally followed by "# reason".
 */
public final class Blacklist {
	public static final String URL = "https://raw.githubusercontent.com/MCOperatingSystem/mcos-blacklist/main/blacklist.txt";
	private static final Path CACHE = FabricLoader.getInstance().getConfigDir().resolve("mcos-blacklist.txt");
	private static final Duration REFRESH = Duration.ofHours(3);

	private static volatile Map<String, String> entries = Map.of();
	private static volatile Instant updated;
	private static volatile Instant lastTry = Instant.EPOCH;
	private static volatile CompletableFuture<Boolean> running;

	private Blacklist() {}

	/** Loads the saved (or built-in) list, then fetches the newest in the background. */
	public static void init() {
		String text = null;
		try {
			if (Files.exists(CACHE)) {
				text = Files.readString(CACHE, StandardCharsets.UTF_8);
				updated = Files.getLastModifiedTime(CACHE).toInstant();
			}
		} catch (Exception e) {
			BlacklistClient.LOG.warn("Couldn't read {}", CACHE, e);
		}
		if (text == null) {
			try (InputStream in = Blacklist.class.getResourceAsStream("/assets/mcos_blacklist/blacklist.txt")) {
				if (in != null) text = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			} catch (Exception e) {
				BlacklistClient.LOG.warn("Couldn't read the built-in blacklist", e);
			}
		}
		if (text != null) entries = parse(text);
		update();
	}

	/** Downloads the newest list; true when it worked. */
	public static synchronized CompletableFuture<Boolean> update() {
		if (running != null && !running.isDone()) return running;
		lastTry = Instant.now();
		HttpRequest request = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(15)).GET().build();
		running = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).followRedirects(HttpClient.Redirect.NORMAL).build()
			.sendAsync(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
			.thenApply(response -> {
				if (response.statusCode() != 200) {
					BlacklistClient.LOG.warn("Couldn't download the blacklist: HTTP {}", response.statusCode());
					return false;
				}
				entries = parse(response.body());
				updated = Instant.now();
				try {
					Files.createDirectories(CACHE.getParent());
					Files.writeString(CACHE, response.body(), StandardCharsets.UTF_8);
				} catch (Exception e) {
					BlacklistClient.LOG.warn("Couldn't save {}", CACHE, e);
				}
				BlacklistClient.LOG.info("Blacklist updated: {} servers", entries.size());
				return true;
			})
			.exceptionally(e -> {
				BlacklistClient.LOG.warn("Couldn't download the blacklist, using the saved one: {}", e.toString());
				return false;
			});
		return running;
	}

	public static Map<String, String> parse(String text) {
		Map<String, String> map = new HashMap<>();
		for (String line : text.split("\\R")) {
			int hash = line.indexOf('#');
			String entry = (hash >= 0 ? line.substring(0, hash) : line).strip();
			String reason = hash >= 0 ? line.substring(hash + 1).strip() : "";
			String key = normalize(entry);
			if (!key.isEmpty()) map.put(key, reason);
		}
		return map;
	}

	/** Lower case, no port, no trailing dot, no "*." (subdomains are always included). */
	static String normalize(String host) {
		String h = host.strip().toLowerCase(Locale.ROOT);
		if (h.startsWith("*.")) h = h.substring(2);
		if (h.startsWith("[") && h.contains("]")) {
			h = h.substring(1, h.indexOf(']'));
		} else if (h.indexOf(':') == h.lastIndexOf(':') && h.contains(":")) {
			h = h.substring(0, h.indexOf(':'));
		}
		while (h.endsWith(".")) h = h.substring(0, h.length() - 1);
		return h;
	}

	/** The reason (possibly empty) when the address, an address it's under, or the IP is listed; null when allowed. */
	public static String reason(String hostOrIp) {
		if (hostOrIp == null) return null;
		if (Duration.between(lastTry, Instant.now()).compareTo(REFRESH) > 0) update();
		Map<String, String> map = entries;
		String h = normalize(hostOrIp);
		while (!h.isEmpty()) {
			String r = map.get(h);
			if (r != null) return r;
			int dot = h.indexOf('.');
			if (dot < 0 || Character.isDigit(h.charAt(h.length() - 1))) break; // IPs only match whole
			h = h.substring(dot + 1);
		}
		return null;
	}

	public static int size() {
		return entries.size();
	}

	public static Instant updated() {
		return updated;
	}

	static void setForTest(Map<String, String> map) {
		entries = map;
		lastTry = Instant.now();
	}
}
