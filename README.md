# Baritone

<p align="center">
  <a href="https://github.com/dekrom/baritone/actions/workflows/gradle_build.yml"><img src="https://github.com/dekrom/baritone/actions/workflows/gradle_build.yml/badge.svg" alt="Build"/></a>
  <a href="https://github.com/dekrom/baritone/actions/workflows/run_tests.yml"><img src="https://github.com/dekrom/baritone/actions/workflows/run_tests.yml/badge.svg" alt="Tests"/></a>
  <a href="https://github.com/dekrom/baritone/releases/"><img src="https://img.shields.io/github/v/release/dekrom/baritone?sort=date" alt="Release"/></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-LGPL--3.0-green.svg" alt="License"/></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/MC-1.21.4-brightgreen.svg" alt="1.21.4"/>
  <img src="https://img.shields.io/badge/MC-1.21.5-brightgreen.svg" alt="1.21.5"/>
  <img src="https://img.shields.io/badge/MC-1.21.8-brightgreen.svg" alt="1.21.8"/>
  <img src="https://img.shields.io/badge/MC-1.21.11-brightgreen.svg" alt="1.21.11"/>
  <img src="https://img.shields.io/badge/MC-26.1-brightgreen.svg" alt="26.1"/>
  <img src="https://img.shields.io/badge/MC-26.2-brightgreen.svg" alt="26.2"/>
  <img src="https://img.shields.io/badge/MC-26.3-brightgreen.svg" alt="26.3"/>
</p>

A Minecraft pathfinder bot. This is a fork of [Baritone](https://github.com/cabaletta/baritone) by
[leijurv](https://github.com/leijurv), tracking the Fabric branches of
[MeteorDevelopment/baritone](https://github.com/MeteorDevelopment/baritone), with fixes aimed at the
one thing anarchy servers ask of a pathfinder: travelling a very long way, unattended, without
dying. Everything upstream Baritone does — `#goto`, `#mine`, `#follow`, `#build`, `#farm` — works
here unchanged.

Every fix lands on every supported Minecraft version, except the handful of bugs that only ever
existed on one of them.

## Supported versions

| Minecraft | Branch                                              | Java | Release tag       |
|-----------|-----------------------------------------------------|------|-------------------|
| 1.21.4    | [`1.21.4`](https://github.com/dekrom/baritone/tree/1.21.4)   | 21   | `v<version>-1.21.4`  |
| 1.21.5    | [`1.21.5`](https://github.com/dekrom/baritone/tree/1.21.5)   | 21   | `v<version>-1.21.5`  |
| 1.21.8    | [`1.21.8`](https://github.com/dekrom/baritone/tree/1.21.8)   | 21   | `v<version>-1.21.8`  |
| 1.21.11   | [`1.21.11`](https://github.com/dekrom/baritone/tree/1.21.11) | 21   | `v<version>-1.21.11` |
| 26.1      | [`26.1`](https://github.com/dekrom/baritone/tree/26.1)       | 25   | `v<version>-26.1`    |
| 26.2      | [`26.2`](https://github.com/dekrom/baritone/tree/26.2)       | 25   | `v<version>-26.2`    |
| 26.3      | [`26.3`](https://github.com/dekrom/baritone/tree/26.3)       | 25   | `v<version>-26.3`    |

Each Minecraft version has its own branch and its own release. Fabric only.

## Install

1. Grab the jar for your Minecraft version from [Releases](https://github.com/dekrom/baritone/releases).
   - `baritone-api-fabric-*.jar` — use this one if another mod (Meteor Client, an addon, your own
     mod) drives Baritone through its API. This is what most people want.
   - `baritone-standalone-fabric-*.jar` — everything exposed, for using Baritone on its own.
   - `baritone-unoptimized-fabric-*.jar` — not obfuscated. Use it when reporting a bug so the stack
     trace is readable.
2. Drop it in `mods/` next to Fabric API.
3. Type `#goto 1000 500` in chat.

Verify your download against `checksums.txt` on the release. See [SETUP.md](SETUP.md) for anything
more involved, and [USAGE.md](USAGE.md) for the chat commands.

## What this fork changes

### Elytra

`#elytra` is the reason this fork exists. Upstream's implementation is good at flying a computed
path and bad at everything around it: getting into the air, and getting out of trouble once the
world stops matching the path.

This branch flies the same elytra engine as 26.2 and 26.3. It used to carry upstream's early-2025
`#elytra`; it now has upstream's 2025–2026 elytra work under the fixes below: nether-pathfinder 1.6
instead of 1.4.1, with a read/write lock between the solver and the cache updates; one pathfinder
context kept alive across goals instead of a fresh one for every `#elytra`, so the terrain it has
already packed carries over to the next flight; Baritone's own chunk cache handed to the pathfinder
by default (`elytraUseCache`), so it plans through terrain seen in earlier sessions instead of only
what the game has loaded; flight in the overworld and the end, a long-distance route above the
build limit, and a landing search spread over several ticks. Every fix below was re-applied on top
of it in the form 26.2 flies.

- **Takeoff from anywhere.** `elytraAutoJump` only knew how to walk to an overhang and step off it.
  With no overhang in reach — most of the overworld, and most of a nether highway — it spent a
  couple of seconds pathfinding and then told you to go find a cliff. It now falls back to jumping
  on the spot, opening the elytra on the way up the way a vanilla double tap does, and lighting a
  firework the instant it opens. Three ways it could previously stand still forever are fixed as
  well, including landing at exactly y=31 in the nether, where the old fixed takeoff goal was
  already satisfied where you stood.
- **A survival fallback.** When the solver ran out of options it returned a heading with no pitch,
  which in practice means holding the last pitch straight into the terrain. That is exactly the
  case that matters: the world changed under the path, a wall appeared, something knocked you off
  course. It now simulates the pitch range and flies whatever trajectory stays clear the longest,
  preferring the one that ends higher, and forces a firework when nothing else buys enough time.
- **Physics that match the server.** The flight simulation had drifted from
  `LivingEntity.updateFallFlyingMovement`: hardcoded gravity instead of the `GRAVITY` attribute, no
  Slow Falling, a cosine term from `Mth`'s lookup table with a factor vanilla does not have, a
  missing divide-by-zero guard that produced `NaN` when looking straight up or down, and drag as
  `float` where vanilla uses `double`. Every tick of error compounds across the horizon the solver
  picks a pitch from.
- **Recalculating instead of hoping.** A path node buried in terrain used to be noticed and
  ignored. The segment is now recomputed, rejoining the existing path at the last node still in
  open air.
- **`elytraPathLookahead`** exposes how far ahead the solver looks for a node to aim at (was a
  hardcoded 20). Higher cuts corners harder at firework speed.
- **`elytraStandingTakeoff`** turns the standing takeoff on and off. On by default, capped at three
  attempts so a bad spot cannot burn a stack of rockets.
- **Taking off from a hole.** Where a nether flight ends when the rockets run out is where the next
  one starts, and in the basalt deltas that is a crevice with walls a couple of blocks away on every
  side and open sky straight up. The standing takeoff asked for a path from your feet, and the
  pathfinder starts every path from the nearest 4×4×4 cube of air, found by a search that walks
  straight through walls — from a hole, very often a cube on the far side of one. The rocket flew at
  it, hit the wall and dropped back in. The path now starts from the first clear cube straight
  overhead. With a rocket burning, the survival solver takes the pitch that ends highest rather than
  the first one that survives, and it forces a rocket as soon as an impact is anywhere in its
  horizon instead of a dozen ticks out.
- **The takeoff rocket was never accepted.** It was lit in the same tick the elytra opened, which no
  vanilla client can do — its use packet goes out before the glide packet — and it carried the
  camera's rotation while that tick's movement packet carried the takeoff aim, two looks the
  server's movement checks compare. The rocket goes the tick after now, every use packet carries
  the rotation the movement packet will, and the solver assumes a rocket it has just lit is burning
  instead of planning an unboosted glide into the nearest wall while the entity is in transit. A
  takeoff the server refuses is reported as such.
- **Lava.** An elytra opens in lava but does nothing there — vanilla moves you by the fluid rules
  — so the rocket is the only thrust, and it was aimed at a path that leads through the pond's wall
  while the landing logic asked for a new path from inside the pool twenty times a second. In lava
  the process now swims up, opens the elytra, aims straight up and lights rockets until it is out;
  the landing search waits.
- **Unfinished segments.** A recomputation around an obstacle that ran out of time short of its
  rejoin node had the old path stitched on anyway, leaving a blind jump through whatever lay
  between; every recomputation ended the same way, and the solver circled next to a path drawn
  through solid ground. An unfinished segment now stands on its own and is continued from where the
  search got to.
- **A cache that disagrees with the world.** Everything the solver does runs against the
  pathfinder's copy of the world, and when that copy was wrong nothing noticed, because the
  raytraces look at the same copy. A chunk packet the client discarded was packed as a real chunk
  made of air, and a chunk whose packing was missed stayed missed until a cancel. Discarded chunks
  are skipped now, and a collision, a "we are inside a block" verdict or a failed recomputation
  re-reads the chunks around the player.
- **A hung teardown.** The pathfinder context's teardown waited without limit for a native search
  that the cancel cannot interrupt. The teardown hands back the semaphore the next engage needs, so
  one hung search silently killed every later `#elytra` for the session. The wait is bounded now,
  and a context whose search is still wedged after it is abandoned rather than freed underneath it.
- **Cancelling could crash the client.** The nether pathfinder's native context was freed once its
  own executors had drained, but the solver and the game thread raytrace through it outside those
  executors, and the octree interface caches a raw pointer into it. Running one of those against
  freed memory is a segfault, not an exception. It is freed under the lock they hold now, and every
  native call is fenced behind a flag that fails safe.
- **Cancelling `#elytra` froze the game.** The pathfinder context lives across engages, and
  re-engaging blocked the game thread on the old one until it was freed. A path calculation cannot
  be interrupted — nether-pathfinder's `cancel()` sets a flag its search loop does not read — so the
  client hung for whatever the in-flight calculation had left, up to ten seconds. The engage is
  deferred onto the teardown now, and the calculation timeout is three seconds.
- **The endless `Failed to compute path to destination`.** That same persistent context is fed
  Baritone's region cache, and a region it fails to parse is never retried, so one bad read leaves
  a permanent hole in its world and every later calculation fails against it. Three consecutive
  failures discard the context so the next attempt starts from a clean cache; skipped while flying,
  where a reset would drop the elytra.
- **Segfault in `getChunkOrDefault`.** The native path calculation ran under the read lock whenever
  terrain prediction was off, on the theory that it only reads the cache. With `elytraUseCache` it
  also parses region files into it, and an insert that rehashes the map under the solvers' lookups
  is heap corruption. A path calculation is always a writer now.
- **`#elytra` going idle mid-engage.** An engage deferred behind the old context's teardown left the
  process without a behavior, so it reported itself inactive and dropped its destination; the
  pathing manager stopped ticking it and anything polling for the goal issued it again. It stays
  active and keeps its destination until the engage lands.
- The above-build-limit fallback divided by a horizontal distance of zero, making every step of a
  straight-up path `NaN`, and compared a squared distance against an unsquared 32.
- **The XaeroPlus path overlay.** XaeroPlus finds the elytra path by field name, and the obfuscated
  jars renamed those fields, so the path never showed on its map. They keep their names now.
- **The collision sweep collapsed when flying backwards.** The box swept ahead of the player to
  check the next tick's motion was built by inflating the hitbox by the motion vector, and inflating
  by a negative amount shrinks a box instead of extending it, so any flight along the negative side
  of an axis — west, north or downwards — checked a box smaller than the player, or no box at all,
  and flew into terrain the raytraces never saw. The box is now extended towards the motion, which
  covers the full swept volume in every direction.
- **A solver wait without a limit.** A cancelled or restarted engage could wait forever on a solver
  run that never got scheduled, hanging `#elytra` until a restart; the game thread no
  longer waits on the solver at all: this branch now runs upstream's non-blocking solver.
- **A path failure reported from the wrong thread.** When the pathfinder could not find a path it
  reported back from its own worker thread straight into the state the game thread owns. It is
  handed to the game thread first now.
- **An out-of-range goal while flying.** Setting a goal with a y the pathfinder cannot fly to, or one
  that is neither a block nor an XZ goal, while `#elytra` was flying threw an exception out of the
  command instead of a message. It is refused in chat and the flight continues.

### Chunk cache

- Region files were rewritten in place, from the cache save thread, while everything else was
  reading them. A read that landed mid-rewrite got a truncated gzip stream and threw away a
  512×512 region's worth of cached terrain. Saves are written to a temp file and renamed over the
  old one, so a reader sees either the previous region or the new one. This is what the nether
  pathfinder reads with `elytraUseCache` on, the default, and a region it fails to parse is gone for
  the rest of the flight. Waypoint files were rewritten in place the same way, and a crash
  mid-write lost every waypoint of that tag; they get the same treatment.
- **The elytra pathfinder reads the cache too.** With `elytraUseCache` on, the nether pathfinder
  is pointed at the region files, so the settings below shape what `#elytra` knows about terrain the
  game has not loaded as well as walking paths and `#find`. Turn it off and the pathfinder sees only
  the chunks loaded this session.
- **RAM is bounded.** Regions were only dropped from RAM after the ten minute save, and only by
  distance from the player, so nothing capped how much of the cache stayed resident on a long trip.
  A maintenance thread now saves changed regions every 30 seconds (`cachedRegionsSaveIntervalSeconds`),
  drops regions nothing has touched for three minutes (`cachedRegionsIdleSeconds`), and then the
  least recently used ones while the cache is over 192 MiB (`cachedRegionsRamBudgetMB`). A region
  with unsaved changes stays as long as those changes can still be written; with `chunkCaching` off,
  or no cache directory, nothing ever saves a region, and such regions are evicted like any other
  instead of pinning RAM for the whole session. A path calculation that reaches a region on disk but
  not in RAM loads it back in the background (`cachedRegionsLoadOnDemand`), so terrain seen in an
  earlier session counts again.
- **Overworld water was packed wrong.** The packer handed the block classifier a y relative to the
  section, which it treats as absolute, and the overworld starts at y −64: the checks for flowing
  water next to a block and at a chunk edge read 64 blocks above the real ones, so a water source
  beside flowing water was cached as plain water, and water at y 256 and up indexed past the end of
  the section array and aborted the rest of that chunk's pack. The nether, whose floor is y 0, was
  never affected.
- **Less packing.** The check meant to skip empty sections tested for `null`, which modern chunks
  never are, so every all-air section cost 4096 block lookups to pack to zeros: most of an overworld
  column above the surface and the nether above the roof. Those are skipped now, and a chunk that
  unloads unchanged since it was packed on load is not packed again
  (`repackUnchangedChunksOnUnload` brings that back).
- **Server folder names.** Only Windows had the colon of a `host:port` server replaced, so on an
  NTFS drive mounted under Linux such a server never got a cache directory and every region save
  failed. Names are sanitised on every platform now, and an existing directory under the old name
  keeps being used.

### Pathfinding correctness

- Descending onto a block counted one block of fall too many; the fall ends on top of the block.
- `GoalRunAway` folded its bounding box's max corner against the running minimum, so with more than
  one position the box collapsed towards the minimum corner.
- The dimension height check compared a y coordinate against a block count, letting the search
  climb 64 blocks above the overworld build limit.
- Waterlogged fences, walls, panes, bars, stairs and leaves were treated as plain water and walked
  into.
- `fullyPassable` listed the blocks you cannot jump through one at a time, so powder snow, honey,
  berry bushes and anything in `blocksToAvoid` were considered jumpable. The hitbox is
  the same width in the air as on the ground.
- `GoalNear` and `GoalRunAway` squared `int` coordinate differences, which overflow: a point 65,536
  blocks away could satisfy a two-block `GoalNear`. `GoalRunAway` also truncated its radius and
  threw when hashed without a y constraint.
- `#find` searched the cache around the player's y where it meant their z.

### Pathing thread

- `ToolSet` read the live inventory from the calculation thread — a data race with the game thread —
  and cached break speeds in a plain `HashMap`. The hotbar and selected slot are now snapshotted on
  construction and the cache is concurrent.
- `assumeWalkOnWater` was read off the settings mid-calculation, so flipping it made the cost
  function inconsistent with the nodes already expanded. It is read once per `BlockStateInterface`.
- `cancelRequested` is written by the game thread and read by the calculation thread, and was not
  `volatile`.
- `bestPathSoFar` allocated a `BetterBlockPos` per node on every tick a calculation was running,
  before the cheap checks that almost always decide the outcome; `PathExecutor` built a whole
  `CalculationContext` per tick to read two fields off it.

### Commands and schematics

- `#path` with no goal set reported that it was pathing. It says `No goal set`.
- `#build` compared the properties of the wanted block state and the placed one by identity rather
  than by value, so a block whose state matched in every way could still be read as wrong, broken
  and placed again.
- The Litematica bridge referenced one of Litematica's world classes in a way that made the JVM
  load it while loading the bridge itself, before Litematica was ready; the bridge failed to load
  and `#litematica` did not see Litematica at all.
- Baritone's own `BetterBlockPos` leaked into Minecraft's block entity map through the reach and
  block-centre helpers, where the game later looked it up with a plain `BlockPos` and missed. The
  helpers hand the game a plain position now.

### 26.2 and 26.3 only

- Nether pathfinder chunk packing wrote solid sections as air, so `#elytra` planned paths straight
  through terrain. The 26.2 port had replaced the removed `LevelChunkSection.SECTION_SIZE` (4096,
  blocks per section) with a local `16`, and the all-solid fast path then memset 2 bytes instead of
  512.
- Baritone's threadpool threads are daemon threads. As of 26.2 the game waits on non-daemon threads
  at shutdown and files a crash report if any are still alive. (This branch has upstream's version
  of the same change, below.)
- **`#mine` stopped picking up items.** Upstream's #5058 resolved loot tables through the client's
  registries, which never contain them, so every block had no drops. Reverted, as upstream did.

### Walking, mining, farming and building

Bugs found by going through upstream's open issues against this code. Most of these exist upstream too. Where
upstream has merged a fix of its own by 2026-12-22 (#5207, #5208, #5212, #5215 to #5218, and `93bbef803` outside
the elytra code), that one is used.

- **Walking.** Mud can be walked on, and bottom slabs climbed from mud and soul sand. Pillaring works while
  standing in tall grass. Wither roses are avoided. A door that blocks the end of a diagonal is noticed.
  Wading costs about what it takes, so paths prefer land again. With `allowWalkOnMagmaBlocks`, it also
  sneaks while mining its way off the magma.
- **Bucket falls.** The water is placed while sneaking, so landing on a crafting table or a furnace no
  longer opens it, falls aren't planned onto blocks that would take the water in, and only water a bucket
  can hold is picked up again.
- **Clicking.** Placing uses the rotation Baritone is aiming with, also with `freeLook` on, a failed or
  successful use ends the click the way it does in the game, and a block that is being mined is let go of
  when Baritone stops.
- **`#mine`** keeps exploring after the last known ore, stops hitting a block that turned into something
  else, releases the mouse when it is done, doesn't lose ores at the edge of its reach, and with
  `allowOnlyExposedOres` looks further than the first few hidden ones.
- **`#goto <block>`** looks for the block again while it is exploring.
- **`#farm`.** Only blocks with work to do count towards `farmMaxScanSize`, so ripe crops behind a field that
  is still growing are found. `#farm <range>` stays in its range when it picks up drops, and drops on
  soul sand are picked up.
- **Builder.** Blocks that can't be broken are left alone instead of being clicked forever. Standing in
  candles or snow layers no longer makes it think those are missing. Positions that were wrong when their
  chunk unloaded are looked at again.
- **Elytra.** With a goal inside a solid block the landing search starts at the end of the path instead of
  finding nothing. Nylium, snow blocks and the floor of basalt deltas away from lava count as landing spots. If
  there's no path while gliding it asks for one again. An inventory swap that has to wait until we stand still no
  longer stops the steering.
  While a path search has the terrain locked, up to three seconds, it keeps steering at what it steered at last
  instead of flying wherever the camera points, and a solver that doesn't stop can't freeze the next `#elytra`.
  Out of lava it lets go of jump before each try to open the elytra, which only opens on a new press.
- **Settings.** An empty list stays empty after a restart, and setting names work with the system set to
  Turkish.
- **Cache.** Chests, ladders and cobwebs in cached overworld chunks are at their real height, and so is
  the extra cost near bedrock.
- **Rendering.** The beam over an XZ goal covers the whole height of the world, also when seen from high up.
- **API.** `BlockChangeEvent` is also sent when a single block changes, not only for updates of several.

### Later upstream

Upstream work merged after this branch's base, picked onto it with its authors kept. This branch had
fallen behind the others on upstream, so this is more than the newer versions took: it is now level
with upstream's 1.21.4 branch except for upstream's Java port of nether-pathfinder, which is not part
of this fork, and the places where this fork's own fixes are kept instead (the elytra code, the
thread-safe `ToolSet` cache, the region cache).

- **Security.** A server could make a clicked chat component run an arbitrary Baritone command. It
  cannot any more.
- **Faster pathing.** The pathfinder considers more movements per second (1.2 to 1.6 times as many
  in upstream's offline benchmark): the dimension bounds are read once per calculation, A\* keeps
  its nodes in flat cells with a primitive heap, and the block predicates the cost functions ask
  over and over are precomputed into a field on every block state. A search gets a 64k-entry block
  cache and a memo of mining costs while it runs and drops them when it ends, so the game thread
  checking costs against the same context can no longer read one block's key with another block's
  value.
- **Faster cache reads.** Region files load about three times faster by upstream's measurement
  (buffered streams, the height map worked out 32 columns at a time; the files are byte-identical).
  `#explore` queues one background load per region instead of a thread per chunk per tick, the block
  scanner stops at the number of hits the caller keeps, and building, following, `#mine`'s ore
  tracking and the get-to-block rescan lost their quadratic or lock-holding steps. A path search holds the elytra
  pathfinder's lock for as long as it runs, and the elytra solver used to block on it for all that
  time, uninterruptibly; it now waits in 100 µs steps, takes the lock the moment the search ends,
  and gives up when the tick cancels it.
- **Doors.** Most movements, diagonals included, open doors on their way through, door passability
  goes by which side of its block the panel sits on (facing, hinge, open or shut), and a fall out of
  a doorway no longer loses the path.
- **Ladders and vines.** Ladders, vines and nether vines are climbed and crossed by holding jump the
  way a player does, nether vines count as climbable everywhere ladders and vines do (falling
  through them included, and `allowVines` covers them), and swimming past a vine no longer gets
  stuck on it.
- **Movement.** Optional sprint jumping on straight and diagonal stretches, and head-hitter jumps
  under low ceilings. `allowSwimming` swims along the waterline, head out, instead of bobbing
  through water. Its hook on the entity class only acts with the setting on; the one on the player
  makes the swim pitch follow Baritone's rotation whenever Baritone is steering, setting or not, so
  in the swimming pose the vertical pull follows the look the server is sent rather than the
  camera's. Sneaking was
  slowed twice, once by Baritone's input and once by vanilla. A waterlogged block with a solid top,
  such as a top slab, is a floor rather than water, `jumpPenalty` applies to diagonal ascents too,
  and the sneaking eye height comes from the game instead of a constant. Bridging walks in whichever
  direction reaches the edge, with the yaw rounded to 45 degrees, instead of turning to look forward;
  with `assumeSafeWalk` on it leaves edge safety to the other mod; pillaring always sneaks.
  Tripwires are avoided by default (`blocksToAvoid`). Jumps and falls respect the dimension's real
  build limits rather than 0 and 256 (`allowJumpAtBuildLimit` replaces `allowJumpAt256`, which is
  kept but does nothing).
- **Magma and Frost Walker.** With `allowWalkOnMagmaBlocks` on, paths may cross magma and sneak over
  it instead of avoiding it; with Frost Walker boots on, magma is walked over without sneaking and
  costed as plain walking, and the enchantment only counts in the slot it works in.
- **Elytra.** Cutting loops out of a path kept the wrong end of it (A B C B D C became A B D). The
  landing search treats cave air as air. It also searches outward from the player:
  seeded only at the goal block, it never found a spot when that block was solid (a `#goal x z`
  aims at y 64), and the player circled until the rockets ran out. The current path is readable through the API
  (`IElytraProcess.getPath()`).
- **Block positions hash the same.** Every `Vec3i` hashes like a `BetterBlockPos` now, so an equal
  `BlockPos` and `BetterBlockPos` no longer land in different hash buckets. The overwrite is global:
  it also reaches the integrated server of a singleplayer or LAN-hosted world, where vanilla's
  redstone wire then updates its neighbours in a different order than without Baritone. Multiplayer
  servers are unaffected.
- **Mining, building and commands.** `#pickup` collects dropped items, optionally by id. `#follow`
  can be limited to targets in range (`followTargetMaxDistance`). Placing into fluid source blocks
  and flowing fluid can each be turned off. `#mine` counts what a Silk Touch pickaxe drops as a
  wanted drop and keeps block state selectors while doing so, skips blocks it is told not to break
  instead of stalling on them, and breaks from eye level outwards. `#farm` can stay active while its
  crops are still growing. `#build` explains what went wrong, including schematic formats it cannot
  read, and the builder's current layer is readable through the API. The pickaxe and throwaway blocks
  are only moved to the hotbar while pathing. `#resume` no longer unpauses the builder while saying
  "Not paused", the builder keeps a held sneak while picking what to break, `#tunnel` parses its
  arguments like every other command, `#eta` picks sensible units, help texts are current, pasting a
  selection from the clipboard names the schematic properly, item ids complete from the item
  registry, tab completion finds modded ids typed without their namespace and no longer fails on an
  invalid one, exception messages no longer print coordinates, and `GoalAxis.equals(null)` returns
  false instead of throwing.
- **Exiting the game.** The shared thread pool's threads are daemon threads, so the client exits
  instead of waiting on them.

New settings and their defaults:

| Setting | Default | What it does |
|---|---|---|
| `elytraUseCache` | `true` | the elytra pathfinder reads Baritone's region cache |
| `elytraCustomAllocator` | `true` | the elytra pathfinder uses its own memory allocator |
| `elytraAllowTightSpaces` | `false` | let the elytra pathfinder fly through tighter spaces |
| `elytraAllowAboveRoof` | `false` | let the elytra pathfinder fly above the nether roof |
| `elytraAllowAboveBuildLimit` | `true` | fly long overworld and end trips above the build limit |
| `elytraLongDistanceThreshold` | `500` | trip length in blocks from which the route goes above the build limit |
| `allowWalkOnMagmaBlocks` | `false` | path over magma, sneaking on it |
| `allowJumpAtBuildLimit` | `false` | allow jumping at the top of the world (replaces `allowJumpAt256`) |
| `allowPlaceInFluidsSource` | `true` | place blocks into fluid source blocks |
| `allowPlaceInFluidsFlow` | `true` | place blocks into flowing fluid |
| `followTargetMaxDistance` | `0` | `#follow` ignores targets further away than this; 0 means no limit |
| `headHitters` | `false` | sprint jump under low ceilings on flat movements |
| `headHittersDiagonal` | `true` | also on diagonals, when `headHitters` is on |
| `sprintJumping` | `false` | sprint jump along straight stretches, up single steps and down small hills |
| `sprintJumpingDiagonals` | `true` | also on diagonal stretches, when `sprintJumping` is on |
| `allowSwimming` | `false` | sprint swim along the waterline |
| `farmWaitForGrowth` | `false` | `#farm` stays active while its crops are still growing |
| `mineDropsConsiderSilkTouch` | `true` | `#mine` counts Silk Touch drops as wanted drops |

`blocksToAvoid` now defaults to tripwire instead of an empty list.

## Building

Java 21 for the `1.21.x` branches, Java 25 for `26.x` (see the table above).

```sh
./gradlew build          # jars land in dist/, with checksums.txt
./gradlew test
```

Tagging `v<version>-<mc>` on a version branch builds it and publishes the release.

## Docs

- [Features](FEATURES.md)
- [Installation & setup](SETUP.md)
- [Usage (chat control)](USAGE.md)
- [Settings](https://baritone.leijurv.com/baritone/api/Settings.html#field.detail)
- [API Javadocs](https://baritone.leijurv.com/) (upstream)

## API

The API is heavily documented. Anything outside the `baritone.api` package is not supported by the
API release jar.

```java
BaritoneAPI.getSettings().allowSprint.value = true;
BaritoneAPI.getSettings().primaryTimeoutMS.value = 2000L;
BaritoneAPI.getProvider().getPrimaryBaritone().getCustomGoalProcess().setGoalAndPath(new GoalXZ(10000, 20000));
```

## Credits

Baritone is by [leijurv](https://github.com/leijurv) and
[its contributors](https://github.com/cabaletta/baritone/graphs/contributors); it grew out of
[MineBot](https://github.com/leijurv/MineBot/). The Fabric branches this fork tracks are maintained
by [MeteorDevelopment](https://github.com/MeteorDevelopment/baritone). The elytra pathfinder is
[nether-pathfinder](https://github.com/babbaj/nether-pathfinder) by
[babbaj](https://github.com/babbaj).

For help with Baritone itself, the [Baritone Discord](http://discord.gg/s6fRBAUpmr) is the place to
ask. Issues with *this fork* belong [here](https://github.com/dekrom/baritone/issues).

## License

LGPL-3.0, same as upstream. See [LICENSE](LICENSE).
