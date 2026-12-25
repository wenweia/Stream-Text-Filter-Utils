# Stream Text Filter Utils

​	**STFU is a client-side Fabric mod for [Wynncraft](https://wynncraft.com), intended for use by Media players. It configurably removes chat noise and other distractions from your screen, so you can stream and record in peace.**

​	This particular version is designed for Wynntils 4.2.X running on Fabric 1.21.11, with three required dependencies: [Wynntils](https://modrinth.com/mod/wynntils) itself, alongside [Mod Menu](https://modrinth.com/mod/modmenu) and [Fabric-API](https://modrinth.com/mod/fabric-api). It will automatically integrate with other supported Wynn mods (i.e. other wynnmods and your guild's mod) if they are encountered.

​	Additional features can be enabled by installing three optional soft dependencies: [Wynncraft Hide Pets](https://modrinth.com/mod/wynncraft-hide-pets), which handles hiding pet-related distractions; [Skin Overrides](https://modrinth.com/mod/skin-overrides), which handles the visual side of hiding on an alt in lieu of your main, and [Stream Hider](https://modrinth.com/mod/stream-hider), which handles the chat side of playing on an alt in lieu of your main. The latter (Stream Hider) depends on [OneConfig](https://modrinth.com/mod/oneconfig), [PolyCompose](https://modrinth.com/mod/polycompose), and [Fabric Language Kotlin](https://modrinth.com/mod/fabric-language-kotlin).

## Usage
- `/stfu config` lets you configure what STFU will hide from your viewers when active.
  - Note that certain features are permanently limited for compliance with Wynn's rules or temporarily disabled pending clarifications on potential Media-specific extensions thereto. 
- `/stfu` toggles that activation: use /stfu when you start recording to hide things, and /stfu when you finish to un-hide those things.

## Features.

​	**Our configuration menu, previewed below, provides a good overview of STFU's features; further information can be found in each line's hover tooltips, which can be read [here](src/main/java/net/wenweia/wynn/stfu/config/Toggle.java).** Note that in cases where features below are greyed out, this is due to a missing dependency, rank or circumstance; more information about that can also be found alongside [these labels](src/main/java/net/wenweia/wynn/stfu/config/Toggle.java).
  
> [!IMPORTANT]
> <b>As always, please make sure to follow Wynn's rules 🙂.</b><br/>
> <small>Enabled features are compliant to the best of our current understanding thereof and we will provide updates should that change.</small><br/>

![Config List Part 1](https://github.com/user-attachments/assets/be3e46a2-f181-4185-8b69-84528db80265)
![Config List Part 2](https://github.com/user-attachments/assets/17c36a30-de30-47f8-8f1f-87a1507aeec5)
![Config List Part 3](https://github.com/user-attachments/assets/fe598b9c-776c-4c9e-8a0e-3d2ac39692bf)

  
## Licence

[MPL-2.0](LICENSE)
