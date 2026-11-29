# Tellus

Tellus is a multiloader mod for Fabric, Forge, and NeoForge that recreates real-world terrain in Minecraft by generating Earth-scale landscapes from geographic data. It focuses on realistic elevation, biome placement, and climate-driven time and weather, aiming to make the world feel like a playable map of our planet.

![Tellus header image](images/Header%20image.png)

Inspired by Gegy's Terrarium: https://modrinth.com/mod/terrarium

Survival note: Some survival features are still missing (including certain structures and biomes). While a survival world is possible, upcoming updates may break those worlds; for now Tellus is better suited for testing and exploration than long-term survival.

Internet & data note: Tellus requires an active internet connection and will not work offline. It downloads terrain, land cover, climate, and weather data on demand; expect ongoing data usage that varies with how much of the world you explore.

Server support note: Tellus must be installed on the server, but is not required on clients. Official server support is not available yet; for now you should create the world in singleplayer first, then move that world to the server (with Tellus installed) so new chunks generate with Tellus.

*Note: generative AI was used during the creation of this mod.*

## Supported Minecraft versions

| Minecraft Java Edition | Loaders | Java runtime |
| --- | --- | --- |
| 1.20.1 | Fabric, Forge | 17 |
| 1.21.1 | Fabric, NeoForge | 21 |
| 1.21.11 | Fabric, NeoForge | 21 |
| 26.2 | Fabric, NeoForge | 25 |
| 26.3 | Fabric, NeoForge beta | 25 |

For 26.3, use Fabric Loader 0.19.5 or later with Fabric API 0.160.5+26.3 or later, or NeoForge 26.3.0.3-beta or later for Minecraft 26.3. Distant Horizons 3.3.1 is supported, including the Tellus fork for extended-height worlds and managed terrain downloads.

On 26.3, the Dappled Forest mixes through the forest of cool continental climates (Köppen Dfb, Dwb, and Dsb) in clumps of a few trees, about 60% of it, so autumn and green crowns blend like a real mixed forest. This covers New England, the Great Lakes, the Canadian aspen parkland, and the forest-steppe from Poland to Siberia. Forests that Tellus maps as taiga or conifer forest keep their taiga. Custom Trees grows red, orange, and yellow poplars there, Random Biomes can select the biome, and Abandoned Camps can place its Dappled Forest camp. Newly generated chunks use this mix, so biome edges may be visible at old chunk borders in existing 26.3 worlds.

Build all targets with `./gradlew build`, or only the new targets with `./gradlew -PtellusTargets=mc263,mc263-neoforge build`. See [26.3 compatibility notes](docs/minecraft-26.3.md) for the shared-source layout, validation, and possible follow-up features.

## Features

- Earth-scale terrain generated from geographic elevation data
- Highly customizable terrain generation (scale, height limits, and more)
- Built-in terrain preview screen for visualizing settings before world creation
- Biomes placed to match real-world climate regions
- OSM roads, buildings, and map features generated with Arnis-derived logic
- Real-time inspired weather and time systems (optional)
- Distant Horizons integration for long-distance terrain rendering
- In-game map for finding real-world places and their block coordinates, with standard, topographic, public transport and railway maps, waypoints for Xaero's Minimap, a minimap of its own, and teleporting for operators

Houses use coordinated facades, framed windows, entrance canopies, and pitched roofs with enclosed attic space. High rises have a wider podium, aligned window bays, and upper setbacks that preserve usable floors. At 1:1 world scale, interiors use footprint-aware rooms, clear door approaches, furnished living and work areas, and continuous stairs with landings, guardrails, and floor openings. Very small multi-storey footprints use a ladder when a complete staircase cannot fit. These changes apply to newly generated chunks; existing buildings are not rebuilt automatically.

Entrances are selected on the rasterized footprint and must connect to the main interior. Doorways favor accessible street-facing walls, keep clear of neighboring buildings and enclosed courtyards, and reserve a passage through recessed or angled facades. Trim, furniture and stairs stay out of that passage. Small landings and steps connect the threshold to uneven outside ground. At 1:1 scale, all chunks of a building use the same foundation samples to keep floor heights aligned.

Street lighting uses steel poles, flat cantilever arms, and white light fixtures. Pedestrian streets get compact post lights; local streets use a regular row along one verge; collectors use alternating sides; wide boulevards use opposite pairs. Motorways and rural paths only receive mapped lights. Pole positions follow the complete road geometry, stay outside travel lanes and junction approaches, and remain consistent across chunk boundaries. Mapped lights take priority over generated ones. Whole fixtures are checked for ground support, water, buildings, and walking clearance before placement. Individual lamps are omitted above 1:8 scale; Distant Horizons uses the same layout at its finest detail levels. Existing generated chunks retain their previous lights.

## Third-Party Code

Tellus includes code derived from Arnis.

Copyright (c) 2022-2026 Louis Erbkamm (louis-e)

Licensed under the Apache License, Version 2.0.

Source: https://github.com/louis-e/arnis

## Distant Horizons Integration

Tellus integrates with Distant Horizons (DH) 3.3 or later using API 7.1. When DH is installed, Tellus registers a world-generation override for Tellus worlds, so distant terrain is built using Tellus data and settings instead of generic vanilla sampling.

- **Fast mode**: Tellus provides a custom LOD generator that samples its elevation, land-cover, climate, and water data directly to build distant terrain quickly and consistently with your world settings.
- **Detailed mode**: Tellus delegates to DH's chunk-based generator for far terrain, which is more accurate but significantly heavier on performance.

Because Tellus worlds are Earth-scale, DH is strongly recommended and is almost essential for comfortable exploration and long-distance views.

The `3.3.1-tellus.1` fork preserves extended-height LODs and Iris compatibility, adds download-aware generation scheduling, and includes DH's 3.3 rendering improvements and 3.3.1 NeoForge translation fix. Use the matching updated Tellus jar with it. See [compatibility and build notes](docs/distant-horizons-3.3.1.md).

## Commands

- `/tellus map`: Opens the map (also bound to M). Any player can place a marker to see its block coordinates and switch between the standard, topographic, public transport and railway maps. Only players with gamemaster permissions can teleport to the marker. With Xaero's Minimap installed, Add Waypoint opens its New Waypoint screen with the marker's X and Z filled in (no height, so the waypoint sits at your own height); the waypoint then also shows on Xaero's World Map. The map keeps its zoom and map type until you leave the world or server.
- Minimap: press N (rebindable under Controls, "Show/Hide Tellus Minimap") or use the Minimap button at the top of the map to show a minimap in the top-right corner. It follows your position, points the way you face, shows about 256 blocks across, and uses the map type last picked on the map; the setting is kept in `config/tellus-client.properties`. It moves below the status effect icons when they are shown.
- `/tellus weather`: Shows local Tellus weather and time information at your current position.
- `/tellus config weather enable_realtime_time <true|false>`: Overrides the real-time time setting on the server (requires gamemaster permissions).
- `/tellus config weather enable_realtime_weather <true|false>`: Overrides the real-time weather setting on the server (requires gamemaster permissions).
- `/tellus config teleport_progress <true|false>`: Overrides the Teleport Progress setting on the server until it restarts (requires gamemaster permissions).
- `/tellus config map_edge_teleport <true|false>`: Turns moving players across the map edges on or off on the server until it restarts, overriding Map Edge Wrap (requires gamemaster permissions). The world past the edges stays empty either way.

More commands will be added over time.

<details>
  <summary>Settings</summary>

These options are available in the "Customize World Generation" screen when creating a Tellus world.

![Tellus config screen](images/Config%20screen.png)

### World Settings
- **World Scale**: Controls the real-world meters represented by one block at the equator. Mercator's latitude distortion is accounted for automatically. Lower values create more detailed, larger worlds; higher values compress distances and features. Current limits are 1:1m to 1:1km per block.
- **Automatic Height Scaling**: Enabled by default. Applies the local Mercator latitude correction so terrain keeps the same true scale vertically and horizontally; disable it to use the configured height multiplier uniformly.
- **Increase Height**: Enables the experimental range Y=-640..10447. With Automatic Height Scaling enabled, sea level stays at Y=0, Mercator height correction is exact through about 51.3° latitude at 1:1 scale, and deep oceans compress toward 384 blocks. With it disabled, Everest reaches Y=10240, sea level moves to Y=1392, and oceans can compress toward 1520 blocks while retaining up to 512 blocks of underground terrain. Earlier Increase Height worlds use an incompatible coordinate profile. Unavailable while Sable (Create Aeronautics) is installed, because Sable stores its sub-levels outside the coordinate range this option supports; existing Increase Height worlds will not load until Sable is removed.
- **Terrestrial Height Scale**: Additional multiplier for elevation above sea level, applied after the automatic Mercator latitude correction. Higher values produce taller mountains and landforms.
- **Oceanic Height Scale**: Additional multiplier for elevation below sea level, applied after the automatic Mercator latitude correction. Higher values deepen oceans and trenches.
- **Height Offset**: Shifts all terrain up or down by a fixed number of blocks. Use this to raise or lower the entire world.
- **Max Altitude**: Upper world limit in blocks. Set to Automatic to let Tellus compute a safe cap based on your scale settings.
- **Min Altitude**: Lower world limit in blocks. Set to Automatic to let Tellus compute a safe floor based on your scale settings.
- **Teleport Progress**: On by default, also in worlds created before the setting existed. When you teleport with the GeoTP map, a chat message says the destination is being prepared and a progress bar shows at the top of the screen until you arrive. The bar is an estimate, because Tellus cannot tell in advance how much terrain data a destination needs.
- **Map Edge Wrap**: On by default, also in worlds created before the setting existed. Nothing is generated past the map edges (±180° longitude, and in the north and south where the map data ends: about 85.05°N, where the ocean data stops, and 85°S, where the elevation data stops; each snapped inward to whole chunks); an invisible barrier stands in the first empty column. A player who comes within half a block of an edge is moved to the other side, with the vehicle they ride: across the 180th meridian to the same latitude, or over the pole to the far side of the map, facing away from it. Only that player moves. The two sides do not overlap, so each crossing skips the few blocks between them, and while they move toward an edge, the place they will arrive at is loaded, so they arrive in finished terrain. The player is set down at the same height above the ground as before: on the ground, on the water, or at the same height in flight. Nether portals that would lead past an edge lead to the nearest place inside the map instead. Animals, items and empty boats or minecarts that reach the edge near a player, or near where that player would arrive, cross too. A vehicle with riders waits at the edge until the other side has loaded (a message says so), then crosses with them; if that takes over a minute, the riders cross without it. Chunks past the edges that were generated before as flat plains stay until you delete them. Not available at world scales below 1:1, where the edges lie outside the coordinates a world can store.
- **Water**: Uses Overture Maps `subtype=ocean` surface polygons as the sole ocean and coastline authority. Physical sea and ocean labels do not generate water. Rivers and lakes retain their own Overture feature kinds, and ocean floors use OpenWaters bathymetry with a corrective coastal safety ramp.

### Ecological Settings (work in progress)
These options are currently locked and not adjustable yet. They describe what will be configurable in a future update.
- **Tree Density**: Will control how many trees spawn in eligible biomes.
- **Aquatic Vegetation**: Will enable kelp and seagrass in water.

### Geological Settings
The cave and underground generation system is still work in progress, so expect changes here.
- **Cave Generation**: Projects modern Overworld cave density throughout the configured terrain shell, with supplemental tunnels and ravines.
- **Ore Distribution**: Generates mineable ores and raw ore blocks independently from decorative host-rock patches.
- **Geological Stone Patches**: Optionally generates buried granite, diorite, andesite, and tuff patches. This is disabled by default.
- **Lava Pools**: Enables underground lava pools.
- **Underground Depth**: Controls how far the terrain shell, caves, ores, cave biomes, and underground structures extend below the local surface.

Tellus reads the live `minecraft:overworld` noise settings, so compatible data packs and mods that replace the Overworld density router can influence its modern cave field. Mods that add biome-registered custom carvers are not currently supported by the Tellus surface-relative carver runner.

Worlds created with earlier 0.8.1 builds keep their already-generated chunks unchanged. Newly generated chunks use the corrected full-depth underground rules, so underground seams may be visible at old chunk borders.

### Structure Settings
This section lets you toggle vanilla structures and world features on or off, such as villages, temples, monuments, ruins, and underground features like Deep Dark and amethyst geodes. Some structures (notably Deep Dark and certain ocean structures) may not generate properly yet and are still work in progress. Explorer maps from chests and cartographers are left out, because finding their targets would load real-world terrain for tens of kilometres on the server thread and freeze the game; shipwreck and ocean ruin treasure maps are unchanged.

- **Add Abandoned Camps** (26.3 only, off by default): Generates the 26.3 abandoned camps in their vanilla biomes. Tellus terrain is not reshaped around structures, so a camp is only kept where every piece sits on dry ground within one block of its floor, away from mapped roads, buildings, and landmarks. Tellus trees are kept off the camp so its chests, barrels, and beds stay intact.

### Real-Time Settings
- **Real-Time Time**: Syncs the in-game day/night cycle to real-world time based on your in-game location, so sunrise and sunset match that location's local clock.
- **Real-Time Weather**: Pulls live weather conditions for your location and mirrors them in-game (rain, thunder, or snow) instead of Minecraft's default weather rolls.
- **Local Time by Longitude** (Minecraft 26.3, off by default): Keeps Minecraft's own 20-minute day but shifts it by each player's longitude, like sun time on Earth. The server's clock is the time at 0°, and every 15° east is an hour later, about 55,700 blocks at the default scale, so walking barely moves the clock while a map teleport can move it by hours. Every player sees the sky for where they are, also on clients without Tellus. The server follows the same local time: beds work where it is night, undead burn and monsters spawn by the daylight where they are, and phantoms, villager schedules, bees, cat gifts, eyeblossoms, turtle eggs and daylight detectors go by the local time, as do the day checks of ticking entities such as undead seeking shade. Only players where it is night count towards the sleeping percentage (counted, as in vanilla, whenever someone gets into or out of bed), and skipping the night lasts until the last sleeper's morning, moving everyone else's clock on by the same amount, as vanilla does. Raids, wandering trader and pillager patrol spawns and village sieges stay on the shared clock, and `/time` sets and shows the time at 0°; `/tellus weather` shows the player's local time. Across the date line the time of day matches but the date does not, so the moon phase changes by one when you cross the map edge. Turn it on with `/tellus config local_time true`; the setting is saved in the world folder under `tellus/server-options.properties` and has no effect while Real-Time Time is on.
- **Historical Snow Coverage** (work in progress): Tracks recent temperature and snowfall data to decide if snow should appear and persist on the ground, creating more realistic seasonal snow coverage.
- **Lake Freezing**: On by default, also in worlds created before the setting existed. Mapped lakes, ponds and reservoirs freeze from the shore inward when the real-world air temperature is at or below 0 °C and the last three days averaged at or below 0 °C. Their ice melts back to water when it is above 0 °C and the last three days averaged above 0 °C; in between, a lake keeps its ice or open water. Rivers, streams, canals and the sea never freeze. It uses the Open-Meteo temperature that Tellus reads even when Real-Time Weather is off. Turn it off and no water freezes in Tellus worlds; ice that has already formed stays until light melts it, as in vanilla.

Snowfall and snow melt follow the same Open-Meteo temperature, with or without Real-Time Weather. Precipitation falls as snow at or below 2 °C and as rain above it. Snow layers on the ground melt above 2 °C, a layer at a time and more often the warmer it is, until at 10 °C or more every random tick takes one; a light thaw leaves patches before the last snow goes. Snow that Tellus lays itself stays: while Real-Time Weather reports snow, and where Historical Snow Coverage says recent snow still lies. Snow blocks, powder snow and glaciers never melt. Where Tellus has no temperature for the area, snow layers only melt by light, as in vanilla.

The temperature is local to each player, also in multiplayer. Tellus reads it at the points of a grid about 32 km apart (1,067 blocks at the default scale), for the points around each player in the Overworld, and refreshes each point every 30 minutes; players near each other share points. Between points the temperature is blended, so from the same Minecraft rain a player where it is freezing sees snow while one somewhere warm sees rain. A point keeps its last temperature for up to three hours if Open-Meteo cannot be reached, and is forgotten 30 minutes after the last player left its area. Tellus asks Open-Meteo for at most 60 points a minute and 300 an hour. Where no point is known, such as chunks far from every player, the biome decides as in vanilla. With Real-Time Weather on, whether it rains or snows still comes from one place for the whole server, but which of the two falls follows the local temperature. Clients need Tellus installed to draw the right kind of precipitation; without it they draw the biome's, while the snow that settles and the ice that forms are still Tellus's.

### Compatibility Settings
- **Distant Horizons Render Mode**: Fast uses Tellus's LOD generator to build simplified distant terrain quickly with lower cost. Detailed asks Distant Horizons to use full chunk generation for far terrain, which is more accurate but significantly slower and heavier. For most setups, keeping Fast LOD generation is recommended.
- **Coming Soon**: Additional compatibility options are work in progress and currently unavailable.

### Cache
- **OSM data**: Cached map, road, and water tiles used by Tellus map and OSM features. Deleting will force re-downloads as needed.
- **ESA WorldCover land cover**: Official 10 m categorical COG pixels and internal overview levels, fetched and cached by compressed byte range for biome and vegetation lookups.
- **ETH canopy height**: On-demand 10 m canopy-height tiles used to keep procedural tree dimensions at a real-world 1:1 vertical scale.
- **Koppen climate**: Cached climate raster used for biome climate classification.
- **Mapterhorn terrain**: Cached elevation and source-coverage tiles used for terrain height sampling.
- **OpenWaters bathymetry**: Cached bathymetry tiles used for ocean and underwater terrain.
- **NOAA OISST v2.1**: Cached sea-surface temperature and sea-ice blocks used for ocean climate.
- **Preloaded terrain**: Terrain areas prepared with Preload Terrain. Deleting removes them; preload the area again to restore fast generation.
- **Total**: Combined size of all Tellus caches (read-only).
- **Delete cache / Delete all cache**: Removes cached data to free disk space; data will be re-downloaded or rebuilt as needed.
</details>

<details>
  <summary>Data Sources</summary>

### ESA WorldCover land cover
- ESA WorldCover 2021 v200 is sampled at its native approximately 10 m resolution for close terrain. Its built-in 20–640 m COG overviews are selected for larger world scales and LOD requests.
- Tellus requests only the compressed TIFF blocks needed for the explored area and stores them in a bounded local cache; it does not download complete 3° source files.
- The decoded memory cache defaults to 64 MiB and the compressed disk cache to 512 MiB. Override them with `tellus.worldcover.memoryCacheMb` and `tellus.worldcover.diskCacheMb`; mirrors can use `tellus.worldcover.baseUrl`.
- © ESA WorldCover project 2021 / Contains modified Copernicus Sentinel data (2021) processed by ESA WorldCover consortium.
- ESA WorldCover license: CC BY 4.0.
- Overture Maps base-theme land cover remains an availability and out-of-coverage fallback. © Overture Maps Foundation; base-theme license: ODbL.
- https://esa-worldcover.org/en/data-access
- https://docs.overturemaps.org/attribution/
- In-game processing: the primary COG is fetched with HTTP byte ranges and sampled directly; Overture fallback vectors use PMTiles byte ranges and a compact raster cache.

### ETH Global Canopy Height 2020
- All supported Minecraft and loader targets use the 10 m global canopy-top-height product by Lang et al. for procedural tree dimensions when Custom Trees is enabled.
- Only official ArcGIS Living Atlas LERC tiles intersecting explored terrain are requested. Native level 13 remains in use through common full-detail scales such as 1:30; coarser overview levels are selected for larger preview/LOD requests.
- Tree height remains one block per metre regardless of the horizontal world scale. ESA tree cover gates placement, while the ESA + Köppen + RESOLVE biome result selects the growth form and Minecraft log/leaf palette.
- Newly generated custom trees and bushes use vanilla leaf decay: leaves stay while supported by nearby logs, including branches, and decay after that support is removed. Foliage without a valid support path is omitted during generation.
- Existing chunks keep any persistent leaves generated by older builds. These are not automatically converted because they cannot be reliably distinguished from player-placed leaves; changing the Custom Trees setting does not repair existing foliage.
- RESOLVE biome, realm, ecoregion ID, and ecoregion name select regional growth forms without changing the global dataset. In addition to the calibrated coast-redwood mix, tropical pine-oak forests use open high pine crowns with broadleaf companions; Mediterranean regions use sclerophyll woodland forms; Australasian woodland uses sparse eucalypt crowns and multi-stemmed mallee where named by RESOLVE; and the Icelandic/Scandinavian birch ecoregions use low, wind-shaped birch instead of spruce.
- Distant Horizons reuses the full-detail nine-block tree anchors, regional profile, ETH-derived height, crown dimensions, and material palette. This keeps distant canopies stable when their full chunks load while retaining a cheaper column representation for LOD generation.
- Raw tile storage is bounded to 256 MiB by default and decoded memory storage to 64 tiles. Override them with `tellus.canopyHeight.diskCacheMiB` and `tellus.canopyHeight.memoryTiles`.
- The official service is the default; a compatible mirror can later be selected with `tellus.canopyHeight.serviceUrl` without changing tree-generation code.
- Alternatively, `tellus.canopyHeight.cogBaseUrl` names a folder URL holding ETH's own 3° files (`ETH_GlobalCanopyHeight_10m_2020_<square>_Map.tif`, from https://doi.org/10.3929/ethz-b-000609802), served by any web server with HTTP range requests. Tellus builds the same tiles from them: identical at the native level, which full-detail chunks use, and about a metre off on average at the coarser levels used for previews and Distant Horizons LODs, which the files and the service average slightly differently (single pixels can differ more). Decoded file blocks are kept in memory up to `tellus.canopyHeight.cogBlockCacheMiB` (64 MiB by default). A file the server does not have reads as no canopy data, without being remembered on disk.
- Dataset: Lang, N., Schindler, K., and Wegner, J. D. (2022), ETH_GlobalCanopyHeight_10m_2020_version1, ETH Zurich. License: CC BY 4.0.
- https://doi.org/10.3929/ethz-b-000609802
- https://www.arcgis.com/home/item.html?id=2a3dfb00c2c6425f85bd70da420d58eb

### Overture Maps water
- Overture Maps base-theme water features provide inland-water geometry and definitive `subtype=ocean` coastline polygons. Physical labels (`subtype=physical`, including named seas, oceans, and bays) are excluded because their polygons can cover islands; waterfall point markers remain available for terrain protection.
- Ocean classification does not use Mapterhorn elevation, land-mask state, or an elevation-at-or-below-zero heuristic.
- Complete empty vector tiles are valid dry coverage. Pending or failed coverage is kept non-cacheable so temporary source failures cannot become permanent dry seams.
- https://docs.overturemaps.org/attribution/

### Koppen-Geiger climate classification
- Source: Beck, H.E., Zimmermann, N.E., McVicar, T.R., et al. (2018).
- Present and future Koppen-Geiger climate classification maps at 1-km resolution (Scientific Data).
- License: CC BY 4.0
- https://creativecommons.org/licenses/by/4.0/
- Publication DOI:
- https://doi.org/10.1038/sdata.2018.214
- In-game processing: reprojected and resampled to match the world grid, cached for fast lookup.

### Mapterhorn terrain DEM
- Source: Mapterhorn global terrain tiles.
- Website: https://mapterhorn.com/
- In-game processing: sampled as Terrarium elevation tiles, with zoom selected from player scale and cached locally for reuse.
- A mirror serving the same `{z}/{x}/{y}.webp` tiles, with HTTP 404 for tiles it does not hold, can be selected with `tellus.mapterhorn.endpoint`.
- Alternatively, `tellus.mapterhorn.archives` names a folder URL holding copies of the archives from https://download.mapterhorn.com/ (`planet.pmtiles` and the `6-x-y.pmtiles` high-resolution archives), served by any web server with HTTP range requests; Tellus then reads tiles straight out of them. The high-resolution archives can be cut to the zooms a world needs, for example `pmtiles extract <url> <file> --maxzoom=13` for 1:10; a world at a finer scale would then find the deeper zooms missing and remember that. A square without an archive counts as having no high-resolution data, but is not remembered on disk, so an archive added later is used. `tellus.mapterhorn.coverage.pmtiles` likewise reads source coverage from a copy of `coverage.pmtiles`.

### OpenWaters Seascape bathymetry
- Source: OpenWaters Seascape bathymetry raster DEM tiles.
- Project: https://github.com/openwatersio/seascape
- Tiles: https://tiles.openwaters.io/seascape/
- License: CC BY 4.0 for the published tile compilation.
- In-game processing: Overture `subtype=ocean` surface polygons define ocean membership independently of either elevation source. OpenWaters Terrarium pixels are bilinearly sampled at a zoom selected for the requested world/LOD resolution. Negative elevations are scaled by the oceanic height scale; zero or positive samples remain ocean and are clamped to a one-block minimum depth. Deterministic fallback bathymetry is used only when OpenWaters is unavailable.
- Coastal safety: naturally shallow OpenWaters profiles are preserved. Abrupt, invalid, or missing profiles receive a smooth one-block-to-raw-depth ramp over 512 blocks by default. Configure it with `tellus.water.oceanFloorTransitionBlocks` (`0..2048`); DH inherits this unless `tellus.dhWaterOceanFloorTransitionBlocks` is supplied. The 512-block Overture coastline macro-tile cache defaults to 32 entries and can be set with `tellus.oceanCoastCacheTiles` (`4..256`).
- DH renders the raw profiled ocean floor by default so deep-water variation remains continuous. Legacy logarithmic depth compression is opt-in through `tellus.dhWaterOceanDepthCompressionEnabled=true` and no longer uses a fixed maximum-depth plateau.
- When raw bathymetry is deeper than the dimension permits, Tellus now fits it monotonically into the available vertical range instead of clamping every sample to the same bottom Y. Ocean floors reserve eight solid support blocks above the world minimum, configurable with `tellus.water.oceanFloorSupportBlocks` (`2..32`).
- Compatibility: the serialized `ocean_shoreline_blend` setting is retained but is a no-op for oceans. River/lake shoreline blending is unchanged.
- A mirror can be selected with `tellus.openwaters.endpoint`. It may hold only the tiles OpenWaters stores and answer HTTP 404 for the rest: Tellus then samples the nearest coarser stored zoom, down to the global z8, where the official server would upsample. Those misses are remembered on disk, so delete `tellus/cache/elevation-openwaters` before switching back to the official server.

### NOAA OISST v2.1 sea-surface temperature
- Source: NOAA Optimum Interpolation SST v2.1, the 1991-2020 monthly long-term means of sea-surface temperature and sea-ice concentration on a 0.25° grid, read from NOAA PSL over OPeNDAP (https://psl.noaa.gov/data/gridded/data.noaa.oisst.v2.highres.html) in 15° blocks.
- In-game processing: each ocean column takes its cell's climate. Frozen ocean where ice covers at least 15% of the cell in some month, or the mean temperature is -1.5 °C or colder; warm ocean from 23 °C, lukewarm from 13 °C, cold ocean below that; the deep variants from 200 m depth (deep lukewarm for warm water).
- Ice counts only in months whose mean water temperature is 1.5 °C or colder. Along coasts the satellite ice record picks up land, and without this Kiel Bay, the western Baltic and parts of the German and Danish North Sea coast came out as frozen ocean; seas that really freeze, such as the Bothnian Bay, the Gulf of Riga or Liaodong Bay, stay at about 1 °C or below while they do.
- Coastal waters the 0.25° grid counts as land, such as estuaries, narrow bays and fjords, take the climate of the nearest cell with sea data within three degrees. They used to take a latitude default, which made every such water between 35° and 55° lukewarm.
- A cell is the same whatever order chunks load in: one worked out while a block it needs is missing (not downloaded yet while Distant Horizons generates from the cache alone, or a failed download) is worked out again once the block is there. A block whose temperatures or ice cannot be downloaded (NOAA PSL answers HTTP 429 when asked too often) is asked for again a minute later (`tellus.oisst.failedBlockRetryMs`), and never cached without its ice.
- Newly generated chunks use these rules, so ocean biome borders may show at old chunk borders near coasts in existing worlds. Blocks cached by earlier versions are fetched once more.

### In-game map tiles
- Standard map: OpenStreetMap tiles from https://tile.openstreetmap.org/. © OpenStreetMap contributors.
- Topographic map: OpenTopoMap (https://opentopomap.org/), up to zoom 17. Map data: © OpenStreetMap contributors, SRTM. Map style: © OpenTopoMap (CC-BY-SA).
- Public transport map: ÖPNVKarte by MeMoMaps (https://öpnvkarte.de/), up to zoom 18. © OpenStreetMap contributors; map © MeMoMaps (CC BY-SA 2.0).
- Railway map: the standard style of OpenRailwayMap (https://www.openrailwaymap.org/), drawn over a faded standard map, up to zoom 19. Data © OpenStreetMap contributors (ODbL); style CC-BY-SA 2.0 OpenRailwayMap and OpenStreetMap. Its 512 px tiles are reduced to 256 px once when downloaded. Usage policy: https://wiki.openstreetmap.org/wiki/OpenRailwayMap/API
- Tellus downloads only the tiles in view and keeps them in `tellus/cache/map`, so each tile is fetched once.
- Each tile server gets only a few requests at a time over one shared HTTP/2 connection: four for OpenStreetMap, two for the others, and OpenRailwayMap's at least 100 ms apart. When a server rate limits (HTTP 429, a block notice, or a 503 with `Retry-After`), all requests to it pause, for its `Retry-After` or else one minute, doubling up to 15 minutes while it keeps refusing. Three failed requests in a row pause it for 15 seconds, doubling up to five minutes. The map and minimap say which server is paused and when it is asked again, and tiles already downloaded keep showing meanwhile. After a pause one request at a time goes out until the server answers again.

### Open-Meteo (weather)
- Weather data provided by Open-Meteo.com.
- https://open-meteo.com/
- License: CC BY 4.0
- https://creativecommons.org/licenses/by/4.0/
- Credit: "Weather data by Open-Meteo.com".
- https://doi.org/10.5281/ZENODO.7970649
</details>
