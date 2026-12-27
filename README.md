# Wind Katana

Minecraft **1.18.2**, Fabric, Java 17.

## Build the mod

1. Install a 64-bit JDK 17.
2. Install Gradle 7.6.4 (or use the GitHub Actions workflow included here).
3. From the project root run:

   ```bash
   gradle build
   ```

4. The mod JAR will be created in `build/libs/`.

The included GitHub Actions workflow builds the project automatically when you push it to GitHub. Open the repository's **Actions** tab, open the latest successful run, and download the `windkatana-jar` artifact.

## Controls

- Hold left mouse button with the katana for 2 seconds, then release: charged slash.
- Shift + left mouse button: launch, short aiming window, then dash.
- G: wind tornado.
- H: wind gale.

The abilities are server-authoritative and require the mod on the server and client. Test damage and movement values in a private world before using the mod on a public/PvP server.

## Notes

This is a Fabric mod project, not a standalone plugin. It does not run on Paper/Spigot servers. The project targets Minecraft 1.18.2 and Java 17.
