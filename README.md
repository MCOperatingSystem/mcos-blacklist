# MCOS Blacklist

A client-side Fabric mod that stops you from joining servers on the MC OS blacklist: predatory
servers, like ones running illegal gambling for real money. Mojang blocks servers over an
offensive server message but not over this.

Minecraft 1.21.11, 26.1, 26.1.1, 26.1.2, 26.2, 26.3 and 26.4. Requires Fabric API.

## The list

[`blacklist.txt`](blacklist.txt) on `main`. One server per line: an address (its subdomains are
blocked too) or an IP, then optionally `#` and the reason, which players see:

```
gamblingserver.example   # illegal gambling for real money
play.example.net:25570   # only this port
203.0.113.7              # same network
```

The mod downloads it when the game starts and every 3 hours, saves it in
`config/mcos-blacklist.txt` for offline use, and falls back to the copy built into the jar.
An entry with `:port` blocks only that port, since many servers share one IP at hosting
companies; without a port, every port is blocked. A change on `main` reaches players without a new release (the repo must be public).

Listed servers show as unreachable in the server list, and joining one shows a "MC OS blocked
this server" popup with the reason. The check is separate from Mojang's, so the Anarchy Mod
doesn't undo it. There's no off switch; Mod Menu shows the list's size and can update it now.

## Building

`./gradlew build` builds a jar for every Minecraft version into `versions/<mc>/build/libs`
(JDK 25). `./smoketest.sh 26.3 1.21.11` starts the game headless and runs an in-game check.
Every merge to `main` publishes a release with all jars and `builds.json`.

## License

GPL-3.0-or-later
