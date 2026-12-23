# M0NITOR-Deamon

Bridges the AURON console to the rest of the studio: on-air light, Hue scenes and light effects, Spotify and the M0NITOR web API.

### Building

- `./gradlew shadowJar` builds `build/libs/deamon.jar`
- `./gradlew macApp` builds `build/app/M0NITOR Deamon.app` with its own Java runtime

### Configuration

On first start the deamon writes `~/.m0nitor/config.yml`:

```yaml
auron:
  url: ws://192.168.1.47/AURON
hue:
  bridge-ip: ""
  bridge-token: ""
  client-key: ""
lighting:
  studio-led: 192.168.1.48
web:
  api-key: ""
  port: 8082
```

### Windows
- FireFox based browser: Search for about:config -> set media.hardwaremediakeys.enabled to false
- If you're using a Chrome-based browser, go to about:flags, search for "media key" and set "Hardware Media Key Handling" to "Disabled"
