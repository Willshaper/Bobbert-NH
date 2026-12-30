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
- Angelica builds terrain in about a third less time, so chunks appear sooner.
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
| `maxCacheMegabytes` | `0` | When everything saved for a server, in all its dimensions, is bigger than this, deletes the areas that weren't updated for the longest time. `0` is no limit. |
| `simpleUndergroundDistance` | `8` | Shows the deep underground of saved chunks farther away than this as plain stone, which saves memory. `0` is off. |
| `betterFoliageDistance` | `16` | Better Foliage only changes blocks up to this many chunks away, which saves a lot of work for the graphics card. `0` is no limit. Does nothing without Better Foliage. |
| `simplePlantsDistance` | `16` | Leaves out grass, flowers and the leaves inside of trees that are farther away than this. Meadows look a bit less green from far away. `0` is off. |
| `fadeFoliage` | `true` | Plants and what Better Foliage adds fade out over the last four chunks before the two distances above, instead of popping in. Looks best with `steadyDistance` on. |
| `steadyDistance` | `8` | Shows the average of several frames for terrain farther away than this, which removes the patterns and the flickering of blocks smaller than a pixel. `0` is off. Does nothing while a shader pack is on. |
| `particleGeneratorDistance` | `32` | The Particle Generators of Draconic Evolution keep running in saved chunks up to this far away, with their beams and cores. They stay as you last saw them. Also how far away you see the particles of all others (16 chunks without this). `0` is off. |
| `keepMipmaps` | `true` | Better Foliage turns off the mipmaps of all blocks by accident. This keeps them on, which makes distant terrain a little smoother. Needs a restart. |
| `fasterShaderPacks` | `true` | With a shader pack, the graphics card works on fewer pixels that are hidden behind others. Looks the same. It measures now and then whether this helps where you are, and only does it there. Does less with Angelica's SDL_GPU renderer, which cannot measure that. |
| `simpleTexturesDistance` | `8` | Shader packs made from Complementary read block textures many times for each pixel. Beyond this many chunks they are read once, which looks almost the same. `0` is off. Does nothing with other packs. |
| `terrainSpeed` | `1` | How many times as many pieces of terrain Angelica prepares per frame. If your game runs at about 60 fps, `2` to `4` makes distant terrain appear two to four times sooner. Above 120 fps it hardly helps, and frames take longer while terrain appears. |
| `viewDistanceOverwrite` | `0` | View distance of singleplayer worlds. The mod only works in singleplayer when this is set. |

The saved chunks are in `.minecraft/.bobby`. You can delete that folder at any time while the game is closed.
Servers that share one address, as in a network, each get their own folder in there if they have ServerUtilities.
`/bobbert` tells you how many saved chunks are shown and how much is saved for this server.

If you have a copy of the server's world, or a part of it, you can use it for places you have never visited: put it in
`.minecraft/saves/bobby-fallback`. Chunks that aren't saved yet are then shown from there.

## Memory

A big render distance needs memory. This is what the whole game used on a server, with every chunk in range saved and
10 GB set as the maximum, and `simpleUndergroundDistance` off:

| Render distance | Memory used |
| --- | --- |
| 32 | 2.5 GB |
| 64 | 3.8 GB |
| 96 | 5.9 GB |

With `simpleUndergroundDistance` at `16`, the same test used 3.0 GB at 64 chunks and 3.8 GB at 96.

## Graphics card

How long the graphics card worked on a frame, looking over a forest from above, with both options at `16`:

| Render distance | Both off | `betterFoliageDistance` | Both on |
| --- | --- | --- | --- |
| 64 | 2.9 ms | 1.8 ms | 1.6 ms |
| 96 | 5.7 ms | 3.5 ms | 3.0 ms |

Measured on an RTX 4070 in a 1440x810 window with Better Foliage 2.1.0, without shaders. Less graphics memory is used
too: at 96 chunks, terrain took 2.3 GB with both off and 1.4 GB with both on.

With a shader pack, before and with `fasterShaderPacks`, `simpleTexturesDistance` and `keepMipmaps`:

| Where | Render distance | Before | With all three |
| --- | --- | --- | --- |
| Forest from above | 64 | 17.9 ms | 10.7 ms |
| Forest and snow from above | 64 | 20.8 ms | 12.0 ms |
| Between GregTech machines | 64 | 8.6 ms | 7.6 ms |

Measured with Angelica's OpenGL renderer on an RTX 4070 at 2560x1440 with NeonHorizons (Complementary Unbound with
Euphoria Patches) and Better Foliage 2.1.0.

## Building

`./gradlew build` with JDK 25. The jar ends up in `build/libs`.

## Credits and license

- [Bobby](https://github.com/Johni0702/bobby) by Johni0702, the original mod
- [Chunkbert](https://github.com/Asek3/chunkbert), the 1.12 port by embeddedt
- [Bobbert](https://github.com/wahfl2/Bobbert) by wahfl2, the 1.7.10 port this is based on

Same license as Bobbert, see [LICENSE.md](LICENSE.md) and [LICENSE.LESSER.md](LICENSE.LESSER.md).
