# Bobbert NH

Shows chunks beyond the server's view distance in GT New Horizons 2.9.2 (Minecraft 1.7.10). Every chunk the server
sends you is saved on your PC, and is shown from there when it's out of the server's reach.
Client-side only: it works on any server, and the server doesn't need it.

This is a separate variant of [Bobbert](https://github.com/wahfl2/Bobbert) by wahfl2, reworked for GTNH 2.9.2.
Please report problems with it here, not there.

## Installing

Put the jar from [Releases](../../releases) in your client's `mods` folder, and remove any other Bobbert jar. It needs
GTNHLib, and is made for Angelica 2.2; GTNH 2.9.2 has both.

Then set your render distance higher than the server's view distance. You only see places you have visited since you
installed the mod. The slider goes up to 64 chunks; `maxRenderDistance` raises that to 96.

## What's different from the original

- Works with GTNH 2.9.2 and Angelica 2.2.
- Blocks no longer flicker when a real chunk replaces a saved one.
- Render distances above 32 chunks, up to 96.
- Loading and saving chunks no longer causes long frames.
- Saved chunks take less memory, which matters most at large render distances.
- The chunks around you are saved when you leave, and old ones can be deleted by age or total size.
- Chunks that the server sends together are unpacked over several frames, which removes most stutters while flying.
- Forge microblocks and Project Red gates show up in saved chunks.
- Wayfarer's Map doesn't scan saved chunks.

## Stutters

Stutters per minute while flying around a base on a server, with chunks unpacked all at once and spread over frames:

| Frames that took | All at once | Spread |
| --- | --- | --- |
| over 10 ms | 520 | 87 |
| over 20 ms | 150 | 4 |
| over 35 ms | 8 | 0 |

Measured in one game with the same settings: render distance 32, server view distance 8, vsync at 144 Hz (a normal
frame takes 7 ms). Your numbers will differ.

## Options

In the mod list (Bobbert NH, Config) or in `config/bobbert.cfg`:

| Option | Default | What it does |
| --- | --- | --- |
| `enabled` | `true` | Saves chunks and shows them outside the server's view distance. |
| `maxRenderDistance` | `64` | The highest render distance in the video settings, 32 to 96. Needs a restart. Every chunk in range takes memory: 64 has four times as many as 32, and 96 nine times. |
| `noBlockEntities` | `true` | Leaves out special models, such as chests, in saved chunks. |
| `spreadArrivingChunks` | `true` | Unpacks chunks that arrive together over several frames. |
| `cacheOnLeave` | `true` | Also saves the chunks around you when you leave or change dimension. |
| `unloadDelaySecs` | `60` | How long chunks outside your render distance stay loaded. |
| `deleteAfterDays` | `0` | Deletes saved areas that weren't updated for this many days. `0` keeps everything. |
| `maxCacheMegabytes` | `0` | When the cache of a dimension is bigger than this, deletes the areas that weren't updated for the longest time. `0` is no limit. |
| `viewDistanceOverwrite` | `0` | View distance of singleplayer worlds. The mod only works in singleplayer when this is set. |

The saved chunks are in `.minecraft/.bobby`. You can delete that folder at any time while the game is closed.
`/bobbert` tells you how many saved chunks are shown and how much is saved for this server.

If you have a copy of the server's world, or a part of it, you can use it for places you have never visited: put it in
`.minecraft/saves/bobby-fallback`. Chunks that aren't saved yet are then shown from there.

## Memory

A big render distance needs memory. This is what the whole game used on a server, with every chunk in range saved and
10 GB set as the maximum:

| Render distance | Memory used |
| --- | --- |
| 32 | 2.5 GB |
| 64 | 3.8 GB |
| 96 | 5.9 GB |

## Building

`./gradlew build` with JDK 25. The jar ends up in `build/libs`.

## Credits and license

- [Bobby](https://github.com/Johni0702/bobby) by Johni0702, the original mod
- [Chunkbert](https://github.com/Asek3/chunkbert), the 1.12 port by embeddedt
- [Bobbert](https://github.com/wahfl2/Bobbert) by wahfl2, the 1.7.10 port this is based on

Same license as Bobbert, see [LICENSE.md](LICENSE.md) and [LICENSE.LESSER.md](LICENSE.LESSER.md).
